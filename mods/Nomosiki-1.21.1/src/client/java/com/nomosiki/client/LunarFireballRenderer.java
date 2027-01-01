package com.nomosiki.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.nomosiki.entity.LunarFireball;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumSet;

final class LunarFireballRenderer extends EntityRenderer<LunarFireball> {
	private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");
	private static final ModelPart.Cube PIXEL = new ModelPart.Cube(0, 0, -0.5F, -0.5F, -0.5F,
		1, 1, 1, 0, 0, 0, false, 4, 2, EnumSet.allOf(Direction.class));

	LunarFireballRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override public ResourceLocation getTextureLocation(LunarFireball orb) { return WHITE; }

	@Override
	public void render(LunarFireball orb, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
		float time = orb.tickCount + partialTick;
		float pulse = 1 + Mth.sin(time * 0.8F) * 0.08F;
		VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
		pose.pushPose();
		pose.scale(pulse, pulse, pulse);
		pose.mulPose(Axis.YP.rotationDegrees(time * 15));
		pose.mulPose(Axis.XP.rotationDegrees(35));
		box(pose, glow, 5, 5, 5, 0xFFFFFFFF);
		for (int axis = 0; axis < 3; axis++) {
			box(pose, glow, axis == 0 ? 8 : 6, axis == 1 ? 8 : 6, axis == 2 ? 8 : 6, 0x8963DEFF);
		}
		for (int side = 0; side < 2; side++) {
			pose.mulPose(Axis.ZP.rotationDegrees(180));
			for (int j = -4; j <= 4; j++) {
				pose.pushPose();
				pose.mulPose(Axis.ZP.rotationDegrees(j * 15));
				pose.translate(0.35, 0, 0);
				float width = 2.2F - 0.36F * Math.abs(j);
				box(pose, glow, width, 1.65F, width, j == 0 ? 0xFFFFFFFF : 0xFFE0AEFF);
				pose.popPose();
			}
		}
		pose.popPose();
	}

	private static void box(PoseStack pose, VertexConsumer buffer, float x, float y, float z, int color) {
		pose.pushPose();
		pose.scale(x, y, z);
		PIXEL.compile(pose.last(), buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
		pose.popPose();
	}
}
