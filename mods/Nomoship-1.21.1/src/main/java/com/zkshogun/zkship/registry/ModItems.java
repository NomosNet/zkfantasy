package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.AmmoType;
import com.zkshogun.zkship.cannon.BarrelItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModItems {
	public static final Item HELM = blockItem("helm", ModBlocks.HELM);
	public static final Item CANNON = blockItem("cannon", ModBlocks.CANNON);
	public static final Item MORTAR = blockItem("mortar", ModBlocks.MORTAR);
	public static final Item BARREL_STRAIGHT = barrelItem("cannon_barrel_straight", ModBlocks.BARREL_STRAIGHT);

	public static final Item CANNON_BALL = item("cannon_ball");
	public static final Item FIRE_BOMB = item("fire_bomb");
	public static final Item FROST_BOMB = item("frost_bomb");

	public static final List<Item> CUSHIONS = cushionItems();

	private ModItems() {
	}

	private static List<Item> cushionItems() {
		List<Item> items = new ArrayList<>();
		for (Block block : ModBlocks.CUSHIONS) {
			ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
			items.add(blockItem(id.getPath(), block));
		}
		return List.copyOf(items);
	}

	private static Item barrelItem(String name, Block block) {
		return Registry.register(BuiltInRegistries.ITEM, ZkShip.id(name), new BarrelItem(block, new Item.Properties()));
	}

	private static Item blockItem(String name, Block block) {
		return Registry.register(BuiltInRegistries.ITEM, ZkShip.id(name), new BlockItem(block, new Item.Properties()));
	}

	private static Item item(String name) {
		return Registry.register(BuiltInRegistries.ITEM, ZkShip.id(name), new Item(new Item.Properties()));
	}

	public static void register() {
		AmmoType.bootstrap();
		ZkShip.LOGGER.debug("Registered items");
	}
}
