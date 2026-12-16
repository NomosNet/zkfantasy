package com.zkshogun.zkship.client;

import com.zkshogun.zkship.cannon.ArtilleryMenu;
import com.zkshogun.zkship.client.cannon.ArtilleryProjectileRenderer;
import com.zkshogun.zkship.client.cannon.BarrelItemRenderer;
import com.zkshogun.zkship.client.cannon.ArtilleryScreen;
import com.zkshogun.zkship.client.cannon.BarrelRenderer;
import com.zkshogun.zkship.client.cannon.MortarRenderer;
import com.zkshogun.zkship.client.ship.CushionSeatRenderer;
import com.zkshogun.zkship.client.ship.HelmHud;
import com.zkshogun.zkship.client.ship.ShipRenderer;
import com.zkshogun.zkship.client.ship.ShipMineTracker;
import com.zkshogun.zkship.network.HelmInputPayload;
import com.zkshogun.zkship.network.ShipBlocksPayload;
import com.zkshogun.zkship.network.ShipBlocksRequestPayload;
import com.zkshogun.zkship.registry.ModBlockEntities;
import com.zkshogun.zkship.registry.ModBlocks;
import com.zkshogun.zkship.registry.ModEntities;
import com.zkshogun.zkship.registry.ModMenus;
import com.zkshogun.zkship.ship.ShipEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.gui.screens.MenuScreens;

public class ZkShipClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ShipEntity.setSnapshotRequester(ship -> {
			Minecraft client = Minecraft.getInstance();
			if (client.getConnection() == null) {
				return false;
			}
			ClientPlayNetworking.send(new ShipBlocksRequestPayload(ship.getId()));
			return true;
		});
		BarrelItemRenderer.register();
		EntityRendererRegistry.register(ModEntities.SHIP, ShipRenderer::new);
		EntityRendererRegistry.register(ModEntities.CUSHION_SEAT, CushionSeatRenderer::new);
		EntityRendererRegistry.register(ModEntities.PROJECTILE, ArtilleryProjectileRenderer::new);
		BlockEntityRenderers.register(ModBlockEntities.BARREL, context -> new BarrelRenderer());
		BlockEntityRenderers.register(ModBlockEntities.MORTAR, context -> new MortarRenderer());
		MenuScreens.<ArtilleryMenu, ArtilleryScreen>register(ModMenus.ARTILLERY, ArtilleryScreen::new);
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CANNON, RenderType.cutout());
		for (var barrel : ModBlocks.barrels()) {
			BlockRenderLayerMap.INSTANCE.putBlock(barrel, RenderType.cutout());
		}
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.MORTAR, RenderType.cutout());
		HudRenderCallback.EVENT.register((graphics, tickCounter) -> HelmHud.render(graphics));

		ClientPlayNetworking.registerGlobalReceiver(ShipBlocksPayload.TYPE, (payload, context) -> context.client().execute(() -> {
			if (context.client().level != null && context.client().level.getEntity(payload.entityId()) instanceof ShipEntity ship) {
				ship.applyBlockPacket(payload);
			}
		}));

		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			ShipEntity ship = pilotedShip(client);
			if (ship != null) {
				HelmHud.tickPilot(client.player, ship);
				ship.setInput(helmForward(client), 0.0F);
			} else {
				HelmHud.tickAway();
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			ShipRenderer.closeAll();
			ShipMineTracker.reset();
		}));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level == null) {
				ShipRenderer.closeAll();
				ShipMineTracker.reset();
				return;
			}
			ShipRenderer.purge(client.level);
			if (client.player == null || client.getConnection() == null) {
				ShipMineTracker.reset();
				return;
			}
			ShipMineTracker.tick(client);
			ShipEntity ship = pilotedShip(client);
			if (ship != null) {
				ClientPlayNetworking.send(new HelmInputPayload(ship.getId(), helmForward(client), 0.0F));
			}
		});
	}

	private static ShipEntity pilotedShip(Minecraft client) {
		if (client.player != null && client.player.getVehicle() instanceof ShipEntity ship && ship.getControllingPassenger() == client.player) {
			return ship;
		}
		return null;
	}

	private static float helmForward(Minecraft client) {
		boolean ahead = client.options.keyUp.isDown();
		boolean astern = client.options.keyDown.isDown();
		if (ahead == astern) {
			return 0.0F;
		}
		return ahead ? 1.0F : -0.45F;
	}
}
