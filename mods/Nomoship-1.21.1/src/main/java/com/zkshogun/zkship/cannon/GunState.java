package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.ship.ShipEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class GunState implements Container {
	public static final int CANNON_COOLDOWN = 30;
	public static final int MORTAR_COOLDOWN = 40;
	public static final int CANNON_RECOIL = 20;
	public static final int MORTAR_RECOIL = 10;
	public static final int BARREL_RECOIL = 20;
	public static final int DEFAULT_ELEVATION = 65;
	public static final int MIN_ELEVATION = 50;
	public static final int MAX_ELEVATION = 80;

	private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
	private final boolean mortar;
	private int cooldown;
	private int recoil;
	private int power = ArtilleryFire.MIN_POWER;
	private int elevation;
	private Runnable listener;

	private GunState(boolean mortar) {
		this.mortar = mortar;
		this.elevation = mortar ? DEFAULT_ELEVATION : 0;
	}

	public static GunState cannon() {
		return new GunState(false);
	}

	public static GunState mortar() {
		return new GunState(true);
	}

	public static GunState create(boolean mortar) {
		return new GunState(mortar);
	}

	public void setListener(Runnable listener) {
		this.listener = listener;
	}

	public int cooldown() {
		return cooldown;
	}

	public int recoil() {
		return recoil;
	}

	public int power() {
		return power;
	}

	public int elevation() {
		return elevation;
	}

	public boolean ready() {
		return cooldown == 0;
	}

	public void setPower(int value) {
		int next = ArtilleryFire.clampPower(value);
		if (next == power) {
			return;
		}
		power = next;
		setChanged();
	}

	public void setElevation(int value) {
		int next = mortar ? clampElevation(value) : value;
		if (next == elevation) {
			return;
		}
		elevation = next;
		setChanged();
	}

	public void setRecoil(int value) {
		recoil = Math.max(0, value);
	}

	public boolean tickTimers() {
		boolean changed = false;
		if (cooldown > 0) {
			cooldown--;
			changed = true;
		}
		if (recoil > 0) {
			recoil--;
			changed = true;
		}
		return changed;
	}

	public void tickRecoil() {
		if (recoil > 0) {
			recoil--;
		}
	}

	public boolean tryFire(Level level, BlockState state, BlockPos breech, ShipEntity ship, Player shooter, Runnable afterFired) {
		if (cooldown > 0) {
			return false;
		}
		int aim = mortar ? elevation : 0;
		return ArtilleryFire.tryFire(level, this, mortar, aim, power, state, breech, ship, shooter, () -> {
			cooldown = mortar ? MORTAR_COOLDOWN : CANNON_COOLDOWN;
			recoil = mortar ? MORTAR_RECOIL : CANNON_RECOIL;
			setChanged();
			if (afterFired != null) {
				afterFired.run();
			}
		});
	}

	public void read(CompoundTag tag, HolderLookup.Provider registries) {
		for (int slot = 0; slot < items.size(); slot++) {
			items.set(slot, ItemStack.EMPTY);
		}
		if (tag != null && registries != null && tag.contains("Items")) {
			ContainerHelper.loadAllItems(tag, items, registries);
		}
		cooldown = tag == null ? 0 : tag.getInt("Cooldown");
		recoil = tag == null ? 0 : tag.getInt("Recoil");
		power = ArtilleryFire.readPower(tag);
		if (tag != null && tag.contains("Elevation")) {
			int stored = tag.getInt("Elevation");
			elevation = mortar ? clampElevation(stored) : stored;
		} else {
			elevation = mortar ? DEFAULT_ELEVATION : 0;
		}
	}

	public void write(CompoundTag tag, HolderLookup.Provider registries) {
		if (registries != null) {
			ContainerHelper.saveAllItems(tag, items, registries);
		}
		tag.putInt("Cooldown", cooldown);
		tag.putInt("Recoil", recoil);
		tag.putInt("Power", power);
		tag.putInt("Elevation", elevation);
	}

	private static int clampElevation(int value) {
		return Math.max(MIN_ELEVATION, Math.min(MAX_ELEVATION, value));
	}

	@Override
	public int getContainerSize() {
		return 2;
	}

	@Override
	public boolean isEmpty() {
		return items.get(0).isEmpty() && items.get(1).isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack stack = ContainerHelper.removeItem(items, slot, amount);
		if (!stack.isEmpty()) {
			setChanged();
		}
		return stack;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		setChanged();
	}

	@Override
	public void setChanged() {
		if (listener != null) {
			listener.run();
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void clearContent() {
		items.clear();
		setChanged();
	}
}
