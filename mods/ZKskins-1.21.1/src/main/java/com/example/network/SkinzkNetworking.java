package com.example.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class SkinzkNetworking {
	private SkinzkNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.playS2C().register(SkinSyncPayload.TYPE, SkinSyncPayload.CODEC);
	}
}
