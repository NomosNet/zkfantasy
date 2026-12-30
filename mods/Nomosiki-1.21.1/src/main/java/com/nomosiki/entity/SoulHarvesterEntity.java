package com.nomosiki.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Undead monster. The undead traits come from the {@code minecraft:undead} tag; fire and lava hurt it more.
 */
public class SoulHarvesterEntity extends BossMonsterEntity {
	private static final float FIRE_DAMAGE_MULTIPLIER = 1.25F;

	public SoulHarvesterEntity(EntityType<? extends SoulHarvesterEntity> type, Level level) {
		super(type, level);
	}

	@Override
	public String getRaceTranslationKey() {
		return "nomosiki.race.undead";
	}

	@Override
	protected ParticleOptions ambientParticle() {
		return ParticleTypes.SOUL;
	}

	@Override
	protected double ambientParticleRise() {
		return 0.035;
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (source.is(DamageTypeTags.IS_FIRE)) {
			amount *= FIRE_DAMAGE_MULTIPLIER;
		}
		return super.hurt(source, amount);
	}
}
