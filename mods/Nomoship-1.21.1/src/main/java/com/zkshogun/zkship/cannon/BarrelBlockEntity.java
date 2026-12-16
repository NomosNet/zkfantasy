package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BarrelBlockEntity extends BlockEntity implements GeoBlockEntity {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	public int recoil;

	public BarrelBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.BARREL, pos, state);
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, BarrelBlockEntity barrel) {
		if (barrel.recoil > 0) {
			barrel.recoil--;
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, BarrelBlockEntity barrel) {
		if (barrel.recoil > 0) {
			barrel.recoil--;
			if (barrel.recoil == 0) {
				barrel.setChanged();
			}
		}
	}

	public static void kick(Level level, BlockPos breech, BlockState state) {
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		BlockPos cursor = breech.relative(facing);
		for (int i = 0; i < 8; i++) {
			if (!(level.getBlockEntity(cursor) instanceof BarrelBlockEntity barrel)) {
				break;
			}
			barrel.recoil = GunState.BARREL_RECOIL;
			barrel.setChanged();
			level.sendBlockUpdated(cursor, barrel.getBlockState(), barrel.getBlockState(), 3);
			cursor = cursor.relative(facing);
		}
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "recoil", 0, state -> {
			if (recoil > 0) {
				return state.setAndContinue(RawAnimation.begin().thenPlay("1"));
			}
			return state.setAndContinue(RawAnimation.begin().thenLoop("0"));
		}));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putInt("Recoil", recoil);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		recoil = tag.getInt("Recoil");
	}
}
