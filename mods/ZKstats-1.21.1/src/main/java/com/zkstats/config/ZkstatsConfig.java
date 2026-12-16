package com.zkstats.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.zkstats.Zkstats;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.ZoneId;

public final class ZkstatsConfig {
	public static final String SERVER_ID = "shogun";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String DEFAULT_TIMEZONE = "Europe/Moscow";

	private static ZkstatsConfig instance = new ZkstatsConfig();

	public String apiUrl = "";
	public String apiKey = "";
	public String timezone = DEFAULT_TIMEZONE;

	private ZkstatsConfig() {
	}

	public static ZkstatsConfig get() {
		return instance;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("zkstats.json");
	}

	public static void load() {
		Path file = path();
		if (Files.isRegularFile(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				ZkstatsConfig loaded = GSON.fromJson(reader, ZkstatsConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception e) {
				Zkstats.LOGGER.warn("Failed to read config/zkstats.json");
			}
		} else {
			instance = new ZkstatsConfig();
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
			Zkstats.LOGGER.warn("Failed to write config/zkstats.json");
		}
	}

	public boolean isReady() {
		return apiUrl != null && !apiUrl.isBlank() && apiKey != null && !apiKey.isBlank();
	}

	public String statsUrl() {
		String base = apiUrl == null ? "" : apiUrl.trim();
		while (base.endsWith("/")) {
			base = base.substring(0, base.length() - 1);
		}
		return base + "/v1/internal/stats";
	}

	public ZoneId zoneId() {
		try {
			return ZoneId.of(timezone == null || timezone.isBlank() ? DEFAULT_TIMEZONE : timezone);
		} catch (DateTimeException e) {
			return ZoneId.of(DEFAULT_TIMEZONE);
		}
	}

	private static void normalize() {
		if (instance.apiUrl == null) {
			instance.apiUrl = "";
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
				Zkstats.LOGGER.warn("Invalid timezone in zkstats.json, using Europe/Moscow");
				instance.timezone = DEFAULT_TIMEZONE;
			}
		}
	}
}
