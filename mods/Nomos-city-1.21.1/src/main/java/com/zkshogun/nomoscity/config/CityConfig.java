package com.zkshogun.nomoscity.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.zkshogun.nomoscity.NomosCity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CityConfig {
	public int defaultRadius = 96;
	public int unitsPerLevel = 8;
	/** How many workers may sit in the hire queue per province level. */
	public int workersPerLevel = 2;
	public int emeraldsPerValue = 10;
	public int secondsPerValue = 180;
	public float saturationPerValue = 6.0F;
	public float minFoodSaturation = 2.4F;
	public float rushSaturationChunk = 6.0F;
	public float minDurationFraction = 0.2F;
	/** Seconds an enemy leader must hold a province marker during wartime. */
	public int captureSeconds = 180;
	/** Copper value of one extra chunk. 100 is one gold coin. */
	public int chunkPriceCopper = 100;
	/** How many chunks a province may buy beyond its square. */
	public int maxExtraChunks = 32;
	/** How far past the square edge a bought chunk may sit, in blocks. */
	public int extraChunkRange = 32;
	/** Discord webhook for a separate moderation channel. Empty disables reports. */
	public String discordWebhookUrl = "";
	/** Discord webhook for province level and religion requests. Empty disables them. */
	public String requestWebhookUrl = "";

	private static CityConfig instance = new CityConfig();

	public CityConfig() {
	}

	public static CityConfig get() {
		return instance;
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("nomos-city.json");
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		boolean writeMissing = false;
		try {
			if (Files.exists(path)) {
				String raw = Files.readString(path);
				writeMissing = !hasConfigKeys(raw);
				try (Reader reader = Files.newBufferedReader(path)) {
					CityConfig loaded = gson.fromJson(reader, CityConfig.class);
					if (loaded != null) {
						instance = loaded;
					}
				}
			} else {
				Files.createDirectories(path.getParent());
				write(path, gson);
			}
		} catch (IOException exception) {
			NomosCity.LOGGER.warn("Could not load nomos-city config", exception);
			writeMissing = false;
		}
		instance.sanitize();
		if (writeMissing) {
			try {
				write(path, gson);
			} catch (IOException exception) {
				NomosCity.LOGGER.warn("Could not add webhook keys to nomos-city config", exception);
			}
		}
	}

	private static boolean hasConfigKeys(String raw) {
		try {
			JsonElement parsed = JsonParser.parseString(raw);
			if (!parsed.isJsonObject()) {
				return true;
			}
			var object = parsed.getAsJsonObject();
			return object.has("discordWebhookUrl")
				&& object.has("requestWebhookUrl")
				&& object.has("chunkPriceCopper")
				&& object.has("maxExtraChunks")
				&& object.has("extraChunkRange");
		} catch (RuntimeException exception) {
			return true;
		}
	}

	private static void write(Path path, Gson gson) throws IOException {
		try (Writer writer = Files.newBufferedWriter(path)) {
			gson.toJson(instance, writer);
		}
	}

	private void sanitize() {
		this.defaultRadius = Mth.clamp(this.defaultRadius, 8, 256);
		this.unitsPerLevel = Mth.clamp(this.unitsPerLevel, 1, 128);
		if (this.workersPerLevel <= 0) {
			this.workersPerLevel = 2;
		}
		this.workersPerLevel = Mth.clamp(this.workersPerLevel, 1, 64);
		this.emeraldsPerValue = Mth.clamp(this.emeraldsPerValue, 0, 10000);
		this.secondsPerValue = Mth.clamp(this.secondsPerValue, 1, 7200);
		if (this.saturationPerValue < 0.0F) {
			this.saturationPerValue = 0.0F;
		}
		if (this.minFoodSaturation < 0.0F) {
			this.minFoodSaturation = 0.0F;
		}
		if (this.rushSaturationChunk < 0.01F) {
			this.rushSaturationChunk = 6.0F;
		}
		this.minDurationFraction = Mth.clamp(this.minDurationFraction, 0.05F, 1.0F);
		if (this.captureSeconds < 5) {
			this.captureSeconds = 180;
		}
		this.captureSeconds = Mth.clamp(this.captureSeconds, 5, 3600);
		if (this.chunkPriceCopper <= 0) {
			this.chunkPriceCopper = 100;
		}
		this.chunkPriceCopper = Mth.clamp(this.chunkPriceCopper, 1, 100_000);
		if (this.maxExtraChunks <= 0) {
			this.maxExtraChunks = 32;
		}
		this.maxExtraChunks = Mth.clamp(this.maxExtraChunks, 1, 256);
		if (this.extraChunkRange <= 0) {
			this.extraChunkRange = 32;
		}
		this.extraChunkRange = Mth.clamp(this.extraChunkRange, 1, 256);
		this.discordWebhookUrl = cleanUrl(this.discordWebhookUrl);
		this.requestWebhookUrl = cleanUrl(this.requestWebhookUrl);
	}

	private static String cleanUrl(String url) {
		return url == null ? "" : url.trim();
	}
}
