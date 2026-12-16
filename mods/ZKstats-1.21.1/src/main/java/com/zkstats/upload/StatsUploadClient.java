package com.zkstats.upload;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zkstats.Zkstats;
import com.zkstats.collect.PlayerStat;
import com.zkstats.config.ZkstatsConfig;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public final class StatsUploadClient {
	public static final int BATCH_SIZE = 200;
	private static final Duration TIMEOUT = Duration.ofSeconds(30);
	private static final HttpClient CLIENT = HttpClient.newBuilder()
		.connectTimeout(TIMEOUT)
		.build();

	private StatsUploadClient() {
	}

	public static boolean postPlayers(List<PlayerStat> players) {
		JsonArray array = new JsonArray();
		for (PlayerStat player : players) {
			JsonObject row = new JsonObject();
			row.addProperty("uuid", player.uuid().toString());
			row.addProperty("playTimeTicks", player.playTimeTicks());
			row.addProperty("playerKills", player.playerKills());
			row.addProperty("deaths", player.deaths());
			row.addProperty("mobKills", player.mobKills());
			array.add(row);
		}
		JsonObject body = new JsonObject();
		body.addProperty("serverId", ZkstatsConfig.SERVER_ID);
		body.add("players", array);
		return post(body);
	}

	public static boolean postFactions(String membershipJson) {
		JsonElement parsed;
		try {
			parsed = JsonParser.parseString(membershipJson);
		} catch (RuntimeException e) {
			Zkstats.LOGGER.warn("Nomosiki membership snapshot was not valid JSON");
			return false;
		}
		if (!parsed.isJsonObject()) {
			Zkstats.LOGGER.warn("Nomosiki membership snapshot was not an object");
			return false;
		}
		JsonObject membership = parsed.getAsJsonObject();
		JsonObject body = new JsonObject();
		body.addProperty("serverId", ZkstatsConfig.SERVER_ID);
		body.addProperty("replaceFactions", true);
		body.add("factions", arrayOrEmpty(membership, "factions"));
		body.add("unaffiliated", arrayOrEmpty(membership, "unaffiliated"));
		return post(body);
	}

	private static JsonArray arrayOrEmpty(JsonObject object, String name) {
		if (object.has(name) && object.get(name).isJsonArray()) {
			return object.getAsJsonArray(name);
		}
		return new JsonArray();
	}

	private static boolean post(JsonObject body) {
		ZkstatsConfig config = ZkstatsConfig.get();
		HttpRequest request;
		try {
			request = HttpRequest.newBuilder(URI.create(config.statsUrl()))
				.timeout(TIMEOUT)
				.header("X-Game-Server-Key", config.apiKey)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
				.build();
		} catch (IllegalArgumentException e) {
			Zkstats.LOGGER.warn("Stats upload failed: invalid apiUrl");
			return false;
		}
		try {
			HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
			int status = response.statusCode();
			if (status >= 200 && status < 300) {
				return true;
			}
			Zkstats.LOGGER.warn("Stats upload rejected: HTTP {}", status);
			return false;
		} catch (Exception e) {
			Zkstats.LOGGER.warn("Stats upload failed");
			return false;
		}
	}
}
