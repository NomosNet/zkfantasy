package com.zkshogun.zkship.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zkshogun.zkship.client.cannon.BarrelRenderer;
import com.zkshogun.zkship.client.cannon.MortarRenderer;
import com.zkshogun.zkship.ship.ShipEntity;
import com.zkshogun.zkship.ship.ShipMath;
import com.zkshogun.zkship.ship.ShipMining;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.blockentity.BedRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ShipRenderer extends EntityRenderer<ShipEntity> {
	private static final Map<ShipEntity, ShipVisual> VISUALS = new IdentityHashMap<>();

	private final BarrelRenderer barrelRenderer = new BarrelRenderer();
	private final MortarRenderer mortarRenderer = new MortarRenderer();
	private final BedRenderer bedRenderer;

	public ShipRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.bedRenderer = new BedRenderer(new BlockEntityRendererProvider.Context(
				null,
				context.getBlockRenderDispatcher(),
				context.getItemRenderer(),
				context.getEntityRenderDispatcher(),
				context.getModelSet(),
				context.getFont()));
	}

	public static void purge(ClientLevel level) {
		Iterator<Map.Entry<ShipEntity, ShipVisual>> iterator = VISUALS.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<ShipEntity, ShipVisual> entry = iterator.next();
			ShipEntity ship = entry.getKey();
			if (ship.isRemoved() || ship.level() != level) {
				entry.getValue().close();
				iterator.remove();
			}
		}
	}

	public static void closeAll() {
		for (ShipVisual visual : VISUALS.values()) {
			visual.close();
		}
		VISUALS.clear();
	}

	@Override
	public ResourceLocation getTextureLocation(ShipEntity entity) {
		return MissingTextureAtlasSprite.getLocation();
	}

	@Override
	public void render(ShipEntity ship, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		float renderYaw = Mth.rotLerp(partialTick, ship.yRotO, ship.getYRot());
		ShipVisual visual = VISUALS.computeIfAbsent(ship, ignored -> new ShipVisual());
		visual.mesh.rebuildIfNeeded(ship);
		poseStack.pushPose();
		poseStack.mulPose(ShipMath.rotationMatrix(renderYaw));
		visual.mesh.draw(poseStack.last().pose());
		renderCracks(ship, poseStack, buffer);
		visual.guns.render(ship, partialTick, poseStack, buffer, barrelRenderer, mortarRenderer);
		visual.beds.render(ship, poseStack, buffer, bedRenderer, visual.mesh.deckLight());
		poseStack.popPose();
		super.render(ship, yaw, partialTick, poseStack, buffer, packedLight);
	}

	private static void renderCracks(ShipEntity ship, PoseStack poseStack, MultiBufferSource buffer) {
		ShipMineTracker.Crack crack = ShipMineTracker.crackFor(ship);
		if (crack == null) {
			return;
		}
		int stage = ShipMining.crackStage(crack.progress());
		if (stage < 0) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(crack.local().getX() - 0.5, crack.local().getY(), crack.local().getZ() - 0.5);
		BlockPos world = BlockPos.containing(ship.blockCenterWorld(crack.local()));
		VertexConsumer consumer = buffer.getBuffer(ModelBakery.DESTROY_TYPES.get(stage));
		Minecraft.getInstance().getBlockRenderer().renderBreakingTexture(crack.state(), world, ship.level(), poseStack, consumer);
		poseStack.popPose();
	}

	private static final class ShipVisual {
		private final ShipHullMesh mesh = new ShipHullMesh();
		private final ShipGunVisuals guns = new ShipGunVisuals();
		private final ShipBedVisuals beds = new ShipBedVisuals();

		private void close() {
			mesh.close();
		}
	}
}
