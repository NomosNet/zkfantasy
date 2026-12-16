package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.registry.ModMenus;
import com.zkshogun.zkship.ship.ShipEntity;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArtilleryMenu extends AbstractContainerMenu {
	private final Container gun;
	private final Runnable fire;
	private final IntConsumer changeElevation;
	private final IntConsumer changePower;
	private final BooleanSupplier stillValid;
	private int elevation;
	private int power;
	private int mortarFlag;

	public ArtilleryMenu(int id, Inventory playerInventory, Container gun, boolean mortar, int elevation, int power, Runnable fire, IntConsumer changeElevation, IntConsumer changePower, BooleanSupplier stillValid) {
		super(ModMenus.ARTILLERY, id);
		this.gun = gun;
		this.fire = fire;
		this.changeElevation = changeElevation;
		this.changePower = changePower;
		this.stillValid = stillValid;
		this.elevation = elevation;
		this.power = ArtilleryFire.clampPower(power);
		this.mortarFlag = mortar ? 1 : 0;
		addSlot(new Slot(gun, 0, 44, 26) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(Items.GUNPOWDER);
			}
		});
		addSlot(new Slot(gun, 1, 116, 26) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return AmmoType.fromStack(stack) != null;
			}
		});
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 9; column++) {
				addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
			}
		}
		for (int column = 0; column < 9; column++) {
			addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
		}
		addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return ArtilleryMenu.this.elevation;
			}

			@Override
			public void set(int value) {
				ArtilleryMenu.this.elevation = value;
			}
		});
		addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return mortarFlag;
			}

			@Override
			public void set(int value) {
				mortarFlag = value;
			}
		});
		addDataSlot(new DataSlot() {
			@Override
			public int get() {
				return ArtilleryMenu.this.power;
			}

			@Override
			public void set(int value) {
				ArtilleryMenu.this.power = value;
			}
		});
	}

	public static ArtilleryMenu client(int id, Inventory inventory, GunRef ref) {
		return new ArtilleryMenu(id, inventory, new SimpleContainer(2), ref.mortar(), ref.mortar() ? 65 : 0, 1, () -> {
		}, value -> {
		}, value -> {
		}, () -> true);
	}

	public static ArtilleryMenu forShip(int id, Inventory inventory, ShipEntity ship, BlockPos local, boolean mortar) {
		ShipGunContainer stored = new ShipGunContainer(ship, local, mortar);
		GunState gun = stored.state();
		return new ArtilleryMenu(id, inventory, gun, mortar, gun.elevation(), gun.power(), () -> {
			var current = ship.storage().entryAt(local);
			if (current == null) {
				return;
			}
			boolean fired = gun.tryFire(ship.level(), current.state(), local, ship, inventory.player, () -> {
				if (!mortar) {
					ship.kickStoredBarrels(local, current.state());
				}
			});
			if (fired) {
				ship.syncBlocks();
			}
		}, gun::setElevation, gun::setPower, () -> ship.isAlive() && inventory.player.distanceTo(ship) < 12.0);
	}

	public int elevation() {
		return elevation;
	}

	public int power() {
		return power;
	}

	public boolean mortar() {
		return mortarFlag != 0;
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (!stillValid(player)) {
			return false;
		}
		if (id == 0 && mortar()) {
			elevation = Math.max(50, elevation - 5);
			changeElevation.accept(elevation);
			return true;
		}
		if (id == 1 && mortar()) {
			elevation = Math.min(80, elevation + 5);
			changeElevation.accept(elevation);
			return true;
		}
		if (id == 2) {
			fire.run();
			return true;
		}
		if (id == 3) {
			power = Math.max(1, power - 1);
			changePower.accept(power);
			return true;
		}
		if (id == 4) {
			power = Math.min(4, power + 1);
			changePower.accept(power);
			return true;
		}
		return false;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		ItemStack original = ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (slot != null && slot.hasItem()) {
			ItemStack stack = slot.getItem();
			original = stack.copy();
			if (index < 2) {
				if (!moveItemStackTo(stack, 2, slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (!moveItemStackTo(stack, 0, 2, false)) {
				return ItemStack.EMPTY;
			}
			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
		}
		return original;
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid.getAsBoolean();
	}
}
