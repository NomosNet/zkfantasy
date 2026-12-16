package com.zkcore.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class ZkcoreNetworking {
	private ZkcoreNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(JoinTicketPayload.TYPE, JoinTicketPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SkinSyncPayload.TYPE, SkinSyncPayload.CODEC);
	}
}
