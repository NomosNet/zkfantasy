package com.zkshogun.nomoscity.registry;

import com.zkshogun.nomoscity.NomosCity;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
	public static final CreativeModeTab MAIN = Registry.register(
		BuiltInRegistries.CREATIVE_MODE_TAB,
		NomosCity.id("main"),
		FabricItemGroup.builder()
			.title(Component.translatable("itemGroup.nomos-city.main"))
			.icon(() -> new ItemStack(ModItems.PROVINCE_MARKER))
			.displayItems((parameters, output) -> {
				output.accept(ModItems.PROVINCE_MARKER);
				output.accept(ModItems.COPPER_COIN);
				output.accept(ModItems.IRON_COIN);
				output.accept(ModItems.GOLD_COIN);
				output.accept(ModItems.DIAMOND_COIN);
			})
			.build()
	);

	private ModCreativeTabs() {
	}

	public static void register() {
		NomosCity.LOGGER.debug("Registered creative tab {}", MAIN);
	}
}
