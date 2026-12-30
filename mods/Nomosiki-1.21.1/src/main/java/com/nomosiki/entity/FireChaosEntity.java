package com.nomosiki.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Demon monster. Fire immunity is set on the entity type. Hits set the target on fire,
 * for half as long while the monster is in water or rain.
 */
public class FireChaosEntity extends BossMonsterEntity {
	private static final float BURN_SECONDS = 4.0F;
	private static final float WET_BURN_SECONDS = 2.0F;

	public FireChaosEntity(EntityType<? extends FireChaosEntity> type, Level level) {
		super(type, level);
	}

	@Override
	public String getRaceTranslationKey() {
		return "nomosiki.race.demon";
	}

	@Override
	protected ParticleOptions ambientParticle() {
		return ParticleTypes.LAVA;
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		boolean hit = super.doHurtTarget(target);
		if (hit) {
			target.igniteForSeconds(this.isInWaterOrRain() ? WET_BURN_SECONDS : BURN_SECONDS);
		}
		return hit;
	}
}
