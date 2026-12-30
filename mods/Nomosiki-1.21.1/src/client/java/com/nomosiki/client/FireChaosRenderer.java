package com.nomosiki.client;

import com.nomosiki.client.model.BossMonsterModel;
import com.nomosiki.entity.FireChaosEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class FireChaosRenderer extends BossMonsterRenderer<FireChaosEntity> {
	public FireChaosRenderer(EntityRendererProvider.Context context) {
		super(context, new BossMonsterModel<>("fire_chaos", false));
	}
}
