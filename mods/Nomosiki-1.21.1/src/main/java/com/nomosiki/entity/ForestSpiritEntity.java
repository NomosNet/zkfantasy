package com.nomosiki.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundEvents;
import com.nomosiki.registry.ModEntities;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.EnumSet;
import java.util.Locale;

public final class ForestSpiritEntity extends BossMonsterEntity {
	public enum Kind {
		ANCIENT_ENT(120, 12, 0.22, 56, "walk"),
		LUNAR_CHIMERA(70, 7, 0.32, 20, "run"),
		GREAT_HUNT(60, 8, 0.34, 40, "gallop");

		final double health, damage, speed;
		final int deathTicks;
		final RawAnimation fast;

		Kind(double health, double damage, double speed, int deathTicks, String fast) {
			this.health = health;
			this.damage = damage;
			this.speed = speed;
			this.deathTicks = deathTicks;
			this.fast = RawAnimation.begin().thenLoop(fast);
		}

		public AttributeSupplier.Builder attributes() {
			return BossMonsterEntity.createAttributes()
				.add(Attributes.MAX_HEALTH, health)
				.add(Attributes.ATTACK_DAMAGE, damage)
				.add(Attributes.MOVEMENT_SPEED, speed)
				.add(Attributes.STEP_HEIGHT, 1.0);
		}
	}

	// Only phase changes go over the network. A late viewer starts directly in the current pose.
	private enum Action {
		NONE(0), SLEEP_IN(48), SLEEP(0), SLEEP_OUT(32),
		WAKE(36), SWEEP(24, 12), SLAM(40, 20), ROOT_CAST(48, 28),
		ALERT(10), ANTLER_STRIKE(24, 12), BITE(14, 7), MOON_SHOT(26, 14),
		TAKEOFF(14), FLY(0), LAND(12);

		final int duration, impact;
		final RawAnimation clip;

		Action(int duration) { this(duration, -1); }

		Action(int duration, int impact) {
			this.duration = duration;
			this.impact = impact;
			String name = name().toLowerCase(Locale.ROOT);
			clip = duration == 0 ? RawAnimation.begin().thenLoop(name) : RawAnimation.begin().thenPlayAndHold(name);
		}

		boolean resting() { return this == SLEEP_IN || this == SLEEP || this == SLEEP_OUT; }
	}

	private static final Action[] ACTIONS = Action.values();
	private static final EntityDataAccessor<Byte> ACTION =
		SynchedEntityData.defineId(ForestSpiritEntity.class, EntityDataSerializers.BYTE);
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation HURT = RawAnimation.begin().thenPlayAndHold("hurt");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
	private final Kind kind;
	private int idleTicks, elapsed, nextSpell;
	private LivingEntity victim;
	private boolean hadTarget;

	public ForestSpiritEntity(EntityType<? extends ForestSpiritEntity> type, Level level, Kind kind) {
		super(type, level);
		this.kind = kind;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ACTION, (byte) 0);
	}

	private Action action() { return ACTIONS[entityData.get(ACTION)]; }

	private void start(Action action) {
		entityData.set(ACTION, (byte) action.ordinal());
		elapsed = idleTicks = 0;
		victim = action.impact > 0 ? getTarget() : null;
		if (action.resting() || action == Action.MOON_SHOT || action == Action.ROOT_CAST) {
			getNavigation().stop();
		}
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		// Keep movement orders queued until the animal stands up or finishes casting.
		goalSelector.addGoal(0, new Goal() {
			{ setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

			@Override
			public boolean canUse() {
				return action().resting() || action() == Action.MOON_SHOT || action() == Action.ROOT_CAST;
			}

			@Override
			public void start() {
				getNavigation().stop();
			}

			@Override
			public void tick() {
				if (victim != null) getLookControl().setLookAt(victim, 30, 30);
			}
		});
	}

	public boolean waitingToRest() {
		return kind != Kind.ANCIENT_ENT && (getSquadOrder() == SquadOrder.HOLD
			|| (getSquadId().isEmpty() && getSquadOrder() == SquadOrder.FOLLOW && !entityData.get(DATA_SHOULD_FOLLOW)));
	}

	private void wakeUpNormally() {
		idleTicks = 0;
		if (action() == Action.SLEEP || action() == Action.SLEEP_IN) start(Action.SLEEP_OUT);
	}

	@Override
	public void setShouldFollowOwner(boolean value) {
		super.setShouldFollowOwner(value);
		if (!level().isClientSide) wakeUpNormally();
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!level().isClientSide) wakeUpNormally();
		return super.mobInteract(player, hand);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean hit = super.hurt(source, amount);
		if (hit && !level().isClientSide) {
			idleTicks = 0;
			if (action().resting()) start(Action.NONE);
		}
		return hit;
	}

	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || action().resting();
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel server) || !isAlive() || isNoAi()) return;

		LivingEntity target = getTarget();
		boolean alerted = !hadTarget && target != null;
		hadTarget = target != null;
		boolean safe = target == null && hurtTime == 0 && !isOnFire() && onGround()
			&& !isInWaterOrBubble() && !isInLava() && !isPassenger();
		if (action().resting() && !safe) start(Action.NONE);
		if (action().resting() && (!waitingToRest() || getDeltaMovement().horizontalDistanceSqr() >= 0.0001)) {
			wakeUpNormally();
		}

		if (kind == Kind.LUNAR_CHIMERA) tickGlide();
		Action current = action();
		if (current != Action.NONE) {
			elapsed++;
			if (elapsed == current.impact) impact(server, current);
			if (current.duration > 0 && elapsed >= current.duration) {
				start(switch (current) {
					case SLEEP_IN -> Action.SLEEP;
					case TAKEOFF -> Action.FLY;
					default -> Action.NONE;
				});
			}
			return;
		}

		if (safe && waitingToRest() && !isUsingItem() && !swinging && getNavigation().isDone()
			&& getDeltaMovement().horizontalDistanceSqr() < 0.0001) {
			if (++idleTicks >= 1200) start(Action.SLEEP_IN);
		} else {
			idleTicks = 0;
		}
		if (target == null || !target.isAlive() || isAllyOrSelf(target)) return;
		if (alerted && kind == Kind.GREAT_HUNT && !isWithinMeleeAttackRange(target)) {
			start(Action.ALERT);
		} else if (alerted && kind == Kind.ANCIENT_ENT && !isWithinMeleeAttackRange(target)) {
			start(Action.WAKE);
		} else if (kind != Kind.GREAT_HUNT && tickCount >= nextSpell && onGround()
			&& distanceToSqr(target) >= 25 && distanceToSqr(target) <= 196 && hasLineOfSight(target)) {
			start(kind == Kind.ANCIENT_ENT ? Action.ROOT_CAST : Action.MOON_SHOT);
			nextSpell = tickCount + 120;
		}
	}

	private void tickGlide() {
		if (action() == Action.TAKEOFF || action() == Action.FLY) {
			if (onGround() || isInWaterOrBubble() || isPassenger()) {
				start(Action.LAND);
			} else if (getDeltaMovement().y < 0) {
				fallDistance = 0;
				setDeltaMovement(getDeltaMovement().multiply(1, 0.65, 1));
			}
		} else if (action() == Action.NONE && !onGround() && fallDistance > 1 && !isInWaterOrBubble()
				&& !isPassenger()) {
			start(Action.TAKEOFF);
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		if (target != getTarget() || action().impact > 0 || action().resting() || action() == Action.FLY
			|| action() == Action.TAKEOFF) return false;
		start(switch (kind) {
			case ANCIENT_ENT -> random.nextBoolean() ? Action.SWEEP : Action.SLAM;
			case GREAT_HUNT -> Action.ANTLER_STRIKE;
			case LUNAR_CHIMERA -> Action.BITE;
		});
		return true;
	}

	private void impact(ServerLevel server, Action attack) {
		if (victim == null || victim != getTarget() || !victim.isAlive() || isAllyOrSelf(victim)
			|| !hasLineOfSight(victim)) return;
		if (attack == Action.MOON_SHOT || attack == Action.ROOT_CAST) {
			if (distanceToSqr(victim) > 256) return;
			if (attack == Action.ROOT_CAST) {
				EntRoots roots = new EntRoots(ModEntities.ENT_ROOTS, server);
				roots.sproutAt(victim);
				server.addFreshEntity(roots);
				roots.playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.4F, 0.7F);
				server.sendParticles(ParticleTypes.COMPOSTER, victim.getX(), victim.getY(), victim.getZ(),
					32, 0.5, 0.4, 0.5, 0.04);
				victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EntRoots.DURATION, 4), this);
				victim.hurt(damageSources().mobAttack(this), 6);
			} else {
				server.addFreshEntity(new LunarFireball(server, this, victim));
				playSound(SoundEvents.BLAZE_SHOOT, 0.7F, 1.5F);
			}
		} else if (isWithinMeleeAttackRange(victim)) {
			super.doHurtTarget(victim);
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "pose", 2, state -> {
			if (isDeadOrDying()) return state.setAndContinue(DEATH);
			Action current = action();
			if (current != Action.NONE) return state.setAndContinue(current.clip);
			if (hurtTime > (kind == Kind.LUNAR_CHIMERA ? 4 : 2)) return state.setAndContinue(HURT);
			if (!state.isMoving()) return state.setAndContinue(IDLE);
			return state.setAndContinue(isAggressive() ? kind.fast : WALK);
		}));
	}

	@Override public int meleeAttackIntervalTicks() { return kind == Kind.ANCIENT_ENT ? 44 : 28; }
	@Override protected int deathTicks() { return kind.deathTicks + 4; }
	@Override protected ParticleOptions ambientParticle() { return ParticleTypes.END_ROD; }
	@Override public String getRaceTranslationKey() { return "nomosiki.race.forest_spirit"; }
}
