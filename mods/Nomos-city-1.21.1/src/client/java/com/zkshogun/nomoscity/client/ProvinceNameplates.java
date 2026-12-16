package com.zkshogun.nomoscity.client;

import com.zkshogun.nomoscity.client.screen.ProvinceWidgets;
import com.zkshogun.nomoscity.network.ProvinceLabelsPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public final class ProvinceNameplates {
	private static final Map<BlockPos, View> LABELS = new HashMap<>();

	private ProvinceNameplates() {
	}

	public static void accept(ProvinceLabelsPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || !minecraft.level.dimension().location().toString().equals(payload.dimension())) {
			LABELS.clear();
			return;
		}
		long now = System.currentTimeMillis();
		Map<BlockPos, View> next = new HashMap<>();
		for (ProvinceLabelsPayload.Label label : payload.labels()) {
			View previous = LABELS.get(label.pos());
			long receivedAt = now;
			if (previous != null && previous.shortestSeconds == label.shortestSeconds()) {
				receivedAt = previous.receivedAt;
			}
			next.put(label.pos(), new View(
				label.pos(),
				label.name(),
				label.faction(),
				label.level(),
				label.religion(),
				label.garrison(),
				label.cap(),
				label.shortestSeconds(),
				receivedAt
			));
		}
		LABELS.clear();
		LABELS.putAll(next);
	}

	public static void clear() {
		LABELS.clear();
	}

	public static void render(WorldRenderContext context) {
		if (LABELS.isEmpty() || context.matrixStack() == null || context.consumers() == null || context.camera() == null) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		PoseStack pose = context.matrixStack();
		MultiBufferSource consumers = context.consumers();
		Camera camera = context.camera();
		Vec3 view = camera.getPosition();
		Font font = minecraft.font;
		for (View label : labels()) {
			double x = label.pos.getX() + 0.5 - view.x;
			double y = label.pos.getY() + 2.4 - view.y;
			double z = label.pos.getZ() + 0.5 - view.z;
			if (x * x + y * y + z * z > 48.0 * 48.0) {
				continue;
			}
			pose.pushPose();
			pose.translate(x, y, z);
			pose.mulPose(camera.rotation());
			pose.scale(0.025F, -0.025F, 0.025F);
			Matrix4f matrix = pose.last().pose();
			Component name = label.name.isEmpty()
				? Component.translatable("gui.nomos-city.unclaimed")
				: Component.literal(label.name);
			int nameWidth = font.width(name);
			textured(
				consumers.getBuffer(RenderType.text(ProvinceWidgets.religionTexture(label.religion))),
				matrix,
				-nameWidth / 2.0F - 14.0F,
				0.0F,
				-nameWidth / 2.0F - 2.0F,
				12.0F
			);
			font.drawInBatch(
				name,
				-nameWidth / 2.0F,
				0.0F,
				ProvinceWidgets.factionColor(label.faction),
				false,
				matrix,
				consumers,
				Font.DisplayMode.SEE_THROUGH,
				0x60000000,
				0xF000F0
			);
			float barWidth = 72.0F;
			VertexConsumer bars = consumers.getBuffer(RenderType.debugQuads());
			quad(bars, matrix, -barWidth / 2.0F, 14.0F, barWidth / 2.0F, 18.0F, 0xFF2A2118);
			if (label.cap > 0) {
				float solid = barWidth * Math.min(1.0F, label.garrison / (float) label.cap);
				if (solid > 0.0F) {
					quad(bars, matrix, -barWidth / 2.0F, 14.0F, -barWidth / 2.0F + solid, 18.0F, 0xFF6E8F4E);
				}
			}
			String garrison = label.garrison + "/" + label.cap;
			font.drawInBatch(
				garrison,
				-font.width(garrison) / 2.0F,
				20.0F,
				0xFFE6E0D4,
				false,
				matrix,
				consumers,
				Font.DisplayMode.SEE_THROUGH,
				0,
				0xF000F0
			);
			if (label.shortestSeconds >= 0) {
				float left = Math.max(0.0F, label.shortestSeconds - (System.currentTimeMillis() - label.receivedAt) / 1000.0F);
				String time = ProvinceWidgets.formatTime(left);
				font.drawInBatch(
					time,
					-font.width(time) / 2.0F,
					32.0F,
					0xFFE7D3A1,
					false,
					matrix,
					consumers,
					Font.DisplayMode.SEE_THROUGH,
					0,
					0xF000F0
				);
			}
			pose.popPose();
		}
	}

	private static Collection<View> labels() {
		return LABELS.values();
	}

	private static void quad(VertexConsumer consumer, Matrix4f matrix, float x0, float y0, float x1, float y1, int color) {
		int red = (color >> 16) & 0xFF;
		int green = (color >> 8) & 0xFF;
		int blue = color & 0xFF;
		int alpha = (color >>> 24) & 0xFF;
		consumer.addVertex(matrix, x0, y1, 0.0F).setColor(red, green, blue, alpha);
		consumer.addVertex(matrix, x1, y1, 0.0F).setColor(red, green, blue, alpha);
		consumer.addVertex(matrix, x1, y0, 0.0F).setColor(red, green, blue, alpha);
		consumer.addVertex(matrix, x0, y0, 0.0F).setColor(red, green, blue, alpha);
	}

	private static void textured(VertexConsumer consumer, Matrix4f matrix, float x0, float y0, float x1, float y1) {
		int light = 0xF000F0;
		consumer.addVertex(matrix, x0, y1, 0.0F).setColor(255, 255, 255, 255).setUv(0.0F, 1.0F).setLight(light);
		consumer.addVertex(matrix, x1, y1, 0.0F).setColor(255, 255, 255, 255).setUv(1.0F, 1.0F).setLight(light);
		consumer.addVertex(matrix, x1, y0, 0.0F).setColor(255, 255, 255, 255).setUv(1.0F, 0.0F).setLight(light);
		consumer.addVertex(matrix, x0, y0, 0.0F).setColor(255, 255, 255, 255).setUv(0.0F, 0.0F).setLight(light);
	}

	private record View(
		BlockPos pos,
		String name,
		String faction,
		int level,
		String religion,
		int garrison,
		int cap,
		int shortestSeconds,
		long receivedAt
	) {
	}
}
