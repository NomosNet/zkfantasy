package com.nomosiki.entity;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class RidingStagEntity extends Horse implements GeoEntity {
	public static final float SEAT_HEIGHT = 1.44375F;
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation TROT = RawAnimation.begin().thenLoop("trot");
	private static final RawAnimation GALLOP = RawAnimation.begin().thenLoop("gallop");
	private static final RawAnimation GRAZE = RawAnimation.begin().thenLoop("graze");
	private static final RawAnimation JUMP = RawAnimation.begin().thenPlayAndHold("jump");
	private static final RawAnimation HURT = RawAnimation.begin().thenPlay("hurt");
	private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

	public RidingStagEntity(EntityType<? extends RidingStagEntity> type, Level level) {
		super(type, level);
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			MobSpawnType reason, SpawnGroupData data) {
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
		setAge(0);
		setTamed(true);
		setPersistenceRequired();
		if (!isSaddled()) equipSaddle(new ItemStack(Items.SADDLE), SoundSource.NEUTRAL);
		return result;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "movement", 2, state -> {
			if (isDeadOrDying()) return state.setAndContinue(DEATH);
			if (hurtTime > 4) return state.setAndContinue(HURT);
			if (!onGround() && !isInWater()) return state.setAndContinue(JUMP);
			if (!state.isMoving()) return state.setAndContinue(isEating() && !isVehicle() ? GRAZE : IDLE);
			double speed = Math.hypot(getX() - xo, getZ() - zo);
			return state.setAndContinue(speed > 0.28 ? GALLOP : speed > 0.13 ? TROT : WALK);
		}));
	}
}
