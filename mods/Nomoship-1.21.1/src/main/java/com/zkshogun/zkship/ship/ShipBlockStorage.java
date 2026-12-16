package com.zkshogun.zkship.ship;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class ShipBlockStorage {
	public static final class Entry {
		private final BlockPos local;
		private final Consumer<BlockPos> onChange;
		private BlockState state;
		private CompoundTag blockEntity;

		public Entry(BlockPos local, BlockState state, CompoundTag blockEntity) {
			this(local, state, blockEntity, null);
		}

		Entry(BlockPos local, BlockState state, CompoundTag blockEntity, Consumer<BlockPos> onChange) {
			this.local = local.immutable();
			this.state = state;
			this.blockEntity = blockEntity;
			this.onChange = onChange;
		}

		public BlockPos local() {
			return local;
		}

		public BlockState state() {
			return state;
		}

		public void setState(BlockState state) {
			this.state = state;
			changed();
		}

		public CompoundTag blockEntity() {
			return blockEntity;
		}

		public void setBlockEntity(CompoundTag blockEntity) {
			this.blockEntity = blockEntity;
			changed();
		}

		private void changed() {
			if (onChange != null) {
				onChange.accept(local);
			}
		}
	}

	private final List<Entry> entries = new ArrayList<>();
	private final Map<BlockPos, Integer> index = new HashMap<>();
	private final Set<BlockPos> pendingDirty = new HashSet<>();
	private final Set<BlockPos> pendingRemovals = new HashSet<>();

	public List<Entry> entries() {
		return entries;
	}

	public int size() {
		return entries.size();
	}

	public BlockState stateAt(BlockPos local) {
		Integer slot = index.get(local);
		return slot == null ? null : entries.get(slot).state;
	}

	public Entry entryAt(BlockPos local) {
		Integer slot = index.get(local);
		return slot == null ? null : entries.get(slot);
	}

	public Entry entryAt(int x, int y, int z) {
		return entryAt(new BlockPos(x, y, z));
	}

	public void forEachInBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, Consumer<Entry> action) {
		if (minX > maxX || minY > maxY || minZ > maxZ) {
			return;
		}
		long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
		if (volume > 64L) {
			return;
		}
		for (int x = minX; x <= maxX; x++) {
			for (int y = minY; y <= maxY; y++) {
				for (int z = minZ; z <= maxZ; z++) {
					Entry entry = entryAt(x, y, z);
					if (entry != null) {
						action.accept(entry);
					}
				}
			}
		}
	}

	public boolean contains(BlockPos local) {
		return index.containsKey(local);
	}

	public void put(BlockPos local, BlockState state, CompoundTag blockEntity) {
		BlockPos key = local.immutable();
		Integer slot = index.get(key);
		if (slot == null) {
			index.put(key, entries.size());
			entries.add(new Entry(key, state, blockEntity, this::markDirty));
		} else {
			Entry entry = entries.get(slot);
			entry.setState(state);
			entry.setBlockEntity(blockEntity);
		}
		markDirty(key);
	}

	public Entry remove(BlockPos local) {
		Integer slot = index.remove(local);
		if (slot == null) {
			return null;
		}
		int last = entries.size() - 1;
		Entry removed = entries.get(slot);
		if (slot != last) {
			Entry swapped = entries.get(last);
			entries.set(slot, swapped);
			index.put(swapped.local(), slot);
		}
		entries.remove(last);
		pendingDirty.remove(removed.local());
		pendingRemovals.add(removed.local());
		return removed;
	}

	public void discardPendingSync() {
		pendingDirty.clear();
		pendingRemovals.clear();
	}

	public void drainSync(List<Entry> changed, List<BlockPos> removed) {
		for (BlockPos pos : pendingDirty) {
			Entry entry = entryAt(pos);
			if (entry != null) {
				changed.add(entry);
			}
		}
		removed.addAll(pendingRemovals);
		pendingDirty.clear();
		pendingRemovals.clear();
	}

	private void markDirty(BlockPos local) {
		BlockPos key = local.immutable();
		pendingRemovals.remove(key);
		pendingDirty.add(key);
	}

	public void clear() {
		entries.clear();
		index.clear();
		pendingDirty.clear();
		pendingRemovals.clear();
	}

	public AABB localBounds() {
		if (entries.isEmpty()) {
			return new AABB(0, 0, 0, 1, 1, 1);
		}
		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		int maxZ = Integer.MIN_VALUE;
		for (Entry entry : entries) {
			BlockPos pos = entry.local();
			minX = Math.min(minX, pos.getX());
			minY = Math.min(minY, pos.getY());
			minZ = Math.min(minZ, pos.getZ());
			maxX = Math.max(maxX, pos.getX() + 1);
			maxY = Math.max(maxY, pos.getY() + 1);
			maxZ = Math.max(maxZ, pos.getZ() + 1);
		}
		return new AABB(minX - 0.5, minY, minZ - 0.5, maxX - 0.5, maxY, maxZ - 0.5);
	}
}
