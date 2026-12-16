package com.example;

import com.example.network.SkinzkNetworking;
import com.example.skin.SkinSyncService;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Skinzk implements ModInitializer {
	public static final String MOD_ID = "skinzk";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SkinzkNetworking.register();
		SkinSyncService.register();
		LOGGER.info("skinzk initialized");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
