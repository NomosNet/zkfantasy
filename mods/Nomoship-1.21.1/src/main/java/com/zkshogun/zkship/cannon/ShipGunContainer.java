package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.ship.ShipBlockStorage;
import com.zkshogun.zkship.ship.ShipEntity;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public final class ShipGunContainer {
	private final ShipEntity ship;
	private final BlockPos local;
	private final GunState state;

	public ShipGunContainer(ShipEntity ship, BlockPos local, boolean mortar) {
		this.ship = ship;
		this.local = local.immutable();
		this.state = GunState.create(mortar);
		ShipBlockStorage.Entry entry = entry();
		if (entry != null && entry.blockEntity() != null) {
			state.read(entry.blockEntity(), ship.registryAccess());
		}
		state.setListener(this::save);
	}

	public GunState state() {
		return state;
	}

	public void save() {
		ShipBlockStorage.Entry entry = entry();
		if (entry == null) {
			return;
		}
		CompoundTag tag = entry.blockEntity() == null ? new CompoundTag() : entry.blockEntity().copy();
		state.write(tag, ship.registryAccess());
		entry.setBlockEntity(tag);
	}

	private ShipBlockStorage.Entry entry() {
		return ship.storage().entryAt(local);
	}

	public static ListTag saveItems(Container container, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			CompoundTag tag = new CompoundTag();
			tag.putByte("Slot", (byte) i);
			list.add(stack.save(registries, tag));
		}
		return list;
	}

	public static void loadItems(Container container, CompoundTag tag, HolderLookup.Provider registries) {
		if (!tag.contains("Items", Tag.TAG_LIST)) {
			return;
		}
		ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
		for (Tag element : list) {
			if (!(element instanceof CompoundTag itemTag)) {
				continue;
			}
			int slot = itemTag.getByte("Slot") & 255;
			if (slot >= container.getContainerSize()) {
				continue;
			}
			Optional<ItemStack> parsed = ItemStack.parse(registries, itemTag);
			parsed.ifPresent(stack -> container.setItem(slot, stack));
		}
	}
}
