package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class CushionSeat extends Entity {
	private BlockPos anchor = BlockPos.ZERO;

	public CushionSeat(EntityType<? extends CushionSeat> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
		this.setInvisible(true);
		this.setInvulnerable(true);
	}

	private CushionSeat(Level level, BlockPos anchor) {
		this(ModEntities.CUSHION_SEAT, level);
		this.anchor = anchor.immutable();
		Vec3 sit = CushionBlock.worldSit(this.anchor);
		setPos(sit.x, sit.y, sit.z);
	}

	public static boolean sit(Level level, BlockPos pos, LivingEntity rider) {
		if (!(level instanceof ServerLevel server) || occupied(server, pos)) {
			return false;
		}
		CushionSeat seat = new CushionSeat(server, pos);
		if (!server.addFreshEntity(seat) || !rider.startRiding(seat)) {
			seat.discard();
			return false;
		}
		return true;
	}

	public static boolean isOccupied(Level level, BlockPos pos) {
		return occupied(level, pos);
	}

	public static List<LivingEntity> ridersAt(Level level, BlockPos pos) {
		if (level.isClientSide) {
			return List.of();
		}
		List<LivingEntity> riders = new ArrayList<>();
		for (CushionSeat seat : level.getEntitiesOfClass(CushionSeat.class, new AABB(pos).inflate(1.0))) {
			if (!pos.equals(seat.anchor)) {
				continue;
			}
			for (Entity passenger : seat.getPassengers()) {
				if (passenger instanceof LivingEntity living) {
					riders.add(living);
				}
			}
		}
		return riders;
	}

	public static void releaseAt(Level level, BlockPos pos) {
		if (level.isClientSide) {
			return;
		}
		for (CushionSeat seat : level.getEntitiesOfClass(CushionSeat.class, new AABB(pos).inflate(1.0))) {
			if (pos.equals(seat.anchor)) {
				seat.release();
			}
		}
	}

	@Override
	public void tick() {
		baseTick();
		if (level().isClientSide || isRemoved()) {
			return;
		}
		if (!(level().getBlockState(anchor).getBlock() instanceof CushionBlock)) {
			release();
			return;
		}
		if (getPassengers().isEmpty() && tickCount > 2) {
			discard();
		}
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		Vec3 attachment = passenger.getVehicleAttachmentPoint(this);
		move.accept(passenger, getX() - attachment.x, getY() - attachment.y, getZ() - attachment.z);
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		return getPassengers().isEmpty();
	}

	@Override
	protected void removePassenger(Entity passenger) {
		super.removePassenger(passenger);
		if (!isRemoved() && getPassengers().isEmpty()) {
			discard();
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return position();
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean canBeCollidedWith() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putInt("x", anchor.getX());
		tag.putInt("y", anchor.getY());
		tag.putInt("z", anchor.getZ());
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		anchor = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
	}

	private void release() {
		if (isRemoved()) {
			return;
		}
		for (Entity passenger : new ArrayList<>(getPassengers())) {
			passenger.stopRiding();
		}
		if (!isRemoved()) {
			discard();
		}
	}

	private static boolean occupied(Level level, BlockPos pos) {
		List<CushionSeat> seats = level.getEntitiesOfClass(CushionSeat.class, new AABB(pos).inflate(1.0));
		for (CushionSeat seat : seats) {
			if (pos.equals(seat.anchor)) {
				return true;
			}
		}
		return false;
	}
}
