package com.nomosiki.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Undead flesh golem. The smash clip is longer than an infantry swing, so melee
 * cooldown and the attack animation window follow that slam.
 */
public class FleshGolemEntity extends BossMonsterEntity {
	private static final float FIRE_DAMAGE_MULTIPLIER = 1.25F;
	/** Smash is 3.25 s; keep the attack controller alive for the full clip. */
	private static final int ATTACK_MAX_TICKS = 70;
	/** Death clip is 1.4 s. */
	private static final int DEATH_TICKS = 32;
	private static final int MELEE_INTERVAL_TICKS = 66;

	public FleshGolemEntity(EntityType<? extends FleshGolemEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return BossMonsterEntity.createAttributes()
			.add(Attributes.MAX_HEALTH, 120.0)
			.add(Attributes.ATTACK_DAMAGE, 12.0)
			.add(Attributes.ARMOR, 10.0)
			.add(Attributes.MOVEMENT_SPEED, 0.22)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
	}

	@Override
	public String getRaceTranslationKey() {
		return "nomosiki.race.undead";
	}

	@Override
	protected ParticleOptions ambientParticle() {
		return ParticleTypes.CRIMSON_SPORE;
	}

	@Override
	protected double ambientParticleRise() {
		return 0.02;
	}

	@Override
	protected int deathTicks() {
		return DEATH_TICKS;
	}

	@Override
	protected int attackMaxTicks() {
		return ATTACK_MAX_TICKS;
	}

	@Override
	public int meleeAttackIntervalTicks() {
		return MELEE_INTERVAL_TICKS;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return super.getBoundingBoxForCulling().inflate(2.0, 1.0, 2.0);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (source.is(DamageTypeTags.IS_FIRE)) {
			amount *= FIRE_DAMAGE_MULTIPLIER;
		}
		return super.hurt(source, amount);
	}
}
