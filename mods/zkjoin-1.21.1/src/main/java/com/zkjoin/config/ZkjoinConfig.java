package com.zkjoin.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.zkjoin.Zkjoin;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.ZoneId;

public final class ZkjoinConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String DEFAULT_TIMEZONE = "Europe/Moscow";
	private static final String DEFAULT_API_URL = "https://example.com";
	private static final String DEFAULT_API_KEY = "nOKPbYbhxOgZYRA0SQrktWnEkKNY3uPG";

	private static ZkjoinConfig instance = new ZkjoinConfig();

	public String apiUrl = DEFAULT_API_URL;
	public String apiKey = DEFAULT_API_KEY;
	public String timezone = DEFAULT_TIMEZONE;

	private ZkjoinConfig() {
	}

	public static ZkjoinConfig get() {
		return instance;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("zkjoin.json");
	}

	public static void load() {
		Path file = path();
		if (Files.isRegularFile(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				ZkjoinConfig loaded = GSON.fromJson(reader, ZkjoinConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception e) {
				Zkjoin.LOGGER.warn("Failed to read config/zkjoin.json");
			}
		} else {
			instance = new ZkjoinConfig();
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
			Zkjoin.LOGGER.warn("Failed to write config/zkjoin.json");
		}
	}

	public String consumeUrl() {
		String base = apiUrl == null ? "" : apiUrl.trim();
		while (base.endsWith("/")) {
			base = base.substring(0, base.length() - 1);
		}
		return base + "/v1/internal/join-ticket/consume";
	}

	public ZoneId zoneId() {
		try {
			return ZoneId.of(timezone);
		} catch (DateTimeException e) {
			return ZoneId.of(DEFAULT_TIMEZONE);
		}
	}

	private static void normalize() {
		if (instance.apiUrl == null || instance.apiUrl.isBlank()) {
			instance.apiUrl = DEFAULT_API_URL;
		}
		if (instance.apiKey == null || instance.apiKey.isBlank()) {
			instance.apiKey = DEFAULT_API_KEY;
		}
		if (instance.timezone == null || instance.timezone.isBlank()) {
			instance.timezone = DEFAULT_TIMEZONE;
		} else {
			try {
				ZoneId.of(instance.timezone);
			} catch (DateTimeException e) {
				Zkjoin.LOGGER.warn("Invalid timezone in zkjoin.json, using Europe/Moscow");
				instance.timezone = DEFAULT_TIMEZONE;
			}
		}
	}
}
