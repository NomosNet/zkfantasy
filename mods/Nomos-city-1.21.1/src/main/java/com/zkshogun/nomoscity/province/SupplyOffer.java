package com.zkshogun.nomoscity.province;

import org.jetbrains.annotations.Nullable;

public enum SupplyOffer {
	WORKER_SCROLL("worker_scroll", "zk-workers:worker_scroll", "item.zk-workers.worker_scroll", 5),
	COURIER_SCROLL("courier_scroll", "zk-workers:courier_scroll", "item.zk-workers.courier_scroll", 5),
	COURIER_SUPPLY_SCROLL("courier_supply_scroll", "zk-workers:courier_supply_scroll", "item.zk-workers.courier_supply_scroll", 5),
	COURIER_SORT_SCROLL("courier_sort_scroll", "zk-workers:courier_sort_scroll", "item.zk-workers.courier_sort_scroll", 5),
	QUARRY("quarry_block", "zk-workers:quarry_block", "block.zk-workers.quarry_block", 25),
	FARMER("farmer_block", "zk-workers:farmer_block", "block.zk-workers.farmer_block", 25),
	LUMBERJACK("lumberjack_block", "zk-workers:lumberjack_block", "block.zk-workers.lumberjack_block", 25),
	CHICKEN("chicken_breeder_block", "zk-workers:chicken_breeder_block", "block.zk-workers.chicken_breeder_block", 25),
	COW("cow_breeder_block", "zk-workers:cow_breeder_block", "block.zk-workers.cow_breeder_block", 25),
	SHEEP("sheep_breeder_block", "zk-workers:sheep_breeder_block", "block.zk-workers.sheep_breeder_block", 25),
	PIG("pig_breeder_block", "zk-workers:pig_breeder_block", "block.zk-workers.pig_breeder_block", 25),
	BUILDER("builder_block", "zk-workers:builder_block", "block.zk-workers.builder_block", 25),
	SMELTER("smelter_block", "zk-workers:smelter_block", "block.zk-workers.smelter_block", 25),
	FISHER("fisher_block", "zk-workers:fisher_block", "block.zk-workers.fisher_block", 25),
	CRAFTER("crafter_block", "zk-workers:crafter_block", "block.zk-workers.crafter_block", 25),
	BUILDER_HAMMER("builder_hammer", "zk-workers:builder_hammer", "item.zk-workers.builder_hammer", 10),
	SMELTER_SCROLL("smelter_scroll", "zk-workers:smelter_scroll", "item.zk-workers.smelter_scroll", 5);

	private final String id;
	private final String itemId;
	private final String translationKey;
	private final int coinCost;

	SupplyOffer(String id, String itemId, String translationKey, int coinCost) {
		this.id = id;
		this.itemId = itemId;
		this.translationKey = translationKey;
		this.coinCost = coinCost;
	}

	public String id() {
		return this.id;
	}

	public String itemId() {
		return this.itemId;
	}

	public String translationKey() {
		return this.translationKey;
	}

	public int coinCost() {
		return this.coinCost;
	}

	public static @Nullable SupplyOffer byId(String id) {
		for (SupplyOffer offer : values()) {
			if (offer.id.equals(id)) {
				return offer;
			}
		}
		return null;
	}
}
