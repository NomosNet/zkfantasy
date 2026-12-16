package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.cannon.BarrelBlock;
import com.zkshogun.zkship.cannon.CannonBlock;
import com.zkshogun.zkship.cannon.GunState;
import com.zkshogun.zkship.cannon.MortarBlock;
import com.zkshogun.zkship.cannon.ShipGunContainer;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class ShipGuns {
	private final ShipEntity ship;

	ShipGuns(ShipEntity ship) {
		this.ship = ship;
	}

	void kickStoredBarrels(BlockPos breech, BlockState state) {
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		BlockPos cursor = breech.relative(facing);
		for (int i = 0; i < 8; i++) {
			ShipBlockStorage.Entry barrel = ship.storage().entryAt(cursor);
			if (barrel == null || !(barrel.state().getBlock() instanceof BarrelBlock)) {
				break;
			}
			CompoundTag tag = barrel.blockEntity() == null ? new CompoundTag() : barrel.blockEntity();
			tag.putInt("Recoil", GunState.BARREL_RECOIL);
			barrel.setBlockEntity(tag);
			cursor = cursor.relative(facing);
		}
	}

	void decayGunTimers() {
		for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
			Block block = entry.state().getBlock();
			if (block instanceof BarrelBlock) {
				decayBarrel(entry);
				continue;
			}
			if (!(block instanceof CannonBlock) && !(block instanceof MortarBlock)) {
				continue;
			}
			ShipGunContainer stored = new ShipGunContainer(ship, entry.local(), block instanceof MortarBlock);
			if (stored.state().tickTimers()) {
				stored.save();
			}
		}
	}

	void tickGunCooldowns() {
		decayGunTimers();
		for (ShipBlockStorage.Entry entry : new ArrayList<>(ship.storage().entries())) {
			Block block = entry.state().getBlock();
			boolean mortar = block instanceof MortarBlock;
			if (!(block instanceof CannonBlock) && !mortar) {
				continue;
			}
			if (!ShipSignal.powered(ship.storage(), entry.local())) {
				continue;
			}
			ShipGunContainer stored = new ShipGunContainer(ship, entry.local(), mortar);
			boolean fired = stored.state().tryFire(ship.level(), entry.state(), entry.local(), ship, null, () -> {
				if (!mortar) {
					kickStoredBarrels(entry.local(), entry.state());
				}
			});
			if (fired) {
				ship.syncBlocks();
			}
		}
	}

	private static void decayBarrel(ShipBlockStorage.Entry entry) {
		CompoundTag tag = entry.blockEntity();
		if (tag == null) {
			return;
		}
		int recoil = tag.getInt("Recoil");
		if (recoil <= 0) {
			return;
		}
		tag.putInt("Recoil", recoil - 1);
		entry.setBlockEntity(tag);
	}
}
