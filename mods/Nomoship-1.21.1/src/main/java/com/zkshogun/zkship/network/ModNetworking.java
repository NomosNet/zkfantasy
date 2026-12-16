package com.zkshogun.zkship.network;

import com.zkshogun.zkship.ship.ShipEntity;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ModNetworking {
	private ModNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.playC2S().register(HelmInputPayload.TYPE, HelmInputPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ShipBlocksRequestPayload.TYPE, ShipBlocksRequestPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ShipMinePayload.TYPE, ShipMinePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ShipBlocksPayload.TYPE, ShipBlocksPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(HelmInputPayload.TYPE, (payload, context) -> context.server().execute(() -> {
			if (context.player().getVehicle() instanceof ShipEntity ship
					&& ship.getId() == payload.entityId()
					&& ship.getControllingPassenger() == context.player()) {
				ship.setInput(payload.forward(), payload.turn());
			}
		}));
		ServerPlayNetworking.registerGlobalReceiver(ShipBlocksRequestPayload.TYPE, (payload, context) -> context.server().execute(() -> {
			if (context.player().level().getEntity(payload.entityId()) instanceof ShipEntity ship
					&& context.player().distanceTo(ship) < 192.0) {
				ship.sendFullSnapshot(context.player());
			}
		}));
		ServerPlayNetworking.registerGlobalReceiver(ShipMinePayload.TYPE, (payload, context) -> context.server().execute(() -> {
			if (context.player().level().getEntity(payload.entityId()) instanceof ShipEntity ship) {
				ship.acceptMine(context.player(), payload.local());
			}
		}));
	}
}
