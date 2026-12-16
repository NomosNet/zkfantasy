package com.example.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.example.Skinzk;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

public final class SkinzkConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "skinzk.json";

	public boolean enabled = true;
	public String apiBaseUrl = "https://worldofcraft8.ru";
	public int timeoutMs = 5000;
	public int refreshSeconds = 0;

	public static SkinzkConfig load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		if (Files.notExists(path)) {
			SkinzkConfig defaults = new SkinzkConfig();
			defaults.save(path);
			Skinzk.LOGGER.info("Wrote default skinzk config to {}", path);
			return defaults;
		}

		try (Reader reader = Files.newBufferedReader(path)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			SkinzkConfig loaded = GSON.fromJson(json, SkinzkConfig.class);
			if (loaded == null) {
				Skinzk.LOGGER.error("skinzk config {} was empty; using defaults", path);
				return new SkinzkConfig();
			}
			loaded.applyDefaultsForMissingKeys(json);
			loaded.normalize();
			return loaded;
		} catch (Exception e) {
			Skinzk.LOGGER.error("Failed to read skinzk config {}; using defaults", path, e);
			return new SkinzkConfig();
		}
	}

	private void applyDefaultsForMissingKeys(JsonObject json) {
		SkinzkConfig defaults = new SkinzkConfig();
		if (!json.has("enabled")) {
			enabled = defaults.enabled;
		}
		if (!json.has("timeoutMs")) {
			timeoutMs = defaults.timeoutMs;
		}
		if (!json.has("refreshSeconds")) {
			refreshSeconds = defaults.refreshSeconds;
		}
		if (!json.has("apiBaseUrl")) {
			apiBaseUrl = defaults.apiBaseUrl;
		}
	}

	void normalize() {
		if (apiBaseUrl == null) {
			apiBaseUrl = "";
		}
		timeoutMs = Math.clamp(timeoutMs, 500, 15_000);
		refreshSeconds = Math.clamp(refreshSeconds, 0, 3600);
	}

	private void save(Path path) {
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			Skinzk.LOGGER.error("Failed to write skinzk config {}", path, e);
		}
	}
}
