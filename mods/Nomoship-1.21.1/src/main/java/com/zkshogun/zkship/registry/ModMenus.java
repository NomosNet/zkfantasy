package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.ArtilleryMenu;
import com.zkshogun.zkship.cannon.GunRef;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
	public static final MenuType<ArtilleryMenu> ARTILLERY = Registry.register(
			BuiltInRegistries.MENU,
			ZkShip.id("artillery"),
			new ExtendedScreenHandlerType<>(ArtilleryMenu::client, GunRef.STREAM_CODEC));

	private ModMenus() {
	}

	public static void register() {
		ZkShip.LOGGER.debug("Registered menus");
	}
}
