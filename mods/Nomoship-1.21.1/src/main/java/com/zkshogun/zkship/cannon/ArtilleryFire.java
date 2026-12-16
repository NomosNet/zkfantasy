package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.ship.ShipEntity;
import com.zkshogun.zkship.ship.ShipMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class ArtilleryFire {
	public static final int MIN_POWER = 1;
	public static final int MAX_POWER = 4;

	private ArtilleryFire() {
	}

	public static int clampPower(int power) {
		return Math.max(MIN_POWER, Math.min(MAX_POWER, power));
	}

	public static int readPower(CompoundTag tag) {
		if (tag == null || !tag.contains("Power")) {
			return MIN_POWER;
		}
		return clampPower(tag.getInt("Power"));
	}

	public static boolean tryFire(Level level, Container container, boolean mortar, int elevation, int power, BlockState state, BlockPos breech, ShipEntity ship, Player shooter, Runnable onFired) {
		int charge = clampPower(power);
		if (!(level instanceof ServerLevel server) || !hasCharge(container, charge)) {
			return false;
		}
		AmmoType ammo = AmmoType.fromStack(container.getItem(1));
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		float pitch = mortar ? elevation : 0.0F;
		float aimYaw = facing.toYRot() + (mortar ? 180.0F : 0.0F);
		Vec3 localDir = Vec3.directionFromRotation(-pitch, aimYaw);
		double reach = mortar ? 0.8 : 1.8;
		Vec3 localMuzzle = new Vec3(breech.getX() + localDir.x * reach, breech.getY() + 0.5 + localDir.y * reach, breech.getZ() + localDir.z * reach);
		Vec3 worldDir;
		Vec3 worldMuzzle;
		Vec3 shipVelocity = Vec3.ZERO;
		if (ship != null) {
			worldDir = ShipMath.rotate(localDir, ship.getYRot());
			worldMuzzle = ship.localToWorld(localMuzzle, ship.getYRot());
			shipVelocity = ship.getDeltaMovement();
		} else {
			worldDir = localDir;
			worldMuzzle = Vec3.atLowerCornerOf(breech).add(localMuzzle.x - breech.getX(), localMuzzle.y - breech.getY(), localMuzzle.z - breech.getZ());
		}
		double speed = mortar ? 1.1 + charge * 0.3 : 0.95 + charge * 0.35;
		ArtilleryProjectile projectile = new ArtilleryProjectile(server, shooter);
		projectile.setPos(worldMuzzle);
		projectile.setDeltaMovement(worldDir.scale(speed).add(shipVelocity));
		projectile.configure(ammo, mortar, ship == null ? -1 : ship.getId());
		server.addFreshEntity(projectile);
		container.getItem(0).shrink(charge);
		container.getItem(1).shrink(1);
		container.setChanged();
		server.playSound(null, worldMuzzle.x, worldMuzzle.y, worldMuzzle.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.2F, mortar ? 0.7F : 1.15F);
		server.sendParticles(ParticleTypes.SMOKE, worldMuzzle.x, worldMuzzle.y, worldMuzzle.z, 12, 0.1, 0.1, 0.1, 0.02);
		server.sendParticles(ParticleTypes.FLAME, worldMuzzle.x, worldMuzzle.y, worldMuzzle.z, 6, 0.05, 0.05, 0.05, 0.01);
		onFired.run();
		return true;
	}

	public static boolean hasCharge(Container container, int power) {
		ItemStack powder = container.getItem(0);
		return powder.is(Items.GUNPOWDER) && powder.getCount() >= clampPower(power) && AmmoType.fromStack(container.getItem(1)) != null;
	}
}
