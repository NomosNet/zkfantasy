package com.nomosiki.client;

import com.nomosiki.NomosikiMod;
import com.nomosiki.entity.RidingStagEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

final class RidingStagRenderer extends GeoEntityRenderer<RidingStagEntity> {
	RidingStagRenderer(EntityRendererProvider.Context context) {
		super(context, new Model());
		// The model's seat is 30/16 blocks high. Match the vanilla horse attachment.
		withScale(RidingStagEntity.SEAT_HEIGHT / (30.0F / 16.0F));
		shadowRadius = 0.5F;
	}

	private static final class Model extends GeoModel<RidingStagEntity> {
		private static final ResourceLocation GEO = NomosikiMod.id("geo/riding_stag.geo.json");
		private static final ResourceLocation SKIN = NomosikiMod.id("textures/entity/riding_stag.png");
		private static final ResourceLocation MOTION = NomosikiMod.id("animations/riding_stag.animation.json");

		@Override public ResourceLocation getModelResource(RidingStagEntity stag) { return GEO; }
		@Override public ResourceLocation getTextureResource(RidingStagEntity stag) { return SKIN; }
		@Override public ResourceLocation getAnimationResource(RidingStagEntity stag) { return MOTION; }

		@Override
		public void setCustomAnimations(RidingStagEntity stag, long id, AnimationState<RidingStagEntity> state) {
			getBone("saddle").ifPresent(bone -> bone.setHidden(!stag.isSaddled()));
			getBone("bridle").ifPresent(bone -> bone.setHidden(!stag.isSaddled()));
		}
	}
}
