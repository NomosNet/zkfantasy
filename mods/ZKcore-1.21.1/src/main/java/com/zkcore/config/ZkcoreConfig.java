package com.zkcore.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.ZoneId;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.zkcore.Zkcore;

import net.fabricmc.loader.api.FabricLoader;

public final class ZkcoreConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String FILE_NAME = "zkcore.json";
	private static final String DEFAULT_TIMEZONE = "Europe/Moscow";
	private static final String DEFAULT_API_URL = "https://example.com";

	private static ZkcoreConfig instance = new ZkcoreConfig();

	public String apiUrl = DEFAULT_API_URL;
	public String apiKey = "";
	public String timezone = DEFAULT_TIMEZONE;
	public int timeoutMs = 5000;
	public boolean skinsEnabled = true;
	public int skinRefreshSeconds = 0;
	public boolean tabEnabled = true;

	public static ZkcoreConfig get() {
		return instance;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public static void load() {
		Path file = path();
		if (Files.isRegularFile(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				ZkcoreConfig loaded = GSON.fromJson(reader, ZkcoreConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception e) {
				Zkcore.LOGGER.warn("Failed to read config/zkcore.json, using defaults");
				instance = new ZkcoreConfig();
			}
		} else {
			instance = new ZkcoreConfig();
			save();
		}
		normalize();
	}

	public static void save() {
		Path file = path();
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			Zkcore.LOGGER.warn("Failed to write config/zkcore.json");
		}
	}

	public String consumeUrl() {
		return siteRoot() + "/v1/internal/join-ticket/consume";
	}

	public String skinUrl(String encodedUsername) {
		return siteRoot() + "/v1/skins/" + encodedUsername;
	}

	public ZoneId zoneId() {
		try {
			return ZoneId.of(timezone);
		} catch (DateTimeException e) {
			return ZoneId.of(DEFAULT_TIMEZONE);
		}
	}

	private String siteRoot() {
		String base = apiUrl == null ? "" : apiUrl.trim();
		while (base.endsWith("/")) {
			base = base.substring(0, base.length() - 1);
		}
		return base;
	}

	private static void normalize() {
		if (instance.apiUrl == null || instance.apiUrl.isBlank()) {
			instance.apiUrl = DEFAULT_API_URL;
		}
		if (instance.apiKey == null) {
			instance.apiKey = "";
		}
		if (instance.timezone == null || instance.timezone.isBlank()) {
			instance.timezone = DEFAULT_TIMEZONE;
		} else {
			try {
				ZoneId.of(instance.timezone);
			} catch (DateTimeException e) {
				Zkcore.LOGGER.warn("Invalid timezone in zkcore.json, using Europe/Moscow");
				instance.timezone = DEFAULT_TIMEZONE;
			}
		}
		instance.timeoutMs = Math.clamp(instance.timeoutMs, 500, 15_000);
		instance.skinRefreshSeconds = Math.clamp(instance.skinRefreshSeconds, 0, 3600);
	}
}
