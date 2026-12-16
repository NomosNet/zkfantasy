package com.zkshogun.zkship;

import com.zkshogun.zkship.network.ModNetworking;
import com.zkshogun.zkship.registry.ModBlockEntities;
import com.zkshogun.zkship.registry.ModBlocks;
import com.zkshogun.zkship.registry.ModEntities;
import com.zkshogun.zkship.registry.ModItems;
import com.zkshogun.zkship.registry.ModMenus;
import com.zkshogun.zkship.registry.ModTabs;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZkShip implements ModInitializer {
	public static final String MOD_ID = "zk-ship";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModBlocks.register();
		ModItems.register();
		ModBlockEntities.register();
		ModEntities.register();
		ModMenus.register();
		ModTabs.register();
		ModNetworking.register();
		LOGGER.info("zk-ship ready");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
