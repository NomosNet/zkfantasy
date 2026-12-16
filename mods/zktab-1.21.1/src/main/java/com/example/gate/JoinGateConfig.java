package com.example.gate;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.example.Zktab;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

public final class JoinGateConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "zktab.json";

	public boolean joinGateEnabled = false;
	public String apiUrl = "https://example.com/api/v1/minecraft/join-check";
	public String apiToken = "";
	public int timeoutMs = 3000;
	public int cacheTtlSeconds = 30;
	public boolean failClosed = true;
	public String deniedMessage = "You are not allowed to join this server.";
	public String authUnavailableMessage = "Login service is unavailable. Please try again later.";
	public String missingProfileMessage = "Login profile was not ready. Please try again.";

	public static JoinGateConfig load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		if (Files.notExists(path)) {
			JoinGateConfig defaults = new JoinGateConfig();
			defaults.save(path);
			Zktab.LOGGER.info("Wrote default join-gate config to {}", path);
			return defaults;
		}

		try (Reader reader = Files.newBufferedReader(path)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			JoinGateConfig loaded = GSON.fromJson(json, JoinGateConfig.class);
			if (loaded == null) {
				Zktab.LOGGER.error("Join-gate config {} was empty; using defaults with the gate disabled", path);
				return new JoinGateConfig();
			}
			loaded.applyDefaultsForMissingKeys(json);
			loaded.normalize();
			return loaded;
		} catch (Exception e) {
			Zktab.LOGGER.error("Failed to read join-gate config {}; using defaults with the gate disabled", path, e);
			return new JoinGateConfig();
		}
	}

	private void applyDefaultsForMissingKeys(JsonObject json) {
		JoinGateConfig defaults = new JoinGateConfig();
		if (!json.has("joinGateEnabled")) {
			joinGateEnabled = defaults.joinGateEnabled;
		}
		if (!json.has("timeoutMs")) {
			timeoutMs = defaults.timeoutMs;
		}
		if (!json.has("cacheTtlSeconds")) {
			cacheTtlSeconds = defaults.cacheTtlSeconds;
		}
		if (!json.has("failClosed")) {
			failClosed = defaults.failClosed;
		}
	}

	void normalize() {
		if (apiUrl == null) {
			apiUrl = "";
		}
		if (apiToken == null) {
			apiToken = "";
		}
		if (deniedMessage == null || deniedMessage.isBlank()) {
			deniedMessage = "You are not allowed to join this server.";
		}
		if (authUnavailableMessage == null || authUnavailableMessage.isBlank()) {
			authUnavailableMessage = "Login service is unavailable. Please try again later.";
		}
		if (missingProfileMessage == null || missingProfileMessage.isBlank()) {
			missingProfileMessage = "Login profile was not ready. Please try again.";
		}
		timeoutMs = Math.clamp(timeoutMs, 500, 15_000);
		cacheTtlSeconds = Math.max(0, cacheTtlSeconds);
	}

	private void save(Path path) {
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			Zktab.LOGGER.error("Failed to write join-gate config {}", path, e);
		}
	}
}
