package com.nomosiki.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Large hireable melee monster. Shares the infantry goals and the rig of the converted Figura boss models.
 * Fights bare-handed: damage comes from the attack attribute.
 */
public abstract class BossMonsterEntity extends NomosikEntity implements GeoEntity {
	public static final int PARTICLE_EMITTERS = 2;
	private static final int PARTICLE_INTERVAL_TICKS = 7;
	/** Emitter offsets older than this are stale (the model was off screen). */
	private static final int EMITTER_MAX_AGE_TICKS = 5;
	/** Long enough for the 1.12 s death animation to finish and hold. */
	private static final int DEATH_TICKS = 30;
	private static final int MOVE_TRANSITION_TICKS = 4;
	private static final int DEATH_TRANSITION_TICKS = 2;
	private static final int ATTACK_TRANSITION_TICKS = 1;
	private static final int ATTACK_MAX_TICKS = 12;

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation SPRINT = RawAnimation.begin().thenLoop("sprint");
	private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

	private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

	private boolean attackPending;
	private boolean attackPlaying;
	private int attackStartTick;
	private final @Nullable Vec3[] emitterOffsets = new Vec3[PARTICLE_EMITTERS];
	private int emitterTick = Integer.MIN_VALUE / 2;

	protected BossMonsterEntity(EntityType<? extends BossMonsterEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return NomosikEntity.createAttributes()
			.add(Attributes.MAX_HEALTH, 80.0)
			.add(Attributes.ATTACK_DAMAGE, 8.0)
			.add(Attributes.ARMOR, 6.0)
			.add(Attributes.MOVEMENT_SPEED, 0.26);
	}

	protected abstract ParticleOptions ambientParticle();

	protected double ambientParticleRise() {
		return 0.0;
	}

	protected int deathTicks() {
		return DEATH_TICKS;
	}

	protected int attackMaxTicks() {
		return ATTACK_MAX_TICKS;
	}

	@Override
	protected boolean usesStarterGear() {
		return false;
	}

	@Override
	public void swing(InteractionHand hand, boolean updateSelf) {
		if (this.level().isClientSide() && (!this.swinging || this.swingTime >= 3 || this.swingTime < 0)) {
			this.attackPending = true;
			this.attackStartTick = this.tickCount;
		}
		super.swing(hand, updateSelf);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.tickAmbientParticles();
		}
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		// Arms reach well past the hitbox.
		return super.getBoundingBoxForCulling().inflate(1.0, 0.5, 1.0);
	}

	@Override
	protected void tickDeath() {
		this.deathTime++;
		if (this.deathTime >= this.deathTicks() && !this.level().isClientSide() && !this.isRemoved()) {
			this.level().broadcastEntityEvent(this, (byte) 60);
			this.remove(Entity.RemovalReason.KILLED);
		}
	}

	/** Called by the renderer with the animated emitter position relative to the entity origin. */
	public void setEmitterOffset(int index, Vec3 offset) {
		this.emitterOffsets[index] = offset;
		this.emitterTick = this.tickCount;
	}

	private void tickAmbientParticles() {
		if (this.isDeadOrDying() || this.isGuiPreview() || this.isInvisible()) {
			return;
		}
		if (Math.floorMod(this.tickCount + this.getId(), PARTICLE_INTERVAL_TICKS) != 0
			|| this.tickCount - this.emitterTick > EMITTER_MAX_AGE_TICKS) {
			return;
		}
		for (Vec3 offset : this.emitterOffsets) {
			if (offset != null) {
				this.level().addParticle(this.ambientParticle(),
					this.getX() + offset.x, this.getY() + offset.y, this.getZ() + offset.z,
					0.0, this.ambientParticleRise(), 0.0);
			}
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "movement", MOVE_TRANSITION_TICKS, state -> {
			if (this.isDeadOrDying()) {
				state.getController().transitionLength(DEATH_TRANSITION_TICKS);
				return state.setAndContinue(DEATH);
			}
			if (state.isMoving()) {
				return state.setAndContinue(this.isAggressive() ? SPRINT : WALK);
			}
			return state.setAndContinue(IDLE);
		}));
		controllers.add(new AnimationController<>(this, "attack", ATTACK_TRANSITION_TICKS, state -> {
			if (this.isDeadOrDying()) {
				this.attackPending = false;
				this.attackPlaying = false;
				return PlayState.STOP;
			}
			boolean fresh = this.tickCount - this.attackStartTick <= this.attackMaxTicks();
			if (this.attackPending) {
				this.attackPending = false;
				if (fresh) {
					this.attackPlaying = true;
					state.getController().forceAnimationReset();
					return state.setAndContinue(ATTACK);
				}
			}
			if (this.attackPlaying && fresh && !state.getController().hasAnimationFinished()) {
				return PlayState.CONTINUE;
			}
			this.attackPlaying = false;
			return PlayState.STOP;
		}));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.animCache;
	}
}
