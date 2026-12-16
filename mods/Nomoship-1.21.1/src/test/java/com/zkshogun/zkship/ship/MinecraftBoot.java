package com.zkshogun.zkship.ship;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

public final class MinecraftBoot {
	private static boolean started;

	private MinecraftBoot() {
	}

	public static void ensure() {
		if (started) {
			return;
		}
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		started = true;
	}
}
