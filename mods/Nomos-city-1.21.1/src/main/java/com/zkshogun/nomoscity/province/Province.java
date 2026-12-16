package com.zkshogun.nomoscity.province;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class Province {
	public static final int GRANARY_SLOTS = 9;
	private final UUID id;
	private final String dimension;
	private final BlockPos pos;
	private String name = "";
	private String faction = "";
	private int level;
	private int levelRequest = -1;
	private ProvinceReligion religion = ProvinceReligion.FOLK;
	private String religionRequest = "";
	private int radius;
	private final List<UUID> garrison = new ArrayList<>();
	private final List<UUID> workers = new ArrayList<>();
	private final List<RecruitOrder> orders = new ArrayList<>();
	private final List<RecruitOrder> workerOrders = new ArrayList<>();
	private final NonNullList<ItemStack> granary = NonNullList.withSize(GRANARY_SLOTS, ItemStack.EMPTY);
	private final Set<Long> chunks = new LinkedHashSet<>();

	public Province(UUID id, String dimension, BlockPos pos, int radius) {
		this.id = id;
		this.dimension = dimension;
		this.pos = pos.immutable();
		this.radius = radius;
	}

	public UUID id() {
		return this.id;
	}

	public String dimension() {
		return this.dimension;
	}

	public BlockPos pos() {
		return this.pos;
	}

	public String name() {
		return this.name;
	}

	public void name(String name) {
		this.name = name;
	}

	public String faction() {
		return this.faction;
	}

	public void faction(String faction) {
		this.faction = faction == null ? "" : faction;
	}

	public boolean claimed() {
		return !this.faction.isEmpty();
	}

	public int level() {
		return this.level;
	}

	public void level(int level) {
		this.level = level;
	}

	public int levelRequest() {
		return this.levelRequest;
	}

	public void levelRequest(int levelRequest) {
		this.levelRequest = levelRequest;
	}

	public void clearLevelRequest() {
		this.levelRequest = -1;
	}

	public boolean levelRequestPending() {
		return this.levelRequest >= 0 && this.levelRequest == this.level;
	}

	public ProvinceReligion religion() {
		return this.religion;
	}

	public void religion(ProvinceReligion religion) {
		this.religion = religion;
	}

	public String religionRequest() {
		return this.religionRequest;
	}

	public void religionRequest(String religionRequest) {
		this.religionRequest = religionRequest == null ? "" : religionRequest;
	}

	public void clearReligionRequest() {
		this.religionRequest = "";
	}

	public boolean religionRequestPending() {
		return this.religion.id().equals(this.religionRequest);
	}

	public Set<Long> chunks() {
		return this.chunks;
	}

	public boolean hasChunk(long key) {
		return this.chunks.contains(key);
	}

	public void addChunk(long key) {
		this.chunks.add(key);
	}

	public void removeChunk(long key) {
		this.chunks.remove(key);
	}

	public void clearChunks() {
		this.chunks.clear();
	}

	public int radius() {
		return this.radius;
	}

	public void radius(int radius) {
		this.radius = radius;
	}

	public List<UUID> garrison() {
		return this.garrison;
	}

	public List<UUID> workers() {
		return this.workers;
	}

	public List<RecruitOrder> orders() {
		return this.orders;
	}

	public List<RecruitOrder> workerOrders() {
		return this.workerOrders;
	}

	public NonNullList<ItemStack> granary() {
		return this.granary;
	}

	public int pendingCount() {
		return pending(this.orders);
	}

	public int pendingWorkerCount() {
		return pending(this.workerOrders);
	}

	private static int pending(List<RecruitOrder> orders) {
		int total = 0;
		for (RecruitOrder order : orders) {
			total += order.count();
		}
		return total;
	}

	public CompoundTag writeNbt(HolderLookup.Provider lookup) {
		CompoundTag tag = new CompoundTag();
		tag.putUUID("Id", this.id);
		tag.putString("Dim", this.dimension);
		tag.putInt("X", this.pos.getX());
		tag.putInt("Y", this.pos.getY());
		tag.putInt("Z", this.pos.getZ());
		tag.putString("Name", this.name);
		tag.putString("Faction", this.faction);
		tag.putInt("Level", this.level);
		tag.putInt("LevelRequest", this.levelRequest);
		tag.putString("Religion", this.religion.id());
		tag.putString("ReligionRequest", this.religionRequest);
		tag.putInt("Radius", this.radius);
		ListTag chunksTag = new ListTag();
		for (long chunk : this.chunks) {
			CompoundTag chunkTag = new CompoundTag();
			chunkTag.putInt("X", ClaimChunks.x(chunk));
			chunkTag.putInt("Z", ClaimChunks.z(chunk));
			chunksTag.add(chunkTag);
		}
		tag.put("Chunks", chunksTag);
		ListTag garrisonTag = new ListTag();
		for (UUID soldier : this.garrison) {
			CompoundTag soldierTag = new CompoundTag();
			soldierTag.putUUID("Id", soldier);
			garrisonTag.add(soldierTag);
		}
		tag.put("Garrison", garrisonTag);
		ListTag ordersTag = new ListTag();
		for (RecruitOrder order : this.orders) {
			ordersTag.add(order.writeNbt());
		}
		tag.put("Orders", ordersTag);
		ListTag workersTag = new ListTag();
		for (UUID worker : this.workers) {
			CompoundTag workerTag = new CompoundTag();
			workerTag.putUUID("Id", worker);
			workersTag.add(workerTag);
		}
		tag.put("Workers", workersTag);
		ListTag workerOrdersTag = new ListTag();
		for (RecruitOrder order : this.workerOrders) {
			workerOrdersTag.add(order.writeNbt());
		}
		tag.put("WorkerOrders", workerOrdersTag);
		ListTag granaryTag = new ListTag();
		for (ItemStack stack : this.granary) {
			if (stack.isEmpty()) {
				granaryTag.add(new CompoundTag());
			} else {
				Tag saved = stack.save(lookup);
				granaryTag.add(saved instanceof CompoundTag compound ? compound : new CompoundTag());
			}
		}
		tag.put("Granary", granaryTag);
		return tag;
	}

	public static Province fromNbt(CompoundTag tag, HolderLookup.Provider lookup) {
		Province province = new Province(
			tag.hasUUID("Id") ? tag.getUUID("Id") : UUID.randomUUID(),
			tag.getString("Dim"),
			new BlockPos(tag.getInt("X"), tag.getInt("Y"), tag.getInt("Z")),
			tag.getInt("Radius")
		);
		province.name = tag.getString("Name");
		province.faction = tag.getString("Faction");
		province.level = tag.getInt("Level");
		province.levelRequest = tag.contains("LevelRequest", Tag.TAG_INT) ? tag.getInt("LevelRequest") : -1;
		province.religion = ProvinceReligion.byId(tag.getString("Religion"));
		province.religionRequest = tag.getString("ReligionRequest");
		if (tag.contains("Chunks", Tag.TAG_LIST)) {
			ListTag chunksTag = tag.getList("Chunks", Tag.TAG_COMPOUND);
			for (int i = 0; i < chunksTag.size(); i++) {
				CompoundTag chunkTag = chunksTag.getCompound(i);
				province.chunks.add(ClaimChunks.key(chunkTag.getInt("X"), chunkTag.getInt("Z")));
			}
		}
		ListTag garrisonTag = tag.getList("Garrison", Tag.TAG_COMPOUND);
		for (int i = 0; i < garrisonTag.size(); i++) {
			CompoundTag soldierTag = garrisonTag.getCompound(i);
			if (soldierTag.hasUUID("Id")) {
				province.garrison.add(soldierTag.getUUID("Id"));
			}
		}
		ListTag ordersTag = tag.getList("Orders", Tag.TAG_COMPOUND);
		for (int i = 0; i < ordersTag.size(); i++) {
			province.orders.add(RecruitOrder.fromNbt(ordersTag.getCompound(i)));
		}
		ListTag workersTag = tag.getList("Workers", Tag.TAG_COMPOUND);
		for (int i = 0; i < workersTag.size(); i++) {
			CompoundTag workerTag = workersTag.getCompound(i);
			if (workerTag.hasUUID("Id")) {
				province.workers.add(workerTag.getUUID("Id"));
			}
		}
		ListTag workerOrdersTag = tag.getList("WorkerOrders", Tag.TAG_COMPOUND);
		for (int i = 0; i < workerOrdersTag.size(); i++) {
			province.workerOrders.add(RecruitOrder.fromNbt(workerOrdersTag.getCompound(i)));
		}
		if (tag.contains("Granary")) {
			ListTag granaryTag = tag.getList("Granary", Tag.TAG_COMPOUND);
			for (int i = 0; i < granaryTag.size() && i < GRANARY_SLOTS; i++) {
				province.granary.set(i, ItemStack.parseOptional(lookup, granaryTag.getCompound(i)));
			}
		}
		return province;
	}
}
