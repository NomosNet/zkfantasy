package com.nomosiki.client.model;

import com.nomosiki.NomosikiMod;
import com.nomosiki.entity.MermaidEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MermaidModel extends GeoModel<MermaidEntity> {
	private static final ResourceLocation MODEL = NomosikiMod.id("geo/mermaid.geo.json");
	private static final ResourceLocation ABYSS_MODEL = NomosikiMod.id("geo/abyss_mermaid.geo.json");
	private static final ResourceLocation ANIMATION = NomosikiMod.id("animations/mermaid.animation.json");
	private static final ResourceLocation ABYSS_TEXTURE = NomosikiMod.id("textures/entity/abyss_mermaid.png");
	private static final ResourceLocation[][] SKINS = new ResourceLocation[][] {
		skins("mermaid1", "mermaid1_blink1", "mermaid1_blink2"),
		skins("mermaid2", "mermaid2_blink1", "mermaid2_blink2"),
		skins("mermaid3", "mermaid3_blink_1", "mermaid3_blink_2"),
		skins("mermaid4", "mermaid4_blink_1", "mermaid4_blink_2")
	};

	private static ResourceLocation[] skins(String open, String blink1, String blink2) {
		return new ResourceLocation[] {
			NomosikiMod.id("textures/entity/mermaid/" + open + ".png"),
			NomosikiMod.id("textures/entity/mermaid/" + blink1 + ".png"),
			NomosikiMod.id("textures/entity/mermaid/" + blink2 + ".png")
		};
	}

	@Override
	public ResourceLocation getModelResource(MermaidEntity animatable) {
		return animatable.isAbyss() ? ABYSS_MODEL : MODEL;
	}

	@Override
	public ResourceLocation getTextureResource(MermaidEntity animatable) {
		if (animatable.isAbyss()) {
			return ABYSS_TEXTURE;
		}
		return SKINS[animatable.getSkinIndex()][blinkFrame(animatable)];
	}

	@Override
	public ResourceLocation getAnimationResource(MermaidEntity animatable) {
		return ANIMATION;
	}

	private static int blinkFrame(MermaidEntity entity) {
		int t = Math.floorMod(entity.tickCount + entity.getId() * 13, 80);
		if (t < 2) {
			return 1;
		}
		if (t < 4) {
			return 2;
		}
		return 0;
	}
}
