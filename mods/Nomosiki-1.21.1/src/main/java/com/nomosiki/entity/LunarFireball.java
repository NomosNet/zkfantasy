package com.nomosiki.entity;

import com.nomosiki.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class LunarFireball extends ThrowableProjectile {
	public LunarFireball(EntityType<? extends LunarFireball> type, Level level) {
		super(type, level);
	}

	public LunarFireball(ServerLevel level, ForestSpiritEntity caster, LivingEntity target) {
		super(ModEntities.LUNAR_FIREBALL, caster, level);
		Vec3 direction = target.getBoundingBox().getCenter().subtract(position());
		shoot(direction.x, direction.y, direction.z, 1.35F, 0);
	}

	@Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
	@Override protected double getDefaultGravity() { return 0; }

	@Override
	protected boolean canHitEntity(Entity other) {
		if (!super.canHitEntity(other) || other == getOwner()) return false;
		return !(getOwner() instanceof ForestSpiritEntity caster && other instanceof LivingEntity living
			&& caster.isAllyOrSelf(living));
	}

	@Override
	public void tick() {
		super.tick();
		if (isRemoved()) return;
		if (level().isClientSide) {
			for (int i = 0; i < 4; i++) {
				Vec3 p = position().subtract(getDeltaMovement().scale(i * 0.25));
				level().addParticle(i == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
					p.x, p.y, p.z, 0, 0.01, 0);
			}
		} else if (tickCount >= 40) {
			discard();
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		if (!(level() instanceof ServerLevel server)) return;
		Vec3 p = hit.getLocation();
		if (hit instanceof EntityHitResult contact && canHitEntity(contact.getEntity())) {
			contact.getEntity().hurt(damageSources().indirectMagic(this, getOwner()), 8);
		}
		server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 16, 0.16, 0.16, 0.16, 0.06);
		server.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 12, 0.12, 0.12, 0.12, 0.12);
		server.playSound(null, p.x, p.y, p.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, 1, 0.8F);
		discard();
	}
}
