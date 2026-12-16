package com.zkshogun.nomoscity.recipe;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class VanillaArmorBan {
	private static final Set<Item> BANNED = Set.of(
		Items.CHAINMAIL_HELMET,
		Items.CHAINMAIL_CHESTPLATE,
		Items.CHAINMAIL_LEGGINGS,
		Items.CHAINMAIL_BOOTS,
		Items.IRON_HELMET,
		Items.IRON_CHESTPLATE,
		Items.IRON_LEGGINGS,
		Items.IRON_BOOTS,
		Items.GOLDEN_HELMET,
		Items.GOLDEN_CHESTPLATE,
		Items.GOLDEN_LEGGINGS,
		Items.GOLDEN_BOOTS,
		Items.DIAMOND_HELMET,
		Items.DIAMOND_CHESTPLATE,
		Items.DIAMOND_LEGGINGS,
		Items.DIAMOND_BOOTS,
		Items.NETHERITE_HELMET,
		Items.NETHERITE_CHESTPLATE,
		Items.NETHERITE_LEGGINGS,
		Items.NETHERITE_BOOTS,
		Items.TURTLE_HELMET,
		Items.WOLF_ARMOR
	);

	private VanillaArmorBan() {
	}

	public static void register() {
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success) {
				strip(server);
			}
		});
	}

	private static void strip(MinecraftServer server) {
		RecipeManager manager = server.getRecipeManager();
		List<RecipeHolder<?>> kept = new ArrayList<>();
		int removed = 0;
		for (RecipeHolder<?> holder : manager.getRecipes()) {
			ItemStack result = holder.value().getResultItem(server.registryAccess());
			if (BANNED.contains(result.getItem())) {
				removed++;
				continue;
			}
			kept.add(holder);
		}
		if (removed > 0) {
			manager.replaceRecipes(kept);
		}
	}
}
