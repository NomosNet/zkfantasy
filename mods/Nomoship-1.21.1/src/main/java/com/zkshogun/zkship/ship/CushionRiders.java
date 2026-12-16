package com.zkshogun.zkship.ship;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;

public final class CushionRiders {
	private final Map<UUID, BlockPos> seats = new LinkedHashMap<>();

	public boolean isRider(UUID id) {
		return seats.containsKey(id);
	}

	public BlockPos seat(UUID id) {
		return seats.get(id);
	}

	public boolean occupied(BlockPos local) {
		for (BlockPos seat : seats.values()) {
			if (seat.equals(local)) {
				return true;
			}
		}
		return false;
	}

	public boolean mount(UUID id, BlockPos local) {
		if (seats.containsKey(id) || occupied(local)) {
			return false;
		}
		seats.put(id, local.immutable());
		return true;
	}

	public void dismount(UUID id) {
		seats.remove(id);
	}

	public List<UUID> clearCell(BlockPos local) {
		List<UUID> removed = new ArrayList<>();
		seats.entrySet().removeIf(entry -> {
			if (!entry.getValue().equals(local)) {
				return false;
			}
			removed.add(entry.getKey());
			return true;
		});
		return removed;
	}

	public Vec3 seatLocal(UUID id) {
		BlockPos seat = seats.get(id);
		return seat == null ? null : feet(seat);
	}

	public static Vec3 feet(BlockPos local) {
		return new Vec3(local.getX(), local.getY() + CushionBlock.SEAT_HEIGHT, local.getZ());
	}

	public CompoundTag toTag() {
		CompoundTag tag = new CompoundTag();
		ListTag list = new ListTag();
		for (Map.Entry<UUID, BlockPos> entry : seats.entrySet()) {
			CompoundTag seat = new CompoundTag();
			seat.putUUID("id", entry.getKey());
			seat.putInt("x", entry.getValue().getX());
			seat.putInt("y", entry.getValue().getY());
			seat.putInt("z", entry.getValue().getZ());
			list.add(seat);
		}
		tag.put("Riders", list);
		return tag;
	}

	public void read(CompoundTag tag) {
		seats.clear();
		if (tag == null || !tag.contains("Riders", Tag.TAG_LIST)) {
			return;
		}
		ListTag list = tag.getList("Riders", Tag.TAG_COMPOUND);
		for (Tag element : list) {
			if (!(element instanceof CompoundTag seat) || !seat.hasUUID("id")) {
				continue;
			}
			seats.put(seat.getUUID("id"), new BlockPos(seat.getInt("x"), seat.getInt("y"), seat.getInt("z")));
		}
	}

	public static CushionRiders fromTag(CompoundTag tag) {
		CushionRiders riders = new CushionRiders();
		riders.read(tag);
		return riders;
	}
}
