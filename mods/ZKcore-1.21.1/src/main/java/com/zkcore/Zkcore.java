package com.zkcore;

import com.zkcore.config.ZkcoreConfig;
import com.zkcore.join.JoinFreeze;
import com.zkcore.join.JoinGate;
import com.zkcore.join.OpChallenge;
import com.zkcore.network.ZkcoreNetworking;
import com.zkcore.skin.SkinSyncService;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Zkcore implements ModInitializer {
	public static final String MOD_ID = "zkcore";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ZkcoreConfig.load();
		ZkcoreNetworking.register();
		JoinFreeze.register();
		JoinGate.register();
		OpChallenge.register();
		SkinSyncService.register();
		LOGGER.info("zkcore initialized");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
