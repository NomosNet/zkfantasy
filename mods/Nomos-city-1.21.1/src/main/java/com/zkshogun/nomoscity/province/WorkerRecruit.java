package com.zkshogun.nomoscity.province;

import org.jetbrains.annotations.Nullable;

public enum WorkerRecruit {
	MINER("miner", "zk-workers:human_miner", "entity.zk-workers.human_miner"),
	FARMER("farmer", "zk-workers:human_farmer", "entity.zk-workers.human_farmer"),
	LUMBERJACK("lumberjack", "zk-workers:human_lumberjack", "entity.zk-workers.human_lumberjack"),
	COURIER("courier", "zk-workers:human_courier", "entity.zk-workers.human_courier"),
	CHICKEN("chicken_breeder", "zk-workers:human_chicken_breeder", "entity.zk-workers.human_chicken_breeder"),
	COW("cow_breeder", "zk-workers:human_cow_breeder", "entity.zk-workers.human_cow_breeder"),
	SHEEP("sheep_breeder", "zk-workers:human_sheep_breeder", "entity.zk-workers.human_sheep_breeder"),
	PIG("pig_breeder", "zk-workers:human_pig_breeder", "entity.zk-workers.human_pig_breeder"),
	BUILDER("builder", "zk-workers:human_builder", "entity.zk-workers.human_builder"),
	SMELTER("smelter", "zk-workers:human_smelter", "entity.zk-workers.human_smelter"),
	FISHER("fisher", "zk-workers:human_fisher", "entity.zk-workers.human_fisher"),
	CRAFTER("crafter", "zk-workers:human_crafter", "entity.zk-workers.human_crafter");

	private final String id;
	private final String entityId;
	private final String translationKey;

	WorkerRecruit(String id, String entityId, String translationKey) {
		this.id = id;
		this.entityId = entityId;
		this.translationKey = translationKey;
	}

	public String id() {
		return this.id;
	}

	public String entityId() {
		return this.entityId;
	}

	public int value() {
		return 1;
	}

	/** Hire price of one worker, in copper coins. One diamond coin. */
	public int coinCost() {
		return Coins.DIAMOND;
	}

	public String translationKey() {
		return this.translationKey;
	}

	public static @Nullable WorkerRecruit byId(String id) {
		for (WorkerRecruit type : values()) {
			if (type.id.equals(id)) {
				return type;
			}
		}
		return null;
	}
}
