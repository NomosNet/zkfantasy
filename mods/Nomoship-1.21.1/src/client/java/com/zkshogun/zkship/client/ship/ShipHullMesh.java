package com.zkshogun.zkship.client.ship;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zkshogun.zkship.ship.ShipBlockStorage;
import com.zkshogun.zkship.ship.ShipDeckLight;
import com.zkshogun.zkship.ship.ShipEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * Baked MODEL blocks of one ship, in local space. Yaw is applied by the caller.
 * Invalid when {@link ShipEntity#consumeMeshDirty()} is true (first frame, snapshot END,
 * a block delta after the snapshot, or NBT load). Light is rebaked at most every 4 ticks
 * when the ship changes block, the light at its position changes, or yaw moves more than 20 degrees.
 */
final class ShipHullMesh {
	private static final int LIGHT_INTERVAL_TICKS = 4;
	private static final float LIGHT_YAW_DEGREES = 20.0F;
	private static final int BAKERY_BYTES = 16384;

	private final Map<RenderType, VertexBuffer> buffers = new LinkedHashMap<>();
	private BlockPos lastPos = BlockPos.ZERO;
	private int lastLight;
	private float lastYaw;
	private int lastBakeTick;
	private boolean baked;
	private ShipDeckLight deckLight = ShipDeckLight.empty();

	ShipDeckLight deckLight() {
		return deckLight;
	}

	void rebuildIfNeeded(ShipEntity ship) {
		boolean structureDirty = ship.consumeMeshDirty();
		if (!structureDirty && !lightDue(ship)) {
			return;
		}
		try {
			bake(ship);
		} catch (RuntimeException ex) {
			if (structureDirty) {
				ship.markMeshDirty();
			}
			throw ex;
		}
		lastPos = ship.blockPosition();
		lastLight = LevelRenderer.getLightColor(ship.level(), lastPos);
		lastYaw = ship.getYRot();
		lastBakeTick = ship.tickCount;
		baked = true;
	}

	void draw(Matrix4fc pose) {
		if (buffers.isEmpty()) {
			return;
		}
		// The pose is camera-relative. Camera rotation is already on the model-view stack.
		Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix());
		modelView.mul(pose);
		Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
		List<RenderType> order = new ArrayList<>(buffers.keySet());
		order.sort((left, right) -> Integer.compare(layerRank(left), layerRank(right)));
		for (RenderType type : order) {
			VertexBuffer buffer = buffers.get(type);
			if (buffer == null || buffer.isInvalid()) {
				continue;
			}
			type.setupRenderState();
			buffer.bind();
			ShaderInstance shader = RenderSystem.getShader();
			if (shader != null) {
				buffer.drawWithShader(modelView, projection, shader);
			}
			VertexBuffer.unbind();
			type.clearRenderState();
		}
	}

	void close() {
		for (VertexBuffer buffer : buffers.values()) {
			buffer.close();
		}
		buffers.clear();
		baked = false;
	}

	private boolean lightDue(ShipEntity ship) {
		if (!baked) {
			return true;
		}
		if (ship.tickCount - lastBakeTick < LIGHT_INTERVAL_TICKS) {
			return false;
		}
		if (!ship.blockPosition().equals(lastPos)) {
			return true;
		}
		if (LevelRenderer.getLightColor(ship.level(), ship.blockPosition()) != lastLight) {
			return true;
		}
		return Math.abs(Mth.degreesDifference(lastYaw, ship.getYRot())) > LIGHT_YAW_DEGREES;
	}

	private void bake(ShipEntity ship) {
		deckLight = ShipDeckLight.bake(ship.storage());
		PoseStack pose = new PoseStack();
		var dispatcher = Minecraft.getInstance().getBlockRenderer();
		BakingBuffers bakery = new BakingBuffers();
		try {
			for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
				if (entry.state().getRenderShape() != RenderShape.MODEL) {
					continue;
				}
				pose.pushPose();
				pose.translate(entry.local().getX() - 0.5, entry.local().getY(), entry.local().getZ() - 0.5);
				BlockPos world = BlockPos.containing(ship.blockCenterWorld(entry.local()));
				int light = combine(LevelRenderer.getLightColor(ship.level(), world), deckLight.blockLight(entry.local()));
				dispatcher.renderSingleBlock(entry.state(), pose, bakery, light, OverlayTexture.NO_OVERLAY);
				pose.popPose();
			}
			bakery.upload(buffers);
		} finally {
			bakery.close();
		}
	}

	static int combine(int worldPacked, int deckBlock) {
		return LightTexture.pack(Math.max(LightTexture.block(worldPacked), deckBlock), LightTexture.sky(worldPacked));
	}

	private static int layerRank(RenderType type) {
		if (type.sortOnUpload() || type == Sheets.translucentItemSheet() || type == Sheets.translucentCullBlockSheet()) {
			return 1;
		}
		return 0;
	}

	private static final class BakingBuffers implements MultiBufferSource, AutoCloseable {
		private final Map<RenderType, ByteBufferBuilder> allocators = new LinkedHashMap<>();
		private final Map<RenderType, BufferBuilder> builders = new LinkedHashMap<>();

		@Override
		public VertexConsumer getBuffer(RenderType type) {
			BufferBuilder existing = builders.get(type);
			if (existing != null) {
				return existing;
			}
			ByteBufferBuilder allocator = new ByteBufferBuilder(BAKERY_BYTES);
			allocators.put(type, allocator);
			BufferBuilder builder = new BufferBuilder(allocator, type.mode(), type.format());
			builders.put(type, builder);
			return builder;
		}

		private void upload(Map<RenderType, VertexBuffer> target) {
			Set<RenderType> used = new HashSet<>();
			for (Map.Entry<RenderType, BufferBuilder> entry : builders.entrySet()) {
				MeshData mesh = entry.getValue().build();
				if (mesh == null) {
					continue;
				}
				RenderType type = entry.getKey();
				used.add(type);
				VertexBuffer buffer = target.get(type);
				if (buffer == null || buffer.isInvalid()) {
					buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
					target.put(type, buffer);
				}
				buffer.bind();
				buffer.upload(mesh);
			}
			VertexBuffer.unbind();
			target.entrySet().removeIf(entry -> {
				if (used.contains(entry.getKey())) {
					return false;
				}
				entry.getValue().close();
				return true;
			});
		}

		@Override
		public void close() {
			for (ByteBufferBuilder allocator : allocators.values()) {
				allocator.close();
			}
			allocators.clear();
			builders.clear();
		}
	}
}
