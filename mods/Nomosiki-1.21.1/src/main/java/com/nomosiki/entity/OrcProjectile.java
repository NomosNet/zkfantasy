package com.nomosiki.entity;

import com.nomosiki.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class OrcProjectile extends ThrowableItemProjectile {
	public OrcProjectile(EntityType<? extends OrcProjectile> type, Level level) {
		super(type, level);
	}

	OrcProjectile(ServerLevel level, OrcBeastEntity shooter, Vec3 aim, Item item, double side) {
		super(ModEntities.ORC_PROJECTILE, shooter, level);
		setItem(item.getDefaultInstance());
		boolean rock = item == Items.COBBLESTONE;
		Vec3 forward = aim.subtract(shooter.position()).multiply(1, 0, 1).normalize();
		Vec3 start = shooter.position().add(0, rock ? 3.35 : side == 0 ? 1.15 : 2.95, 0)
			.add(forward.scale(rock ? 1.65 : side == 0 ? 1.85 : 0.3))
			.add(-forward.z * side, 0, forward.x * side);
		setPos(start);
		Vec3 delta = aim.subtract(start);
		// In air ThrowableProjectile applies drag (0.99), then gravity after each step.
		double ticks = Math.ceil(delta.horizontalDistance() / (rock ? 1.25 : 1.6));
		double time = Math.max(rock ? 14 : 3, ticks);
		double travel = (1 - Math.pow(0.99, time)) / 0.01;
		setDeltaMovement(delta.add(0, getDefaultGravity() * (time - travel) / 0.01, 0).scale(1 / travel));
	}

	@Override protected Item getDefaultItem() { return Items.COBBLESTONE; }
	@Override protected double getDefaultGravity() { return getItem().is(Items.COBBLESTONE) ? 0.065 : 0.03; }

	private boolean hostile(LivingEntity target) {
		return target.isAlive() && !target.isSpectator() && getOwner() instanceof OrcBeastEntity caster
			&& caster != target && !caster.isAllyOrSelf(target) && !caster.isAlliedTo(target);
	}

	@Override protected boolean canHitEntity(Entity other) {
		return other instanceof LivingEntity living && hostile(living) && super.canHitEntity(other);
	}

	@Override public void tick() {
		super.tick();
		if (!level().isClientSide && tickCount > 100) discard();
	}

	@Override protected void onHit(HitResult hit) {
		if (!(level() instanceof ServerLevel server)) return;
		Vec3 point = hit.getLocation();
		if (getItem().is(Items.COBBLESTONE)) {
			for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
					new AABB(point, point).inflate(3), this::hostile)) {
				double distance = Math.sqrt(target.getBoundingBox().distanceToSqr(point));
				if (distance > 3 || !target.hasLineOfSight(this)) continue;
				if (target.hurt(damageSources().thrown(this, getOwner()), (float)(18 - 4 * distance))) {
					target.knockback(0.8, point.x - target.getX(), point.z - target.getZ());
				}
			}
			server.sendParticles(ParticleTypes.EXPLOSION, point.x, point.y, point.z, 3, 0.6, 0.3, 0.6, 0);
			server.playSound(null, point.x, point.y, point.z, SoundEvents.STONE_BREAK, SoundSource.NEUTRAL, 3, 0.55F);
		} else if (hit instanceof EntityHitResult contact && contact.getEntity() instanceof LivingEntity target
				&& hostile(target)) {
			if (getItem().is(Items.COBWEB)) {
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2), getOwner());
				server.sendParticles(ParticleTypes.POOF, point.x, point.y, point.z, 12, .3, .3, .3, .01);
			} else {
				target.hurt(damageSources().thrown(this, getOwner()), 5);
			}
		}
		discard();
	}
}
