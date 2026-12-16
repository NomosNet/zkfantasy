package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public enum AmmoType {
	CANNONBALL(0, 2.0F, false, false),
	FIRE_BOMB(1, 2.4F, true, false),
	FROST_BOMB(2, 2.0F, false, true);

	private final int id;
	private final float power;
	private final boolean fire;
	private final boolean frost;
	private Item item;

	AmmoType(int id, float power, boolean fire, boolean frost) {
		this.id = id;
		this.power = power;
		this.fire = fire;
		this.frost = frost;
	}

	public int id() {
		return id;
	}

	public float power() {
		return power;
	}

	public boolean fire() {
		return fire;
	}

	public boolean frost() {
		return frost;
	}

	public Item item() {
		return item;
	}

	public ItemStack stack() {
		return new ItemStack(item);
	}

	public static void bootstrap() {
		CANNONBALL.item = ModItems.CANNON_BALL;
		FIRE_BOMB.item = ModItems.FIRE_BOMB;
		FROST_BOMB.item = ModItems.FROST_BOMB;
	}

	public static AmmoType byId(int id) {
		for (AmmoType type : values()) {
			if (type.id == id) {
				return type;
			}
		}
		return CANNONBALL;
	}

	public static AmmoType fromStack(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		for (AmmoType type : values()) {
			if (stack.is(type.item)) {
				return type;
			}
		}
		return null;
	}
}
