package com.zkshogun.nomoscity.province;

import com.zkshogun.nomoscity.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class Coins {
	public static final int COPPER = 1;
	public static final int IRON = 10;
	public static final int GOLD = 100;
	public static final int DIAMOND = 1000;
	public static final int EXCHANGE = 10;

	public record Part(Item item, int count) {
	}

	private Coins() {
	}

	public static int value(ItemStack stack) {
		if (stack.is(ModItems.COPPER_COIN)) {
			return COPPER;
		}
		if (stack.is(ModItems.IRON_COIN)) {
			return IRON;
		}
		if (stack.is(ModItems.GOLD_COIN)) {
			return GOLD;
		}
		if (stack.is(ModItems.DIAMOND_COIN)) {
			return DIAMOND;
		}
		return 0;
	}

	public static boolean canCompress(ItemStack stack) {
		return stack.is(ModItems.COPPER_COIN) || stack.is(ModItems.IRON_COIN) || stack.is(ModItems.GOLD_COIN);
	}

	public static int countCopper(Inventory inventory) {
		int total = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			int each = value(stack);
			if (each > 0) {
				total += each * stack.getCount();
			}
		}
		return total;
	}

	public static List<Part> parts(int copper) {
		List<Part> parts = new ArrayList<>();
		int left = Math.max(0, copper);
		add(parts, ModItems.DIAMOND_COIN, left / DIAMOND);
		left %= DIAMOND;
		add(parts, ModItems.GOLD_COIN, left / GOLD);
		left %= GOLD;
		add(parts, ModItems.IRON_COIN, left / IRON);
		left %= IRON;
		add(parts, ModItems.COPPER_COIN, left);
		return parts;
	}

	private static void add(List<Part> parts, Item item, int count) {
		if (count > 0) {
			parts.add(new Part(item, count));
		}
	}
}
