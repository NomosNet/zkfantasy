package com.zkstats.collect;

import com.zkstats.Zkstats;
import net.minecraft.server.MinecraftServer;

import java.lang.reflect.Method;

public final class NomosikiBridge {
	private NomosikiBridge() {
	}

	/**
	 * @return JSON {@code {"factions":[...],"unaffiliated":[...]}} or null when Nomosiki is absent
	 * or the snapshot failed. Null must not replace faction rows on the site.
	 */
	public static String snapshot(MinecraftServer server) {
		try {
			Class<?> api = Class.forName("com.nomosiki.api.NomosikiFactionApi");
			Method method = api.getMethod("membershipSnapshot", MinecraftServer.class);
			Object result = method.invoke(null, server);
			if (!(result instanceof String json) || json.isBlank()) {
				Zkstats.LOGGER.warn("Nomosiki membership snapshot was empty; factions will not be replaced");
				return null;
			}
			return json;
		} catch (ClassNotFoundException | NoSuchMethodException e) {
			return null;
		} catch (Throwable e) {
			Zkstats.LOGGER.warn("Nomosiki membership snapshot failed; factions will not be replaced");
			return null;
		}
	}
}
