package com.nomosiki.client;

import com.nomosiki.client.model.BossMonsterModel;
import com.nomosiki.entity.ForestSpiritEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

final class ForestSpiritRenderer extends BossMonsterRenderer<ForestSpiritEntity> {
	ForestSpiritRenderer(EntityRendererProvider.Context context, String name, float scale, float preview, float shadow) {
		super(context, new BossMonsterModel<>(name, false),
			scale, preview, shadow, new String[0]);
	}
}
