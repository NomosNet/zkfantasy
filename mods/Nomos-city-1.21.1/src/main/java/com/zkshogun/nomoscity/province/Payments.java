package com.zkshogun.nomoscity.province;

import com.zkshogun.nomoscity.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class Payments {
	private Payments() {
	}

	public static int countEmeralds(Inventory inventory) {
		int total = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.is(Items.EMERALD)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	public static int countCopper(Inventory inventory) {
		return Coins.countCopper(inventory);
	}

	/**
	 * Spends {@code copperCost} using the smallest coins first.
	 * A larger coin is broken only after smaller ones run out, and the overpay is returned as change.
	 */
	public static boolean takeCoins(net.minecraft.server.level.ServerPlayer player, int copperCost) {
		if (copperCost <= 0) {
			return true;
		}
		Inventory inventory = player.getInventory();
		if (countCopper(inventory) < copperCost) {
			return false;
		}
		int left = copperCost;
		Item[] items = {ModItems.COPPER_COIN, ModItems.IRON_COIN, ModItems.GOLD_COIN, ModItems.DIAMOND_COIN};
		int[] values = {Coins.COPPER, Coins.IRON, Coins.GOLD, Coins.DIAMOND};
		for (int tier = 0; tier < items.length && left > 0; tier++) {
			int value = values[tier];
			for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
				ItemStack stack = inventory.getItem(slot);
				if (!stack.is(items[tier])) {
					continue;
				}
				while (!stack.isEmpty() && left > 0) {
					stack.shrink(1);
					left -= value;
				}
			}
		}
		if (left < 0) {
			giveChange(player, -left);
		}
		return true;
	}

	private static void giveChange(net.minecraft.server.level.ServerPlayer player, int copper) {
		int left = copper;
		Item[] items = {ModItems.DIAMOND_COIN, ModItems.GOLD_COIN, ModItems.IRON_COIN, ModItems.COPPER_COIN};
		int[] values = {Coins.DIAMOND, Coins.GOLD, Coins.IRON, Coins.COPPER};
		for (int tier = 0; tier < items.length && left > 0; tier++) {
			int count = left / values[tier];
			left %= values[tier];
			while (count > 0) {
				int stackCount = Math.min(99, count);
				ItemStack stack = new ItemStack(items[tier], stackCount);
				if (!player.getInventory().add(stack)) {
					player.drop(stack, false);
				}
				count -= stackCount;
			}
		}
	}

	public static boolean removeEmeralds(Inventory inventory, int cost) {
		if (cost <= 0) {
			return true;
		}
		if (countEmeralds(inventory) < cost) {
			return false;
		}
		int remaining = cost;
		for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
			ItemStack stack = inventory.getItem(i);
			if (!stack.is(Items.EMERALD)) {
				continue;
			}
			int take = Math.min(stack.getCount(), remaining);
			stack.shrink(take);
			remaining -= take;
		}
		return remaining <= 0;
	}

	public static float quality(ItemStack stack) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		if (food == null) {
			return 0.0F;
		}
		return food.nutrition() * Math.max(0.0F, food.saturation());
	}

	public static boolean acceptable(ItemStack stack, float minimum) {
		float quality = quality(stack);
		return quality > 0.0F && quality + 0.001F >= minimum;
	}

	public static float availableFood(Inventory inventory, float minimum) {
		float total = 0.0F;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (acceptable(stack, minimum)) {
				total += quality(stack) * stack.getCount();
			}
		}
		return total;
	}

	public static float availableFood(List<ItemStack> stacks, float minimum) {
		float total = 0.0F;
		for (ItemStack stack : stacks) {
			if (acceptable(stack, minimum)) {
				total += quality(stack) * stack.getCount();
			}
		}
		return total;
	}

	public static float consumeFood(List<ItemStack> stacks, float needed, float minimum) {
		float taken = 0.0F;
		if (needed <= 0.001F) {
			return 0.0F;
		}
		for (ItemStack stack : stacks) {
			if (taken + 0.001F >= needed) {
				break;
			}
			if (!acceptable(stack, minimum)) {
				continue;
			}
			float each = quality(stack);
			int have = stack.getCount();
			int take = 0;
			while (take < have && taken + 0.001F < needed) {
				take++;
				taken += each;
			}
			stack.shrink(take);
		}
		return taken;
	}

	public static boolean takeFood(Inventory inventory, float needed, float minimum) {
		if (needed <= 0.001F) {
			return true;
		}
		if (availableFood(inventory, minimum) + 0.001F < needed) {
			return false;
		}
		float left = needed;
		for (int i = 0; i < inventory.getContainerSize() && left > 0.001F; i++) {
			ItemStack stack = inventory.getItem(i);
			if (!acceptable(stack, minimum)) {
				continue;
			}
			float each = quality(stack);
			int have = stack.getCount();
			int take = 0;
			while (take < have && left > 0.001F) {
				take++;
				left -= each;
			}
			stack.shrink(take);
		}
		return true;
	}

	public static float takeOneFood(Inventory inventory, float minimum) {
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack.isEmpty() || !acceptable(stack, minimum)) {
				continue;
			}
			float each = quality(stack);
			stack.shrink(1);
			return each;
		}
		return 0.0F;
	}

	public static float takeOneFood(List<ItemStack> stacks, float minimum) {
		for (ItemStack stack : stacks) {
			if (stack.isEmpty() || !acceptable(stack, minimum)) {
				continue;
			}
			float each = quality(stack);
			stack.shrink(1);
			return each;
		}
		return 0.0F;
	}
}
