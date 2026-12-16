package com.zkshogun.nomoscity.province;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

public final class ProvinceSavedData extends SavedData {
	public static final String DATA_ID = "nomos_city_provinces";
	private final List<Province> provinces = new ArrayList<>();

	public static Factory<ProvinceSavedData> factory() {
		return new Factory<>(ProvinceSavedData::new, ProvinceSavedData::fromNbt, DataFixTypes.LEVEL);
	}

	public static ProvinceSavedData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(factory(), DATA_ID);
	}

	public List<Province> all() {
		return this.provinces;
	}

	public Province find(String dimension, BlockPos pos) {
		for (Province province : this.provinces) {
			if (province.dimension().equals(dimension) && province.pos().equals(pos)) {
				return province;
			}
		}
		return null;
	}

	public Province findByName(String name) {
		for (Province province : this.provinces) {
			if (!province.name().isEmpty() && province.name().equalsIgnoreCase(name)) {
				return province;
			}
		}
		return null;
	}

	public boolean nameTaken(String name, Province except) {
		for (Province province : this.provinces) {
			if (province == except) {
				continue;
			}
			if (!province.name().isEmpty() && province.name().equalsIgnoreCase(name)) {
				return true;
			}
		}
		return false;
	}

	public void add(Province province) {
		this.provinces.add(province);
		this.setDirty();
	}

	public void remove(String dimension, BlockPos pos) {
		if (this.provinces.removeIf(province -> province.dimension().equals(dimension) && province.pos().equals(pos))) {
			this.setDirty();
		}
	}

	private static ProvinceSavedData fromNbt(CompoundTag tag, HolderLookup.Provider lookup) {
		ProvinceSavedData data = new ProvinceSavedData();
		ListTag list = tag.getList("Provinces", Tag.TAG_COMPOUND);
		for (int i = 0; i < list.size(); i++) {
			data.provinces.add(Province.fromNbt(list.getCompound(i), lookup));
		}
		return data;
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
		ListTag list = new ListTag();
		for (Province province : this.provinces) {
			list.add(province.writeNbt(lookup));
		}
		tag.put("Provinces", list);
		return tag;
	}
}
