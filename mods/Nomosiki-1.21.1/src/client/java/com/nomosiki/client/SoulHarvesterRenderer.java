package com.nomosiki.client;

import com.nomosiki.client.model.BossMonsterModel;
import com.nomosiki.entity.SoulHarvesterEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class SoulHarvesterRenderer extends BossMonsterRenderer<SoulHarvesterEntity> {
	public SoulHarvesterRenderer(EntityRendererProvider.Context context) {
		super(context, new BossMonsterModel<>("soul_harvester", true));
	}
}
