package com.zkshogun.nomoscity.client;

import com.zkshogun.nomoscity.network.ClaimChunkPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.List;

/** Called from the Nomosiki squad screen by reflection. */
public final class ChunkClaimHooks {
	private static volatile List<String> choices = List.of();

	private ChunkClaimHooks() {
	}

	public static void claim(String provinceName) {
		choices = List.of();
		ClientPlayNetworking.send(new ClaimChunkPayload(provinceName == null ? "" : provinceName));
	}

	public static List<String> choices() {
		return choices;
	}

	public static void setChoices(List<String> names) {
		choices = names == null ? List.of() : List.copyOf(names);
	}

	public static void clear() {
		choices = List.of();
	}
}
