package com.nomosiki.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.nomosiki.client.model.BossMonsterModel;
import com.nomosiki.entity.BossMonsterEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Shared renderer for the boss monsters: glow layer, emitter tracking and no vanilla death tilt.
 */
public abstract class BossMonsterRenderer<T extends BossMonsterEntity> extends GeoEntityRenderer<T> {
	/** Both source models are about 74 pixels tall; this brings them to roughly 2.8 blocks. */
	private static final float MODEL_SCALE = 0.6F;
	/** Portrait frames are sized for infantry, so the preview is shrunk to match. */
	private static final float PREVIEW_SCALE = 0.65F;
	private static final String[] EMITTER_BONES = {"g1", "g2"};

	private final float previewScale;
	private final String[] emitterBones;

	protected BossMonsterRenderer(EntityRendererProvider.Context context, BossMonsterModel<T> model) {
		this(context, model, MODEL_SCALE, PREVIEW_SCALE, 0.9F, EMITTER_BONES);
	}

	protected BossMonsterRenderer(EntityRendererProvider.Context context, BossMonsterModel<T> model,
			float modelScale, float previewScale, float shadowRadius, String[] emitterBones) {
		this(context, model, modelScale, previewScale, shadowRadius, emitterBones, true);
	}

	protected BossMonsterRenderer(EntityRendererProvider.Context context, BossMonsterModel<T> model,
			float modelScale, float previewScale, float shadowRadius, String[] emitterBones, boolean emissive) {
		super(context, model);
		this.previewScale = previewScale;
		this.emitterBones = emitterBones;
		this.withScale(modelScale);
		this.shadowRadius = shadowRadius;
		if (!emissive) return;
		RenderType glow = RenderType.entityTranslucentEmissive(model.glowTexture());
		this.addRenderLayer(new GeoRenderLayer<>(this) {
			@Override
			public void render(PoseStack poseStack, T animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType,
							   MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
				if (buffer == null || animatable.isInvisible()) {
					return;
				}
				getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, glow, bufferSource.getBuffer(glow),
					partialTick, LightTexture.FULL_BRIGHT, packedOverlay, 0xFFFFFFFF);
			}
		});
	}

	private static boolean isPreview(BossMonsterEntity entity) {
		return entity.isGuiPreview() || RenderSystem.getVertexSorting() == VertexSorting.ORTHOGRAPHIC_Z;
	}

	@Override
	public void scaleModelForRender(float widthScale, float heightScale, PoseStack poseStack, T animatable, BakedGeoModel model,
									boolean isReRender, float partialTick, int packedLight, int packedOverlay) {
		if (!isReRender && isPreview(animatable)) {
			poseStack.translate(0.0F, animatable.getBbHeight() * (1.0F - this.previewScale) / 2.0F, 0.0F);
			poseStack.scale(this.previewScale, this.previewScale, this.previewScale);
		}
		super.scaleModelForRender(widthScale, heightScale, poseStack, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
	}

	@Override
	public void actuallyRender(PoseStack poseStack, T animatable, BakedGeoModel model, @Nullable RenderType renderType,
							   MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick,
							   int packedLight, int packedOverlay, int colour) {
		// The glow pass resets GeckoLib's base matrix, so emitters are read right after the main pass.
		boolean track = !isReRender && buffer != null && !isPreview(animatable);
		if (track) {
			for (String name : this.emitterBones) {
				model.getBone(name).ifPresent(bone -> bone.setTrackingMatrices(true));
			}
		}
		super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
		if (track) {
			for (int i = 0; i < this.emitterBones.length; i++) {
				GeoBone bone = model.getBone(this.emitterBones[i]).orElse(null);
				if (bone != null) {
					Vector3d local = bone.getLocalPosition();
					animatable.setEmitterOffset(i, new Vec3(local.x, local.y, local.z));
				}
			}
		}
	}

	@Override
	protected float getDeathMaxRotation(T animatable) {
		return 0.0F;
	}
}
