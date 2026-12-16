package com.zkshogun.nomoscity.network;

import com.zkshogun.nomoscity.province.ProvinceClaims;
import com.zkshogun.nomoscity.province.ProvinceService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class CityNetworking {
	private CityNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(ProvinceActionPayload.TYPE, ProvinceActionPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ClaimChunkPayload.TYPE, ClaimChunkPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ClaimChunkChoicesPayload.TYPE, ClaimChunkChoicesPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ProvinceScreenPayload.TYPE, ProvinceScreenPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ProvinceListPayload.TYPE, ProvinceListPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ProvinceLabelsPayload.TYPE, ProvinceLabelsPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ClaimChunkPayload.TYPE, (payload, context) ->
			ProvinceClaims.claim(context.player(), payload.provinceName()));
		ServerPlayNetworking.registerGlobalReceiver(ProvinceActionPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			switch (payload.action()) {
				case "list" -> ProvinceService.openList(player);
				case "refresh" -> ProvinceService.open(player, payload.pos());
				case "register" -> ProvinceService.register(player, payload.pos(), payload.arg());
				case "capture" -> ProvinceService.startCapture(player, payload.pos());
				case "religion" -> ProvinceService.cycleReligion(player, payload.pos());
				case "request_level" -> ProvinceService.requestLevel(player, payload.pos());
				case "request_religion" -> ProvinceService.requestReligion(player, payload.pos(), payload.arg());
				case "level" -> ProvinceService.adjustLevel(player, payload.pos(), payload.amount());
				case "radius" -> ProvinceService.adjustRadius(player, payload.pos(), payload.amount());
				case "hire" -> ProvinceService.hire(player, payload.pos(), payload.arg(), payload.amount());
				case "hire_worker" -> ProvinceService.hireWorker(player, payload.pos(), payload.arg(), payload.amount());
				case "buy_supply" -> ProvinceService.buySupply(player, payload.pos(), payload.arg(), payload.amount());
				case "buy_resource" -> ProvinceService.buyResource(player, payload.pos(), payload.arg(), payload.amount());
				case "buy_faction_dye" -> ProvinceService.buyFactionDye(player, payload.pos(), payload.amount());
				case "buy_faction_banner" -> ProvinceService.buyFactionBanner(player, payload.pos(), payload.amount());
				case "rush_emerald" -> ProvinceService.rush(player, payload.pos(), payload.arg(), false);
				case "rush_food" -> ProvinceService.rush(player, payload.pos(), payload.arg(), true);
				case "granary_click" -> ProvinceService.granaryClick(player, payload.pos(), payload.arg(), payload.amount());
				default -> {
				}
			}
		});
	}
}
