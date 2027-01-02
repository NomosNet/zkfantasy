package com.nomosiki.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Army mount for the goblin spore rider. Looks like a vanilla mooshroom.
 * Detonates near enemies without breaking blocks and kills its rider.
 */
public class BlastFungusEntity extends PathfinderMob {
	public static final float SEAT_HEIGHT = 1.25F;
	private static final double TRIGGER_RANGE = 2.75;
	private static final double BLAST_RANGE = 3.0;
	private boolean detonated;

	public BlastFungusEntity(EntityType<? extends BlastFungusEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 12.0)
			.add(Attributes.MOVEMENT_SPEED, 0.28)
			.add(Attributes.STEP_HEIGHT, 1.0)
			.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.8));
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return new Vec3(0.0, SEAT_HEIGHT, 0.0);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide() || this.detonated || !this.isAlive()) {
			return;
		}
		if (this.getTarget() != null) {
			this.setTarget(null);
		}
		LivingEntity rider = this.getFirstPassenger() instanceof LivingEntity living ? living : null;
		AABB box = this.getBoundingBox().inflate(TRIGGER_RANGE);
		for (LivingEntity nearby : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isBlastTarget)) {
			if (rider != null && (nearby == rider || isAlly(rider, nearby))) {
				continue;
			}
			if (this.distanceTo(nearby) <= TRIGGER_RANGE) {
				this.detonate();
				return;
			}
		}
	}

	private boolean isBlastTarget(LivingEntity entity) {
		return entity.isAlive() && !entity.isSpectator() && entity != this
			&& !NomosikiHorseMount.isNomosikiMountEntity(entity);
	}

	private static boolean isAlly(LivingEntity rider, LivingEntity other) {
		if (rider instanceof NomosikEntity nomosik) {
			return nomosik.isAllyOrSelf(other);
		}
		return rider == other;
	}

	public void detonate() {
		if (this.detonated || this.level().isClientSide() || !(this.level() instanceof ServerLevel server)) {
			return;
		}
		this.detonated = true;
		LivingEntity rider = this.getFirstPassenger() instanceof LivingEntity living ? living : null;
		Vec3 point = this.position();
		DamageSource source = this.damageSources().explosion(this, rider);
		for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(BLAST_RANGE), this::isBlastTarget)) {
			if (rider != null && (target == rider || isAlly(rider, target))) {
				continue;
			}
			double distance = Math.sqrt(target.distanceToSqr(point));
			if (distance > BLAST_RANGE) {
				continue;
			}
			float damage = (float) ((1.0 - distance / BLAST_RANGE) * 18.0 + 4.0);
			target.hurt(source, damage);
			target.knockback(0.6, point.x - target.getX(), point.z - target.getZ());
		}
		server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, point.x, point.y + 0.5, point.z, 1, 0, 0, 0, 0);
		server.playSound(null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 1.0F);
		if (rider != null) {
			rider.stopRiding();
			rider.hurt(source, Float.MAX_VALUE);
			if (rider.isAlive()) {
				rider.kill();
			}
		}
		this.discard();
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean hurt = super.hurt(source, amount);
		if (hurt && !this.level().isClientSide() && this.isDeadOrDying()) {
			this.detonate();
		}
		return hurt;
	}
}
