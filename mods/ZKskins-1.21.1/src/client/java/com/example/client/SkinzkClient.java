package com.example.client;

import com.example.network.SkinSyncPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class SkinzkClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(SkinSyncPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientSkinManager.apply(payload)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			client.execute(ClientSkinManager::clear));
	}
}
