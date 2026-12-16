package com.zkshogun.zkship.client.cannon;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.MortarBlockEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

class MortarModel extends GeoModel<MortarBlockEntity> {
	@Override
	public ResourceLocation getModelResource(MortarBlockEntity animatable) {
		return ZkShip.id("geo/mortar.geo.json");
	}

	@Override
	public ResourceLocation getTextureResource(MortarBlockEntity animatable) {
		return ZkShip.id("textures/block/mortar.png");
	}

	@Override
	public ResourceLocation getAnimationResource(MortarBlockEntity animatable) {
		return ZkShip.id("animations/mortar.animation.json");
	}
}

public class MortarRenderer extends GeoBlockRenderer<MortarBlockEntity> {
	public MortarRenderer() {
		super(new MortarModel());
	}
}
