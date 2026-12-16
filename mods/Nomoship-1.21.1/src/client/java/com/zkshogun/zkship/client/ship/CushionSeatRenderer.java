package com.zkshogun.zkship.client.ship;

import com.zkshogun.zkship.ship.CushionSeat;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

public class CushionSeatRenderer extends EntityRenderer<CushionSeat> {
	public CushionSeatRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(CushionSeat entity) {
		return MissingTextureAtlasSprite.getLocation();
	}
}
