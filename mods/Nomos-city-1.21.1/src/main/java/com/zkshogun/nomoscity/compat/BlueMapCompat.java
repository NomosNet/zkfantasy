package com.zkshogun.nomoscity.compat;

import com.zkshogun.nomoscity.NomosCity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

public final class BlueMapCompat {
	private BlueMapCompat() {
	}

	public static void init() {
		if (!FabricLoader.getInstance().isModLoaded("bluemap")) {
			return;
		}
		try {
			BlueMapBridge.start();
			NomosCity.LOGGER.info("BlueMap province markers enabled");
		} catch (Throwable throwable) {
			NomosCity.LOGGER.warn("BlueMap is installed, but province markers could not be enabled", throwable);
		}
	}

	public static void refresh(MinecraftServer server) {
		if (server == null || !FabricLoader.getInstance().isModLoaded("bluemap")) {
			return;
		}
		try {
			BlueMapBridge.refresh(server);
		} catch (Throwable throwable) {
			NomosCity.LOGGER.warn("BlueMap province sync failed", throwable);
		}
	}
}
