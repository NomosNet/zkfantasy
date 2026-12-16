package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.registry.ModDamageTypes;
import com.zkshogun.zkship.registry.ModEntities;
import com.zkshogun.zkship.ship.ShipEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ArtilleryProjectile extends Projectile {
	private static final EntityDataAccessor<Integer> AMMO = SynchedEntityData.defineId(ArtilleryProjectile.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> MORTAR = SynchedEntityData.defineId(ArtilleryProjectile.class, EntityDataSerializers.BOOLEAN);
	private int ignoredShipId = -1;

	public ArtilleryProjectile(EntityType<? extends ArtilleryProjectile> type, Level level) {
		super(type, level);
	}

	public ArtilleryProjectile(ServerLevel level, Entity owner) {
		this(ModEntities.PROJECTILE, level);
		setOwner(owner);
	}

	public void configure(AmmoType ammo, boolean mortar, int ignoredShipId) {
		entityData.set(AMMO, ammo.id());
		entityData.set(MORTAR, mortar);
		this.ignoredShipId = ignoredShipId;
	}

	public AmmoType ammo() {
		return AmmoType.byId(entityData.get(AMMO));
	}

	public boolean mortar() {
		return entityData.get(MORTAR);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(AMMO, 0);
		builder.define(MORTAR, false);
	}

	@Override
	public void tick() {
		baseTick();
		if (tickCount > 200) {
			discard();
			return;
		}
		Vec3 motion = getDeltaMovement();
		Vec3 next = position().add(motion);
		if (!level().isClientSide) {
			HitResult hit = pickHit(position(), next);
			if (hit != null && hit.getType() != HitResult.Type.MISS) {
				detonate(hit.getLocation());
				return;
			}
		} else if (level().random.nextInt(2) == 0) {
			level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
		}
		setPos(next);
		double gravity = mortar() ? 0.055 : 0.035;
		setDeltaMovement(motion.scale(0.995).add(0.0, -gravity, 0.0));
	}

	private HitResult pickHit(Vec3 from, Vec3 to) {
		HitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		if (tickCount < 4 && block.getType() == HitResult.Type.BLOCK) {
			BlockHitResult blockHit = (BlockHitResult) block;
			if (level().getBlockState(blockHit.getBlockPos()).getBlock() instanceof BarrelBlock
					|| level().getBlockState(blockHit.getBlockPos()).getBlock() instanceof CannonBlock
					|| level().getBlockState(blockHit.getBlockPos()).getBlock() instanceof MortarBlock) {
				block = BlockHitResult.miss(to, blockHit.getDirection(), blockHit.getBlockPos());
			}
		}
		HitResult entity = ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0), this::canHitEntity);
		HitResult ship = nearestShip(from, to);
		return closest(from, block, entity, ship);
	}

	private HitResult nearestShip(Vec3 from, Vec3 to) {
		HitResult best = null;
		double bestDistance = Double.MAX_VALUE;
		for (ShipEntity ship : level().getEntitiesOfClass(ShipEntity.class, getBoundingBox().expandTowards(getDeltaMovement()).inflate(2.0))) {
			if (ship.getId() == ignoredShipId && tickCount < 8) {
				continue;
			}
			var hit = com.zkshogun.zkship.ship.ShipRaycast.clip(ship, from, to);
			if (hit == null) {
				continue;
			}
			Vec3 world = ship.localToWorld(hit.localHit(), ship.getYRot());
			double distance = world.distanceToSqr(from);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = net.minecraft.world.phys.BlockHitResult.miss(world, hit.face(), hit.local());
				best = new ShipImpact(world, ship);
			}
		}
		return best;
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return entity.isAlive() && entity != getOwner() && !(entity instanceof ArtilleryProjectile) && !(entity instanceof ShipEntity);
	}

	private static HitResult closest(Vec3 from, HitResult... hits) {
		HitResult best = null;
		double bestDistance = Double.MAX_VALUE;
		for (HitResult hit : hits) {
			if (hit == null || hit.getType() == HitResult.Type.MISS) {
				continue;
			}
			double distance = hit.getLocation().distanceToSqr(from);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = hit;
			}
		}
		return best;
	}

	private void detonate(Vec3 position) {
		if (!(level() instanceof ServerLevel server)) {
			discard();
			return;
		}
		AmmoType ammo = ammo();
		DamageSource source = damageSources().source(ModDamageTypes.CANNON, this, getOwner());
		server.explode(this, source, null, position.x, position.y, position.z, ammo.power(), ammo.fire(), Level.ExplosionInteraction.BLOCK);
		double radius = ammo == AmmoType.CANNONBALL ? 1.7 : 2.4;
		for (ShipEntity ship : server.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(8.0))) {
			ship.damageAround(position, radius, true);
		}
		if (ammo.frost()) {
			for (LivingEntity living : server.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(position, position).inflate(4.0))) {
				living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
				living.setTicksFrozen(Math.min(140, living.getTicksFrozen() + 80));
			}
		}
		discard();
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Ammo", ammo().id());
		tag.putBoolean("Mortar", mortar());
		tag.putInt("IgnoredShip", ignoredShipId);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		entityData.set(AMMO, tag.getInt("Ammo"));
		entityData.set(MORTAR, tag.getBoolean("Mortar"));
		ignoredShipId = tag.getInt("IgnoredShip");
	}

	private static final class ShipImpact extends HitResult {
		private ShipImpact(Vec3 location, ShipEntity ship) {
			super(location);
			this.ship = ship;
		}

		@SuppressWarnings("unused")
		private final ShipEntity ship;

		@Override
		public Type getType() {
			return Type.BLOCK;
		}
	}
}
