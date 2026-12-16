package com.zkshogun.nomoscity.province;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public enum ResourceOffer {
	COPPER_INGOT("copper_ingot", "minecraft:copper_ingot", "item.minecraft.copper_ingot", Coins.COPPER),
	IRON_INGOT("iron_ingot", "minecraft:iron_ingot", "item.minecraft.iron_ingot", Coins.IRON),
	GOLD_INGOT("gold_ingot", "minecraft:gold_ingot", "item.minecraft.gold_ingot", Coins.GOLD),
	DIAMOND("diamond", "minecraft:diamond", "item.minecraft.diamond", Coins.DIAMOND),
	IRON_SAMURAI_HELMET("iron_samurai_helmet", "zk-nomosiki-items:iron_samurai_helmet", "item.zk-nomosiki-items.iron_samurai_helmet", Coins.IRON * 6),
	IRON_SAMURAI_CHESTPLATE("iron_samurai_chestplate", "zk-nomosiki-items:iron_samurai_chestplate", "item.zk-nomosiki-items.iron_samurai_chestplate", Coins.IRON * 7),
	IRON_SAMURAI_LEGGINGS("iron_samurai_leggings", "zk-nomosiki-items:iron_samurai_leggings", "item.zk-nomosiki-items.iron_samurai_leggings", Coins.IRON * 6),
	IRON_SAMURAI_BOOTS("iron_samurai_boots", "zk-nomosiki-items:iron_samurai_boots", "item.zk-nomosiki-items.iron_samurai_boots", Coins.IRON * 5);

	private final String id;
	private final String itemId;
	private final String translationKey;
	private final int coinCost;

	ResourceOffer(String id, String itemId, String translationKey, int coinCost) {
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

	public @Nullable Item item() {
		ResourceLocation id = ResourceLocation.parse(this.itemId);
		if (!BuiltInRegistries.ITEM.containsKey(id)) {
			return null;
		}
		Item item = BuiltInRegistries.ITEM.get(id);
		return item == Items.AIR ? null : item;
	}

	public static List<ResourceOffer> available() {
		List<ResourceOffer> offers = new ArrayList<>();
		for (ResourceOffer offer : values()) {
			if (offer.item() != null) {
				offers.add(offer);
			}
		}
		return offers;
	}

	public static @Nullable ResourceOffer byId(String id) {
		for (ResourceOffer offer : values()) {
			if (offer.id.equals(id)) {
				return offer;
			}
		}
		return null;
	}
}
