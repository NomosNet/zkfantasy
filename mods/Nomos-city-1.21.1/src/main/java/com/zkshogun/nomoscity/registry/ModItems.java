package com.zkshogun.nomoscity.registry;

import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.item.CoinItem;
import com.zkshogun.nomoscity.item.ProvinceMarkerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

public final class ModItems {
	public static final Item PROVINCE_MARKER = Registry.register(
		BuiltInRegistries.ITEM,
		NomosCity.id("province_marker"),
		new ProvinceMarkerItem(ModBlocks.PROVINCE_MARKER, new Item.Properties())
	);
	public static final Item COPPER_COIN = registerCoin("copper_coin");
	public static final Item IRON_COIN = registerCoin("iron_coin");
	public static final Item GOLD_COIN = registerCoin("gold_coin");
	public static final Item DIAMOND_COIN = registerCoin("diamond_coin");

	private ModItems() {
	}

	private static Item registerCoin(String name) {
		return Registry.register(BuiltInRegistries.ITEM, NomosCity.id(name), new CoinItem(new Item.Properties()));
	}

	public static void register() {
		NomosCity.LOGGER.debug("Registered province marker and coins");
	}
}
