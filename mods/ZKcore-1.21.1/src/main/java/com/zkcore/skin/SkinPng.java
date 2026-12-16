package com.zkcore.skin;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import javax.imageio.ImageIO;

public final class SkinPng {
	public static final int MAX_BYTES = 256 * 1024;

	private SkinPng() {
	}

	public static ParsedSkin parse(byte[] png) {
		if (!isPng(png) || png.length > MAX_BYTES) {
			return null;
		}

		BufferedImage image;
		try {
			image = ImageIO.read(new ByteArrayInputStream(png));
		} catch (IOException e) {
			return null;
		}
		if (image == null || !isAllowedSize(image.getWidth(), image.getHeight())) {
			return null;
		}
		return new ParsedSkin(isSlim(image));
	}

	static boolean isAllowedSize(int width, int height) {
		return (width == 64 && (height == 64 || height == 32))
			|| (width == 128 && height == 128);
	}

	static boolean isSlim(BufferedImage image) {
		int width = image.getWidth();
		int height = image.getHeight();
		if (height <= 32 || width < 64) {
			return false;
		}
		int scale = width / 64;
		int x = 54 * scale;
		int y = 20 * scale;
		if (x >= width || y >= height) {
			return false;
		}
		int argb = image.getRGB(x, y);
		return ((argb >> 24) & 0xFF) == 0;
	}

	private static boolean isPng(byte[] data) {
		return data != null
			&& data.length >= 8
			&& data[0] == (byte) 0x89
			&& data[1] == 0x50
			&& data[2] == 0x4E
			&& data[3] == 0x47;
	}

	public record ParsedSkin(boolean slim) {
	}
}
