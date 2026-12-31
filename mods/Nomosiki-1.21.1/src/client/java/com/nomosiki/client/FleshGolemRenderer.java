package com.nomosiki.client;

import com.nomosiki.client.model.BossMonsterModel;
import com.nomosiki.entity.FleshGolemEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class FleshGolemRenderer extends BossMonsterRenderer<FleshGolemEntity> {
	/** Native model is 106.3133 px tall; this brings the standing pose to 4 blocks. */
	private static final float MODEL_SCALE = 0.6020F;
	/** 4-block model needs a stronger shrink than the 2.8-block bosses. */
	private static final float PREVIEW_SCALE = 0.42F;
	private static final float SHADOW_RADIUS = 1.4F;
	private static final String[] EMITTER_BONES = {"Heart"};

	public FleshGolemRenderer(EntityRendererProvider.Context context) {
		super(context, new BossMonsterModel<>("flesh_golem", false), MODEL_SCALE, PREVIEW_SCALE, SHADOW_RADIUS, EMITTER_BONES);
	}
}
