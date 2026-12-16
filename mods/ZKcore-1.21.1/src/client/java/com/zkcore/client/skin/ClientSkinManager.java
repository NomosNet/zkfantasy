package com.zkcore.client.skin;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mojang.blaze3d.platform.NativeImage;
import com.zkcore.Zkcore;
import com.zkcore.network.SkinSyncPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

public final class ClientSkinManager {
	private static final Map<UUID, PlayerSkin> SKINS = new ConcurrentHashMap<>();
	private static final Map<UUID, ResourceLocation> TEXTURES = new ConcurrentHashMap<>();

	private ClientSkinManager() {
	}

	public static PlayerSkin get(UUID playerId) {
		return SKINS.get(playerId);
	}

	public static void apply(SkinSyncPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		release(minecraft, payload.playerId());

		if (payload.png() == null || payload.png().length == 0) {
			return;
		}

		NativeImage image;
		try {
			image = NativeImage.read(new ByteArrayInputStream(payload.png()));
		} catch (IOException e) {
			Zkcore.LOGGER.warn("Failed to decode skin for {}: {}", payload.playerId(), e.toString());
			return;
		}

		ResourceLocation id = Zkcore.id("dyn/" + payload.playerId().toString().replace("-", ""));
		minecraft.getTextureManager().register(id, new DynamicTexture(image));
		TEXTURES.put(payload.playerId(), id);

		PlayerSkin.Model model = payload.slim() ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE;
		SKINS.put(payload.playerId(), new PlayerSkin(id, null, null, null, model, true));
	}

	public static void clear() {
		Minecraft minecraft = Minecraft.getInstance();
		for (UUID playerId : TEXTURES.keySet().toArray(UUID[]::new)) {
			release(minecraft, playerId);
		}
	}

	private static void release(Minecraft minecraft, UUID playerId) {
		SKINS.remove(playerId);
		ResourceLocation old = TEXTURES.remove(playerId);
		if (old != null) {
			minecraft.getTextureManager().release(old);
		}
	}
}
