package com.nomosiki.client.model;

import com.nomosiki.NomosikiMod;
import com.nomosiki.entity.BossMonsterEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BossMonsterModel<T extends BossMonsterEntity> extends GeoModel<T> {
	private final ResourceLocation model;
	private final ResourceLocation texture;
	private final ResourceLocation glowTexture;
	private final ResourceLocation animation;
	private final boolean translucent;

	public BossMonsterModel(String name, boolean translucent) {
		this(name, "textures/entity/" + name + ".png", translucent);
	}

	public BossMonsterModel(String name, String texturePath, boolean translucent) {
		this.model = NomosikiMod.id("geo/" + name + ".geo.json");
		this.texture = NomosikiMod.id(texturePath);
		this.glowTexture = NomosikiMod.id(texturePath.replace(".png", "_e.png"));
		this.animation = NomosikiMod.id("animations/" + name + ".animation.json");
		this.translucent = translucent;
	}

	public ResourceLocation glowTexture() {
		return this.glowTexture;
	}

	@Override
	public ResourceLocation getModelResource(T animatable) {
		return this.model;
	}

	@Override
	public ResourceLocation getTextureResource(T animatable) {
		return this.texture;
	}

	@Override
	public ResourceLocation getAnimationResource(T animatable) {
		return this.animation;
	}

	@Override
	public RenderType getRenderType(T animatable, ResourceLocation texture) {
		return this.translucent ? RenderType.entityTranslucent(texture) : super.getRenderType(animatable, texture);
	}
}
