package com.zkshogun.nomoscity.province;

import com.zkshogun.nomoscity.compat.BlueMapCompat;
import com.zkshogun.nomoscity.compat.NomosikiCompat;
import com.zkshogun.nomoscity.config.CityConfig;
import com.zkshogun.nomoscity.network.ClaimChunkChoicesPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class ProvinceClaims {
	private ProvinceClaims() {
	}

	public static void claim(ServerPlayer player, String rawName) {
		String wanted = rawName == null ? "" : rawName.trim();
		if (!NomosikiCompat.loaded()) {
			tell(player, "message.nomos-city.need_nomosiki");
			sendChoices(player, List.of());
			return;
		}
		String faction = NomosikiCompat.playerFaction(player.server, player.getUUID());
		if (faction == null || faction.isEmpty()) {
			tell(player, "message.nomos-city.need_faction");
			sendChoices(player, List.of());
			return;
		}
		int chunkX = player.getBlockX() >> 4;
		int chunkZ = player.getBlockZ() >> 4;
		String dimension = player.serverLevel().dimension().location().toString();
		long key = ClaimChunks.key(chunkX, chunkZ);
		ProvinceSavedData data = ProvinceSavedData.get(player.server);
		List<Province> here = new ArrayList<>();
		for (Province province : data.all()) {
			if (province.claimed() && province.dimension().equals(dimension)) {
				here.add(province);
			}
		}
		for (Province province : here) {
			if (!ClaimChunks.overlaps(province, chunkX, chunkZ)) {
				continue;
			}
			if (!NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
				tell(player, "message.nomos-city.chunk_foreign");
				sendChoices(player, List.of());
				return;
			}
		}
		for (Province province : here) {
			if (!NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
				continue;
			}
			if (province.hasChunk(key) || ClaimChunks.coveredBySquare(province, chunkX, chunkZ)) {
				tell(player, "message.nomos-city.chunk_owned", ProvinceService.displayName(province));
				sendChoices(player, List.of());
				return;
			}
		}
		List<Province> owned = new ArrayList<>();
		for (Province province : here) {
			if (NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
				owned.add(province);
			}
		}
		if (!wanted.isEmpty()) {
			Province named = data.findByName(wanted);
			if (named == null) {
				for (Province province : owned) {
					if (choiceName(province).equalsIgnoreCase(wanted)) {
						named = province;
						break;
					}
				}
			}
			if (named == null) {
				tell(player, "message.nomos-city.not_found");
				sendChoices(player, List.of());
				return;
			}
			buy(player, named, dimension, chunkX, chunkZ);
			return;
		}
		List<Province> candidates = new ArrayList<>();
		boolean blocked = false;
		boolean full = false;
		boolean tooFar = false;
		boolean touched = false;
		for (Province province : owned) {
			Fit fit = fit(player.server, province, dimension, chunkX, chunkZ);
			touched |= fit.touched;
			tooFar |= fit.tooFar;
			full |= fit.full;
			blocked |= fit.blocked;
			if (fit.ok) {
				candidates.add(province);
			}
		}
		if (candidates.size() == 1) {
			buy(player, candidates.get(0), dimension, chunkX, chunkZ);
			return;
		}
		if (candidates.size() > 1) {
			List<String> names = new ArrayList<>();
			for (Province province : candidates) {
				names.add(choiceName(province));
			}
			tell(player, "message.nomos-city.chunk_choose");
			sendChoices(player, names);
			return;
		}
		sendChoices(player, List.of());
		if (blocked) {
			tell(player, "message.nomos-city.chunk_foreign");
		} else if (full) {
			tell(player, "message.nomos-city.chunk_limit");
		} else if (tooFar && touched) {
			tell(player, "message.nomos-city.chunk_far");
		} else if (owned.isEmpty()) {
			tell(player, "message.nomos-city.chunk_apart");
		} else {
			tell(player, "message.nomos-city.chunk_apart");
		}
	}

	public static void release(ServerPlayer player) {
		if (!NomosikiCompat.loaded()) {
			tell(player, "message.nomos-city.need_nomosiki");
			return;
		}
		int chunkX = player.getBlockX() >> 4;
		int chunkZ = player.getBlockZ() >> 4;
		long key = ClaimChunks.key(chunkX, chunkZ);
		String dimension = player.serverLevel().dimension().location().toString();
		Province owned = null;
		boolean foreign = false;
		for (Province province : ProvinceSavedData.get(player.server).all()) {
			if (!province.claimed() || !province.dimension().equals(dimension) || !province.hasChunk(key)) {
				continue;
			}
			if (!NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
				foreign = true;
				continue;
			}
			owned = province;
			break;
		}
		if (owned == null) {
			tell(player, foreign ? "message.nomos-city.chunk_foreign" : "message.nomos-city.chunk_not_extra");
			return;
		}
		if (!NomosikiCompat.isOwner(player.server, player.getUUID(), owned.faction())) {
			tell(player, "message.nomos-city.not_leader");
			return;
		}
		if (!ClaimChunks.staysConnected(owned, key)) {
			tell(player, "message.nomos-city.chunk_bridge");
			return;
		}
		owned.removeChunk(key);
		ProvinceSavedData.get(player.server).setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.chunk_released", ProvinceService.displayName(owned));
	}

	private static void buy(ServerPlayer player, Province province, String dimension, int chunkX, int chunkZ) {
		if (!province.dimension().equals(dimension) || !province.claimed()) {
			tell(player, "message.nomos-city.chunk_apart");
			sendChoices(player, List.of());
			return;
		}
		if (!NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
			tell(player, "message.nomos-city.chunk_not_member");
			sendChoices(player, List.of());
			return;
		}
		Fit fit = fit(player.server, province, dimension, chunkX, chunkZ);
		if (!fit.ok) {
			sendChoices(player, List.of());
			if (fit.blocked) {
				tell(player, "message.nomos-city.chunk_foreign");
			} else if (fit.full) {
				tell(player, "message.nomos-city.chunk_limit");
			} else if (fit.tooFar) {
				tell(player, "message.nomos-city.chunk_far");
			} else {
				tell(player, "message.nomos-city.chunk_apart");
			}
			return;
		}
		int price = CityConfig.get().chunkPriceCopper;
		if (Payments.countCopper(player.getInventory()) < price || !Payments.takeCoins(player, price)) {
			tell(player, "message.nomos-city.not_enough_coins", price);
			sendChoices(player, List.of());
			return;
		}
		province.addChunk(ClaimChunks.key(chunkX, chunkZ));
		ProvinceSavedData.get(player.server).setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.chunk_claimed", ProvinceService.displayName(province));
		sendChoices(player, List.of());
	}

	private static Fit fit(MinecraftServer server, Province province, String dimension, int chunkX, int chunkZ) {
		boolean touches = ClaimChunks.touchesTerritory(province, chunkX, chunkZ);
		boolean tooFar = !ClaimChunks.withinRange(province, chunkX, chunkZ, CityConfig.get().extraChunkRange);
		boolean full = province.chunks().size() >= CityConfig.get().maxExtraChunks;
		boolean blocked = overlapsOther(server, province, dimension, chunkX, chunkZ);
		boolean ok = touches && !tooFar && !full && !blocked && province.claimed() && province.dimension().equals(dimension);
		return new Fit(ok, touches, tooFar, full, blocked);
	}

	private static boolean overlapsOther(MinecraftServer server, Province buyer, String dimension, int chunkX, int chunkZ) {
		for (Province other : ProvinceSavedData.get(server).all()) {
			if (other == buyer || !other.claimed() || !other.dimension().equals(dimension)) {
				continue;
			}
			if (ClaimChunks.overlaps(other, chunkX, chunkZ)) {
				return true;
			}
		}
		return false;
	}

	private static String choiceName(Province province) {
		if (!province.name().isEmpty()) {
			return province.name();
		}
		return province.pos().getX() + " " + province.pos().getZ();
	}

	private static void sendChoices(ServerPlayer player, List<String> names) {
		ServerPlayNetworking.send(player, new ClaimChunkChoicesPayload(names));
	}

	private static void tell(ServerPlayer player, String key, Object... args) {
		player.sendSystemMessage(Component.translatable(key, args));
	}

	private record Fit(boolean ok, boolean touched, boolean tooFar, boolean full, boolean blocked) {
	}
}
