package com.zkshogun.nomoscity.province;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.compat.NomosikiCompat;
import com.zkshogun.nomoscity.config.CityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Posts foreign-territory attempts to a moderation Discord webhook.
 * One player, province, action, and block share a message at most once every two minutes.
 */
public final class ProvinceModeration {
	private static final long WINDOW_MS = 120_000L;
	private static final int FIELD_LIMIT = 1024;
	private static final ProvinceModeration INSTANCE = new ProvinceModeration();

	private final HttpClient httpClient = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(8))
		.build();
	private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "nomos-city-discord");
		thread.setDaemon(true);
		return thread;
	});
	private final Map<Key, Bucket> buckets = new ConcurrentHashMap<>();

	private ProvinceModeration() {
	}

	public static void report(ServerPlayer player, BlockPos pos, ProvinceProtection.Action action, BlockState state, Province province) {
		INSTANCE.enqueue(player, pos, action, state, province);
	}

	private void enqueue(ServerPlayer player, BlockPos pos, ProvinceProtection.Action action, BlockState state, Province province) {
		String url = CityConfig.get().discordWebhookUrl;
		if (url == null || url.isBlank()) {
			return;
		}
		String blockId = String.valueOf(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
		Attempt attempt = new Attempt(
			player.getGameProfile().getName(),
			factionLabel(NomosikiCompat.playerFaction(player.server, player.getUUID())),
			action.label(),
			blockId,
			provinceLabel(province),
			factionLabel(province.faction()),
			pos.getX(),
			pos.getY(),
			pos.getZ(),
			province.dimension()
		);
		Key key = new Key(player.getUUID(), province.id(), action, blockId);
		long now = System.currentTimeMillis();
		Bucket bucket = this.buckets.computeIfAbsent(key, ignored -> new Bucket());
		synchronized (bucket) {
			bucket.pending++;
			bucket.attempt = attempt;
			if (bucket.lastSentMs == 0L || now - bucket.lastSentMs >= WINDOW_MS) {
				bucket.generation++;
				bucket.flushScheduled = false;
				flushLocked(url, bucket, now);
			} else if (!bucket.flushScheduled) {
				long delay = Math.max(0L, WINDOW_MS - (now - bucket.lastSentMs));
				bucket.flushScheduled = true;
				int generation = bucket.generation;
				this.executor.schedule(() -> flushLater(key, generation), delay, TimeUnit.MILLISECONDS);
			}
		}
		prune(now);
	}

	private void flushLater(Key key, int generation) {
		Bucket bucket = this.buckets.get(key);
		if (bucket == null) {
			return;
		}
		synchronized (bucket) {
			if (bucket.generation != generation) {
				return;
			}
			long now = System.currentTimeMillis();
			long wait = WINDOW_MS - (now - bucket.lastSentMs);
			if (wait > 50L) {
				this.executor.schedule(() -> flushLater(key, generation), wait, TimeUnit.MILLISECONDS);
				return;
			}
			bucket.flushScheduled = false;
			String url = CityConfig.get().discordWebhookUrl;
			if (url == null || url.isBlank()) {
				bucket.pending = 0;
				return;
			}
			flushLocked(url, bucket, now);
		}
	}

	private void flushLocked(String url, Bucket bucket, long now) {
		if (bucket.pending <= 0 || bucket.attempt == null) {
			return;
		}
		int count = bucket.pending;
		Attempt attempt = bucket.attempt;
		bucket.pending = 0;
		bucket.lastSentMs = now;
		sendAsync(url, attempt, count);
	}

	private void sendAsync(String url, Attempt attempt, int count) {
		JsonObject body = messageBody(attempt, count);
		this.executor.execute(() -> {
			try {
				HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create(url))
					.timeout(Duration.ofSeconds(10))
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
					.build();
				HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
				int code = response.statusCode();
				if (code < 200 || code >= 300) {
					NomosCity.LOGGER.warn("nomos-city: discord webhook HTTP {} — {}", code, clip(response.body(), 200));
				}
			} catch (Exception exception) {
				NomosCity.LOGGER.warn("nomos-city: discord webhook send failed", exception);
			}
		});
	}

	private void prune(long now) {
		this.buckets.entrySet().removeIf(entry -> {
			Bucket bucket = entry.getValue();
			synchronized (bucket) {
				return bucket.pending == 0 && !bucket.flushScheduled && bucket.lastSentMs > 0L && now - bucket.lastSentMs >= WINDOW_MS;
			}
		});
	}

	private static JsonObject messageBody(Attempt attempt, int count) {
		JsonObject embed = new JsonObject();
		embed.addProperty("title", "Попытка на чужой территории");
		embed.addProperty("color", 0xC0392B);
		JsonArray fields = new JsonArray();
		field(fields, "Игрок", attempt.playerName + " (" + attempt.playerFaction + ")", true);
		field(fields, "Действие", attempt.action, true);
		field(fields, "Блок", attempt.blockId, true);
		field(fields, "Провинция", attempt.provinceName + " (" + attempt.ownerFaction + ")", false);
		field(fields, "Координаты", attempt.x + " " + attempt.y + " " + attempt.z + " (" + attempt.dimension + ")", false);
		field(fields, "Попыток", Integer.toString(count), true);
		embed.add("fields", fields);
		JsonArray embeds = new JsonArray();
		embeds.add(embed);
		JsonObject body = new JsonObject();
		body.add("embeds", embeds);
		return body;
	}

	private static void field(JsonArray fields, String name, String value, boolean inline) {
		JsonObject field = new JsonObject();
		field.addProperty("name", name);
		field.addProperty("value", clip(value == null || value.isBlank() ? "—" : value, FIELD_LIMIT));
		field.addProperty("inline", inline);
		fields.add(field);
	}

	private static String factionLabel(String faction) {
		if (faction == null || faction.isBlank()) {
			return "без фракции";
		}
		return faction;
	}

	private static String provinceLabel(Province province) {
		if (province.name() == null || province.name().isBlank()) {
			return "без имени";
		}
		return province.name();
	}

	private static String clip(String raw, int max) {
		if (raw == null) {
			return "";
		}
		if (raw.length() <= max) {
			return raw;
		}
		if (max <= 3) {
			return raw.substring(0, max);
		}
		return raw.substring(0, max - 3) + "...";
	}

	private record Key(UUID playerId, UUID provinceId, ProvinceProtection.Action action, String blockId) {
	}

	private record Attempt(
		String playerName,
		String playerFaction,
		String action,
		String blockId,
		String provinceName,
		String ownerFaction,
		int x,
		int y,
		int z,
		String dimension
	) {
	}

	private static final class Bucket {
		private int pending;
		private long lastSentMs;
		private int generation;
		private boolean flushScheduled;
		private Attempt attempt;
	}
}
