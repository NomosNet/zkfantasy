package com.zkcore.client;

import com.zkcore.Zkcore;
import com.zkcore.client.skin.ClientSkinManager;
import com.zkcore.client.tab.TabBannerRenderer;
import com.zkcore.client.tab.TabTpsTracker;
import com.zkcore.network.SkinSyncPayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

public class ZkcoreClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
			client.execute(JoinTicketSender::sendIfPresent));
		ClientPlayNetworking.registerGlobalReceiver(SkinSyncPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ClientSkinManager.apply(payload)));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			client.execute(ClientSkinManager::clear));

		ClientTickEvents.END_CLIENT_TICK.register(client -> TabTpsTracker.tick());
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return Zkcore.id("tab_banner");
			}

			@Override
			public void onResourceManagerReload(ResourceManager resourceManager) {
				TabBannerRenderer.clearCache();
			}
		});
	}
}
