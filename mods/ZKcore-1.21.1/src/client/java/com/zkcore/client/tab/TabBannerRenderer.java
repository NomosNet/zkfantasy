package com.zkcore.client.tab;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import com.mojang.blaze3d.platform.NativeImage;
import com.zkcore.Zkcore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class TabBannerRenderer {
	public static final ResourceLocation TEXTURE = Zkcore.id("textures/gui/tab_banner.png");

	private static final int MAX_BANNER_HEIGHT = 110;
	private static final float MAX_WIDTH_RATIO = 0.7F;
	private static final int TOP_MARGIN = 2;
	private static final int BOTTOM_MARGIN = 2;

	private static int textureWidth;
	private static int textureHeight;

	private TabBannerRenderer() {
	}

	public static void clearCache() {
		textureWidth = 0;
		textureHeight = 0;
	}

	public static int draw(GuiGraphics graphics, int screenWidth) {
		ensureSizeLoaded();
		if (textureWidth <= 0 || textureHeight <= 0) {
			return 0;
		}

		int maxWidth = Math.max(1, Math.round(screenWidth * MAX_WIDTH_RATIO));
		float scale = Math.min(
			(float) maxWidth / textureWidth,
			(float) MAX_BANNER_HEIGHT / textureHeight
		);
		int drawWidth = Math.max(1, Math.round(textureWidth * scale));
		int drawHeight = Math.max(1, Math.round(textureHeight * scale));
		int x = (screenWidth - drawWidth) / 2;
		int y = TOP_MARGIN;

		graphics.blit(
			TEXTURE,
			x,
			y,
			drawWidth,
			drawHeight,
			0.0F,
			0.0F,
			textureWidth,
			textureHeight,
			textureWidth,
			textureHeight
		);

		return TOP_MARGIN + drawHeight + BOTTOM_MARGIN;
	}

	private static void ensureSizeLoaded() {
		if (textureWidth > 0 && textureHeight > 0) {
			return;
		}

		ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
		Optional<Resource> resource = resourceManager.getResource(TEXTURE);
		if (resource.isEmpty()) {
			Zkcore.LOGGER.warn("Tab banner texture missing: {}", TEXTURE);
			return;
		}

		try (InputStream input = resource.get().open(); NativeImage image = NativeImage.read(input)) {
			textureWidth = image.getWidth();
			textureHeight = image.getHeight();
		} catch (IOException e) {
			Zkcore.LOGGER.warn("Failed to read tab banner size from {}", TEXTURE, e);
		}
	}
}
