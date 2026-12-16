package com.zkshogun.zkship.client.cannon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.BarrelBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

class BarrelModel extends GeoModel<BarrelBlockEntity> {
	@Override
	public ResourceLocation getModelResource(BarrelBlockEntity animatable) {
		return ZkShip.id("geo/cannon_barrel_straight.geo.json");
	}

	@Override
	public ResourceLocation getTextureResource(BarrelBlockEntity animatable) {
		return ZkShip.id("textures/entity/cannon_barrel.png");
	}

	@Override
	public ResourceLocation getAnimationResource(BarrelBlockEntity animatable) {
		return ZkShip.id("animations/cannon_barrel_straight.animation.json");
	}
}

public class BarrelRenderer extends GeoBlockRenderer<BarrelBlockEntity> {
	public BarrelRenderer() {
		super(new BarrelModel());
	}

	@Override
	protected void rotateBlock(Direction facing, PoseStack poseStack) {
		super.rotateBlock(facing, poseStack);
		// The breech cube sits on local -Z. GeckoLib treats -Z as forward, but this
		// model was built with +Z as the muzzle, so the breech lands in the carriage.
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
	}
}
