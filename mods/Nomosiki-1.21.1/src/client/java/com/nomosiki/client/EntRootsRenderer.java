package com.nomosiki.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.nomosiki.entity.EntRoots;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumSet;

final class EntRootsRenderer extends EntityRenderer<EntRoots> {
	private static final ResourceLocation BARK = ResourceLocation.withDefaultNamespace("textures/block/oak_log.png");
	private static final ModelPart.Cube BASE = segment(4, 8);
	private static final ModelPart.Cube STEM = segment(3, 7);
	private static final ModelPart.Cube FORK = segment(2, 5);
	private static final ModelPart.Cube TIP = segment(1, 4);

	EntRootsRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	private static ModelPart.Cube segment(int width, int height) {
		return new ModelPart.Cube(0, 0, -width / 2F, -1, -width / 2F, width, height, width,
			0, 0, 0, false, 16, 16, EnumSet.allOf(Direction.class));
	}

	@Override public ResourceLocation getTextureLocation(EntRoots roots) { return BARK; }

	@Override
	public void render(EntRoots roots, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
		float age = roots.age() + partialTick;
		VertexConsumer bark = buffers.getBuffer(RenderType.entityCutout(BARK));
		for (int i = 0; i < 7; i++) {
			float growth = Mth.clamp(Math.min((age - i % 3) / 7F, (EntRoots.DURATION - age) / 9F), 0, 1);
			if (growth <= 0) continue;
			pose.pushPose();
			pose.mulPose(Axis.YP.rotationDegrees(i * (360F / 7) + roots.getId() % 90));
			pose.translate(0.52, -0.035, 0);
			pose.scale(1, growth * (0.85F + 0.13F * (i % 4)), 1);
			pose.mulPose(Axis.XP.rotationDegrees(18));
			pose.mulPose(Axis.ZP.rotationDegrees(-14));
			BASE.compile(pose.last(), bark, light, OverlayTexture.NO_OVERLAY, 0xFFB09889);
			pose.translate(0, 6F / 16, 0);
			pose.mulPose(Axis.ZP.rotationDegrees(32));
			STEM.compile(pose.last(), bark, light, OverlayTexture.NO_OVERLAY, 0xFFE0BB93);
			pose.pushPose();
			pose.translate(0, 2F / 16, 0);
			pose.mulPose(Axis.XP.rotationDegrees(-63));
			FORK.compile(pose.last(), bark, light, OverlayTexture.NO_OVERLAY, 0xFFCAB894);
			pose.translate(0, 3.5F / 16, 0);
			pose.mulPose(Axis.XP.rotationDegrees(28));
			TIP.compile(pose.last(), bark, light, OverlayTexture.NO_OVERLAY, 0xFFB9E575);
			pose.popPose();
			pose.translate(0, 5F / 16, 0);
			pose.mulPose(Axis.ZP.rotationDegrees(12 + growth * 17));
			FORK.compile(pose.last(), bark, light, OverlayTexture.NO_OVERLAY, 0xFFE7CF91);
			pose.translate(0, 3.5F / 16, 0);
			pose.mulPose(Axis.ZP.rotationDegrees(29));
			TIP.compile(pose.last(), bark, light, OverlayTexture.NO_OVERLAY, 0xFFCEEF78);
			pose.popPose();
		}
	}
}
