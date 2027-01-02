package com.nomosiki.client;

import com.nomosiki.client.model.BossMonsterModel;
import com.nomosiki.entity.OrcBeastEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

final class OrcBeastRenderer extends BossMonsterRenderer<OrcBeastEntity> {
	OrcBeastRenderer(EntityRendererProvider.Context context, String name, float scale, float preview, float shadow) {
		super(context, new BossMonsterModel<>(name, "textures/entity/race/orc/" + name + "/" + name + ".png", false),
			scale, preview, shadow, new String[0], false);
	}
}
