package com.zkshogun.nomoscity.client;

import com.zkshogun.nomoscity.client.gui.GuiStyle;
import com.zkshogun.nomoscity.client.gui.ZkGuiTheme;
import com.zkshogun.nomoscity.client.screen.ProvinceListScreen;
import com.zkshogun.nomoscity.client.screen.ProvinceScreen;
import com.zkshogun.nomoscity.network.ClaimChunkChoicesPayload;
import com.zkshogun.nomoscity.network.ProvinceLabelsPayload;
import com.zkshogun.nomoscity.network.ProvinceListPayload;
import com.zkshogun.nomoscity.network.ProvinceScreenPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public class NomosCityClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ZkGuiTheme.bind(GuiStyle::apply);
		ClientPlayNetworking.registerGlobalReceiver(ClaimChunkChoicesPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ChunkClaimHooks.setChoices(payload.names())));
		ClientPlayNetworking.registerGlobalReceiver(ProvinceScreenPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ProvinceScreen.open(payload)));
		ClientPlayNetworking.registerGlobalReceiver(ProvinceListPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ProvinceListScreen.open(payload)));
		ClientPlayNetworking.registerGlobalReceiver(ProvinceLabelsPayload.TYPE, (payload, context) ->
			context.client().execute(() -> ProvinceNameplates.accept(payload)));
		WorldRenderEvents.AFTER_TRANSLUCENT.register(ProvinceNameplates::render);
		HudRenderCallback.EVENT.register((graphics, tickCounter) -> ProvinceWaypoint.renderHud(graphics));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			ProvinceNameplates.clear();
			ProvinceWaypoint.clear();
			ChunkClaimHooks.clear();
		}));
	}
}
