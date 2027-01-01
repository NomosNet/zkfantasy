package com.nomosiki.entity;

import com.nomosiki.combat.StrategicFireController;
import com.nomosiki.registry.ModEntities;
import com.nomosiki.squad.SquadType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.EnumSet;
import java.util.Locale;

public final class OrcBeastEntity extends BossMonsterEntity {
	private static final int AMMO = 9;
	private static final EntityDataAccessor<Byte> ACTION =
		SynchedEntityData.defineId(OrcBeastEntity.class, EntityDataSerializers.BYTE);
	private enum Action {
		NONE(0, 0), SWIPE(18, 9), SLAM(36, 20), SIEGE_THROW(60, 46), WEB(24, 14), THROW(24, 8);

		final int duration, impact;
		final RawAnimation clip;
		Action(int duration, int impact) {
			this.duration = duration;
			this.impact = impact;
			clip = RawAnimation.begin().thenPlayAndHold(name().toLowerCase(Locale.ROOT));
		}
	}
	private static final Action[] ACTIONS = Action.values();
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
	private static final RawAnimation CHASE = RawAnimation.begin().thenLoop("chase");
	private static final RawAnimation HURT = RawAnimation.begin().thenPlayAndHold("hurt");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
	private int elapsed, nextShot, nextWeb;
	private LivingEntity victim;
	private Vec3 zoneAim;
	private AABB zone;

	public OrcBeastEntity(EntityType<? extends OrcBeastEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder attributes(boolean cyclops) {
		return BossMonsterEntity.createAttributes()
			.add(Attributes.MAX_HEALTH, cyclops ? 140 : 96)
			.add(Attributes.ATTACK_DAMAGE, cyclops ? 14 : 8)
			.add(Attributes.MOVEMENT_SPEED, cyclops ? 0.23 : 0.34)
			.add(Attributes.FOLLOW_RANGE, cyclops ? 48 : 32)
			.add(Attributes.STEP_HEIGHT, 1.25);
	}

	@Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ACTION, (byte)0);
	}

	private boolean cyclops() { return getType() == ModEntities.CYCLOPS; }
	private Action action() { return ACTIONS[entityData.get(ACTION)]; }
	@Override public boolean isRangedUnit() { return true; }
	@Override public SquadType getSquadBranchType() { return cyclops() ? SquadType.ARTILLERIST : SquadType.ARCHER; }
	@Override public String getRaceTranslationKey() { return "nomosiki.race.orc"; }
	@Override public int meleeAttackIntervalTicks() { return cyclops() ? 38 : 20; }
	@Override protected int deathTicks() { return cyclops() ? 48 : 36; }
	@Override protected ParticleOptions ambientParticle() { return ParticleTypes.POOF; }

	@Override protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new Goal() {
			{ setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
			@Override public boolean canUse() {
				if (action() != Action.NONE) return true;
				if (!canShoot()) return false;
				AABB area = StrategicFireController.activeZone(OrcBeastEntity.this);
				if (area != null) return StrategicFireController.withinBowRange(OrcBeastEntity.this, area, cyclops() ? 48 : 20);
				return inRange(getTarget()) && !isWithinMeleeAttackRange(getTarget());
			}
			@Override public void start() { getNavigation().stop(); }
			@Override public void tick() {
				if (getTarget() != null) getLookControl().setLookAt(getTarget(), 40, 40);
			}
		});
	}

	private boolean canShoot() {
		return getSquadOrder() != SquadOrder.MOVE_TO && getCombatMode() != NomosikCombatMode.PASSIVE && getRangedFireMode() != NomosikRangedFireMode.HOLD_FIRE
			&& (!cyclops() || getEquipmentInventory().countItem(Items.COBBLESTONE) >= AMMO);
	}

	private boolean inRange(LivingEntity target) {
		return target != null && target.isAlive() && !isAllyOrSelf(target) && !isAlliedTo(target)
			&& distanceToSqr(target) <= (cyclops() ? 48 * 48 : 20 * 20)
			&& (!cyclops() || distanceToSqr(target) >= 36) && hasLineOfSight(target);
	}

	private void start(Action attack, LivingEntity target, AABB area, Vec3 point) {
		entityData.set(ACTION, (byte)attack.ordinal());
		elapsed = 0;
		victim = target;
		zone = area;
		zoneAim = point;
		if (attack != Action.NONE) getNavigation().stop();
	}

	@Override public boolean doHurtTarget(Entity target) {
		if (action() != Action.NONE || target != getTarget() || StrategicFireController.isActive(this)) return false;
		if (!cyclops()) return super.doHurtTarget(target);
		start(random.nextBoolean() ? Action.SWIPE : Action.SLAM, getTarget(), null, null);
		return true;
	}

	@Override public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel server) || !isAlive() || isNoAi()) return;
		Action current = action();
		if (current != Action.NONE) {
			boolean melee = current == Action.SWIPE || current == Action.SLAM;
			if (elapsed < current.impact && (!melee && !canShoot()
					|| (zone != null ? !zone.equals(StrategicFireController.activeZone(this))
					: victim != getTarget() || !victim.isAlive() || isAllyOrSelf(victim)))) {
				start(Action.NONE, null, null, null);
				return;
			}
			Vec3 aim = zoneAim != null ? zoneAim : victim.getBoundingBox().getCenter();
			StrategicFireController.faceZone(this, aim);
			elapsed++;
			if (elapsed == current.impact && melee) {
				if (isWithinMeleeAttackRange(victim) && hasLineOfSight(victim)) super.doHurtTarget(victim);
			} else if (!melee && (elapsed == current.impact || current == Action.THROW && elapsed == 16)) {
				launch(server, current, aim);
			}
			if (elapsed >= current.duration) start(Action.NONE, null, null, null);
			return;
		}
		if (tickCount < nextShot || !canShoot() || !onGround()) return;
		AABB area = StrategicFireController.activeZone(this);
		Vec3 point = null;
		if (area != null) {
			point = StrategicFireController.pickAimPoint(this);
			double distance = position().distanceToSqr(point);
			if (distance < (cyclops() ? 36 : 4) || distance > (cyclops() ? 2304 : 400)) {
				nextShot = tickCount + 10;
				return;
			}
		} else if (getRangedFireMode() != NomosikRangedFireMode.FIRE_AT_WILL
				|| !inRange(getTarget()) || isWithinMeleeAttackRange(getTarget())) return;
		Action attack = cyclops() ? Action.SIEGE_THROW : tickCount >= nextWeb ? Action.WEB : Action.THROW;
		start(attack, area == null ? getTarget() : null, area, point);
		nextShot = tickCount + (cyclops() ? 100 : 32);
		if (attack == Action.WEB) nextWeb = tickCount + 120;
	}

	private void launch(ServerLevel server, Action attack, Vec3 aim) {
		if (!canShoot()) return;
		if (zone != null) {
			if (!zone.equals(StrategicFireController.activeZone(this))) return;
		} else if (getRangedFireMode() != NomosikRangedFireMode.FIRE_AT_WILL
				|| victim != getTarget() || !inRange(victim)) return;
		Item ammo = switch (attack) {
			case SIEGE_THROW -> Items.COBBLESTONE;
			case WEB -> Items.COBWEB;
			default -> Items.ARROW;
		};
		double side = attack == Action.THROW ? (elapsed == 8 ? -0.75 : 0.75) : 0;
		OrcProjectile projectile = new OrcProjectile(server, this, aim, ammo, side);
		if (!server.addFreshEntity(projectile)) return;
		if (attack == Action.SIEGE_THROW) {
			getEquipmentInventory().removeItemType(Items.COBBLESTONE, AMMO);
			getEquipmentInventory().setChanged();
			playSound(SoundEvents.IRON_GOLEM_ATTACK, 2, 0.55F);
		} else playSound(SoundEvents.SPIDER_AMBIENT, 1, 1.35F);
	}

	@Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "pose", 1, state -> {
			if (isDeadOrDying()) return state.setAndContinue(DEATH);
			if (action() != Action.NONE) return state.setAndContinue(action().clip);
			if (hurtTime > 2) return state.setAndContinue(HURT);
			if (!state.isMoving()) return state.setAndContinue(IDLE);
			return state.setAndContinue(isAggressive() ? (cyclops() ? CHASE : RUN) : WALK);
		}));
	}
}
