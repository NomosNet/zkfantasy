package com.nomosiki.entity;

import com.nomosiki.entity.ai.NomosikFollowOwnerGoal;
import com.nomosiki.entity.ai.NomosikGuardGoal;
import com.nomosiki.entity.ai.NomosikHurtByTargetGoal;
import com.nomosiki.entity.ai.NomosikMeleeAttackGoal;
import com.nomosiki.entity.ai.NomosikMoveToBlockGoal;
import com.nomosiki.entity.ai.NomosikSeekAttackZoneGoal;
import com.nomosiki.entity.ai.NomosikSeekFormationGoal;
import com.nomosiki.entity.ai.NomosikShieldBlockGoal;
import com.nomosiki.entity.ai.NomosikSquadIdleStrollGoal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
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
 * Infantry mermaid. Swims with the squad and fights in melee.
 * The model and textures come from Neo Elementals.
 */
public class MermaidEntity extends NomosikEntity implements GeoEntity {
	public static final int SKIN_COUNT = 4;
	public static final String NBT_SKIN = "MermaidSkin";
	/** Water travel is this much faster than the shared infantry walk speed. */
	private static final float WATER_SPEED_SCALE = 1.8F;

	private static final EntityDataAccessor<Integer> DATA_SKIN =
		SynchedEntityData.defineId(MermaidEntity.class, EntityDataSerializers.INT);

	private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

	private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

	public MermaidEntity(EntityType<? extends MermaidEntity> type, Level level) {
		super(type, level);
	}

	public boolean isAbyss() {
		return false;
	}

	public int getSkinIndex() {
		return Math.floorMod(this.entityData.get(DATA_SKIN), SKIN_COUNT);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_SKIN, 0);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new AmphibiousPathNavigation(this, level);
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public void travel(Vec3 travelVector) {
		if (this.isControlledByLocalInstance() && this.isInWater()) {
			this.moveRelative(this.getSpeed() * WATER_SPEED_SCALE, travelVector);
			this.move(MoverType.SELF, this.getDeltaMovement());
			this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
			if (this.getTarget() == null) {
				this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.005, 0.0));
			}
			return;
		}
		super.travel(travelVector);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new NomosikMeleeAttackGoal(this, 1.05, true));
		this.goalSelector.addGoal(2, new NomosikShieldBlockGoal(this));
		this.goalSelector.addGoal(3, new NomosikSeekFormationGoal(this));
		this.goalSelector.addGoal(4, new NomosikMoveToBlockGoal(this));
		this.goalSelector.addGoal(5, new NomosikSeekAttackZoneGoal(this));
		this.goalSelector.addGoal(6, new NomosikGuardGoal(this));
		this.goalSelector.addGoal(7, new NomosikFollowOwnerGoal(this, 1.05F, 10.0F, 2.5F));
		this.goalSelector.addGoal(8, new NomosikSquadIdleStrollGoal(this, 0.9));
		this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new NomosikHurtByTargetGoal(this));
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);
		this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
		if (!this.isAbyss()) {
			this.entityData.set(DATA_SKIN, this.getRandom().nextInt(SKIN_COUNT));
		}
		return data;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt(NBT_SKIN, this.getSkinIndex());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains(NBT_SKIN)) {
			this.entityData.set(DATA_SKIN, Math.floorMod(tag.getInt(NBT_SKIN), SKIN_COUNT));
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "tail", 6, state -> {
			if (state.isMoving() || state.getAnimatable().isInWater()) {
				return state.setAndContinue(SWIM);
			}
			return state.setAndContinue(IDLE);
		}));
		controllers.add(new AnimationController<>(this, "attack", 2, state -> {
			if (state.getAnimatable().swinging) {
				return state.setAndContinue(ATTACK);
			}
			return PlayState.STOP;
		}));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.animCache;
	}
}
