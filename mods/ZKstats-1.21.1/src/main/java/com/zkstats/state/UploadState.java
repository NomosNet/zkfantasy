package com.zkstats.state;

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
import java.time.LocalDate;

public final class UploadState {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static UploadState instance = new UploadState();

	public String lastSentDate = "";

	private UploadState() {
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("zkstats-state.json");
	}

	public static void load() {
		Path file = path();
		if (!Files.isRegularFile(file)) {
			instance = new UploadState();
			return;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			UploadState loaded = GSON.fromJson(reader, UploadState.class);
			instance = loaded == null ? new UploadState() : loaded;
		} catch (Exception e) {
			Zkstats.LOGGER.warn("Failed to read config/zkstats-state.json");
			instance = new UploadState();
		}
		if (instance.lastSentDate == null) {
			instance.lastSentDate = "";
		}
	}

	public static boolean sentOn(LocalDate day) {
		return day != null && day.toString().equals(instance.lastSentDate);
	}

	public static void markSent(LocalDate day) {
		instance.lastSentDate = day.toString();
		Path file = path();
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			Zkstats.LOGGER.warn("Failed to write config/zkstats-state.json");
		}
	}
}
