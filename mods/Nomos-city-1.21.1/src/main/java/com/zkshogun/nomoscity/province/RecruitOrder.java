package com.zkshogun.nomoscity.province;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public final class RecruitOrder {
	private final UUID id;
	private final String typeId;
	private final int count;
	private final UUID buyer;
	private final String buyerName;
	private final long baseTicks;
	private long readyAt;

	public RecruitOrder(UUID id, String typeId, int count, UUID buyer, String buyerName, long baseTicks, long readyAt) {
		this.id = id;
		this.typeId = typeId;
		this.count = count;
		this.buyer = buyer;
		this.buyerName = buyerName;
		this.baseTicks = baseTicks;
		this.readyAt = readyAt;
	}

	public UUID id() {
		return this.id;
	}

	public String typeId() {
		return this.typeId;
	}

	public int count() {
		return this.count;
	}

	public UUID buyer() {
		return this.buyer;
	}

	public String buyerName() {
		return this.buyerName;
	}

	public long baseTicks() {
		return this.baseTicks;
	}

	public long readyAt() {
		return this.readyAt;
	}

	public void readyAt(long readyAt) {
		this.readyAt = readyAt;
	}

	public CompoundTag writeNbt() {
		CompoundTag tag = new CompoundTag();
		tag.putUUID("Id", this.id);
		tag.putString("Type", this.typeId);
		tag.putInt("Count", this.count);
		tag.putUUID("Buyer", this.buyer);
		tag.putString("BuyerName", this.buyerName);
		tag.putLong("BaseTicks", this.baseTicks);
		tag.putLong("ReadyAt", this.readyAt);
		return tag;
	}

	public static RecruitOrder fromNbt(CompoundTag tag) {
		return new RecruitOrder(
			tag.getUUID("Id"),
			tag.getString("Type"),
			tag.getInt("Count"),
			tag.getUUID("Buyer"),
			tag.getString("BuyerName"),
			tag.getLong("BaseTicks"),
			tag.getLong("ReadyAt")
		);
	}
}
