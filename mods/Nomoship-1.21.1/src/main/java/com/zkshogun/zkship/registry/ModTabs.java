package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModTabs {
	public static final CreativeModeTab MAIN = Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			ZkShip.id("main"),
			CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
					.title(Component.translatable("itemGroup.zk-ship"))
					.icon(() -> new ItemStack(ModItems.HELM))
					.displayItems((params, output) -> {
						output.accept(ModItems.HELM);
						output.accept(ModItems.CANNON);
						output.accept(ModItems.MORTAR);
						output.accept(ModItems.CANNON_BALL);
						output.accept(ModItems.FIRE_BOMB);
						output.accept(ModItems.FROST_BOMB);
						for (var cushion : ModItems.CUSHIONS) {
							output.accept(cushion);
						}
					})
					.build());

	private ModTabs() {
	}

	public static void register() {
		ZkShip.LOGGER.debug("Registered creative tab");
	}
}
