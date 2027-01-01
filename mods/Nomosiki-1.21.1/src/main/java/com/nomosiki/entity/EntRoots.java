package com.nomosiki.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Temporary, non-colliding roots. Their lifetime matches the immobilizing effect. */
public final class EntRoots extends Entity {
	public static final int DURATION = 60;
	private static final EntityDataAccessor<Long> START =
		SynchedEntityData.defineId(EntRoots.class, EntityDataSerializers.LONG);

	public EntRoots(EntityType<? extends EntRoots> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(START, 0L);
	}

	public void sproutAt(Entity target) {
		setPos(target.position());
		entityData.set(START, level().getGameTime());
	}

	public long age() {
		return level().getGameTime() - entityData.get(START);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide && age() >= DURATION) discard();
	}

	@Override protected void readAdditionalSaveData(CompoundTag tag) {}
	@Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
