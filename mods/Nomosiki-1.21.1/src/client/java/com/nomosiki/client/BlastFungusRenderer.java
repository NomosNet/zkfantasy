package com.nomosiki.client;

import com.nomosiki.entity.BlastFungusEntity;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Vanilla red mooshroom look for the explosive army mount. */
public class BlastFungusRenderer extends MobRenderer<BlastFungusEntity, CowModel<BlastFungusEntity>> {
	private static final ResourceLocation TEXTURE =
		ResourceLocation.withDefaultNamespace("textures/entity/cow/red_mooshroom.png");

	public BlastFungusRenderer(EntityRendererProvider.Context context) {
		super(context, new CowModel<>(context.bakeLayer(ModelLayers.MOOSHROOM)), 0.7F);
	}

	@Override
	public ResourceLocation getTextureLocation(BlastFungusEntity entity) {
		return TEXTURE;
	}
}
