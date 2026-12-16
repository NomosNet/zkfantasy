package com.nomosiki.client;

import com.nomosiki.client.model.MermaidModel;
import com.nomosiki.entity.MermaidEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Fits the Bedrock mermaid (tail tip 30 pixels below the origin, head near 22) into the infantry hitbox.
 */
public class MermaidRenderer extends GeoEntityRenderer<MermaidEntity> {
	private static final float MODEL_SCALE = 0.55F;
	private static final float TAIL_TIP_PIXELS = 30.0F;

	public MermaidRenderer(EntityRendererProvider.Context context) {
		super(context, new MermaidModel());
		this.shadowRadius = 0.4F;
	}

	@Override
	public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack, MermaidEntity animatable, BakedGeoModel model, boolean isReRender, float partialTick, int packedLight, int packedOverlay) {
		poseStack.translate(0.0, TAIL_TIP_PIXELS / 16.0, 0.0);
		poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
	}
}
