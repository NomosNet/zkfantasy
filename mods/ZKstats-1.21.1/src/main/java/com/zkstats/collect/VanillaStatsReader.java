package com.zkstats.collect;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zkstats.Zkstats;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

public final class VanillaStatsReader {
	private VanillaStatsReader() {
	}

	public static List<PlayerStat> read(Path statsDir) throws IOException {
		List<PlayerStat> players = new ArrayList<>();
		if (statsDir == null || !Files.isDirectory(statsDir)) {
			return players;
		}
		try (Stream<Path> files = Files.list(statsDir)) {
			for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".json")).toList()) {
				PlayerStat stat = readOne(file);
				if (stat != null) {
					players.add(stat);
				}
			}
		}
		return players;
	}

	private static PlayerStat readOne(Path file) {
		String name = file.getFileName().toString();
		String rawId = name.substring(0, name.length() - ".json".length());
		UUID uuid;
		try {
			uuid = UUID.fromString(rawId);
		} catch (IllegalArgumentException e) {
			Zkstats.LOGGER.warn("Skipping stats file with a bad uuid name");
			return null;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			JsonElement root = JsonParser.parseReader(reader);
			if (!root.isJsonObject()) {
				Zkstats.LOGGER.warn("Skipping stats file that is not an object");
				return null;
			}
			JsonObject custom = customStats(root.getAsJsonObject());
			return new PlayerStat(
				uuid,
				readCount(custom, "minecraft:play_time"),
				readCount(custom, "minecraft:player_kills"),
				readCount(custom, "minecraft:deaths"),
				readCount(custom, "minecraft:mob_kills")
			);
		} catch (Exception e) {
			Zkstats.LOGGER.warn("Skipping unreadable stats file");
			return null;
		}
	}

	private static JsonObject customStats(JsonObject root) {
		if (!root.has("stats") || !root.get("stats").isJsonObject()) {
			return null;
		}
		JsonObject stats = root.getAsJsonObject("stats");
		if (!stats.has("minecraft:custom") || !stats.get("minecraft:custom").isJsonObject()) {
			return null;
		}
		return stats.getAsJsonObject("minecraft:custom");
	}

	private static long readCount(JsonObject custom, String key) {
		if (custom == null || !custom.has(key) || custom.get(key).isJsonNull()) {
			return 0L;
		}
		try {
			long value = custom.get(key).getAsLong();
			return Math.max(0L, value);
		} catch (RuntimeException e) {
			return 0L;
		}
	}
}
