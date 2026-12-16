package com.zkshogun.zkship.client.cannon;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.BarrelItem;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class BarrelItemRenderer extends GeoItemRenderer<BarrelItem> {
	public BarrelItemRenderer() {
		super(new BarrelItemModel());
	}

	public static void register() {
		BarrelItem.rendererFactory = consumer -> consumer.accept(new GeoRenderProvider() {
			private BlockEntityWithoutLevelRenderer renderer;

			@Override
			public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
				if (renderer == null) {
					renderer = new BarrelItemRenderer();
				}
				return renderer;
			}
		});
	}

	private static final class BarrelItemModel extends GeoModel<BarrelItem> {
		@Override
		public ResourceLocation getModelResource(BarrelItem animatable) {
			return ZkShip.id("geo/cannon_barrel_straight.geo.json");
		}

		@Override
		public ResourceLocation getTextureResource(BarrelItem animatable) {
			return ZkShip.id("textures/entity/cannon_barrel.png");
		}

		@Override
		public ResourceLocation getAnimationResource(BarrelItem animatable) {
			return ZkShip.id("animations/cannon_barrel_straight.animation.json");
		}
	}
}
