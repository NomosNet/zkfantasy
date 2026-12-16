package com.zkshogun.nomoscity.province;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.compat.NomosikiCompat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

/**
 * Posts province level and religion requests to a Discord webhook.
 * The embed is built on the server thread; only the HTTP call leaves it.
 */
public final class ProvinceRequests {
	private static final int FIELD_LIMIT = 1024;
	private static final String[] LEVEL_NAMES = {
		"Ещё не оценён",
		"Деревня",
		"Почтовый город",
		"Замок-город",
		"Центр провинции",
		"Ставка даймё"
	};
	private static final ProvinceRequests INSTANCE = new ProvinceRequests();

	private final HttpClient httpClient = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(8))
		.build();
	private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "nomos-city-requests");
		thread.setDaemon(true);
		return thread;
	});

	private ProvinceRequests() {
	}

	public static JsonObject levelEmbed(ServerPlayer player, Province province) {
		int level = province.level();
		return embed(
			"Запрос повышения уровня",
			0x2980B9,
			player,
			province,
			levelName(level),
			levelName(level + 1)
		);
	}

	public static JsonObject religionEmbed(ServerPlayer player, Province province, ProvinceReligion target) {
		return embed(
			"Запрос смены религии",
			0x8E44AD,
			player,
			province,
			religionName(province.religion()),
			religionName(target)
		);
	}

	public static void post(String url, JsonObject body, Consumer<Boolean> done) {
		INSTANCE.executor.execute(() -> {
			boolean ok = false;
			try {
				HttpRequest request = HttpRequest.newBuilder()
					.uri(URI.create(url))
					.timeout(Duration.ofSeconds(10))
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
					.build();
				HttpResponse<String> response = INSTANCE.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
				int code = response.statusCode();
				ok = code >= 200 && code < 300;
				if (!ok) {
					NomosCity.LOGGER.warn("nomos-city: request webhook HTTP {} — {}", code, clip(response.body(), 200));
				}
			} catch (Exception exception) {
				NomosCity.LOGGER.warn("nomos-city: request webhook send failed", exception);
			}
			done.accept(ok);
		});
	}

	private static JsonObject embed(String title, int color, ServerPlayer player, Province province, String current, String requested) {
		int x = province.pos().getX();
		int y = province.pos().getY();
		int z = province.pos().getZ();
		JsonObject embed = new JsonObject();
		embed.addProperty("title", title);
		embed.addProperty("color", color);
		JsonArray fields = new JsonArray();
		field(fields, "Игрок", player.getGameProfile().getName() + " (" + factionLabel(NomosikiCompat.playerFaction(player.server, player.getUUID())) + ")", true);
		field(fields, "Провинция", provinceLabel(province) + " (" + factionLabel(province.faction()) + ")", false);
		field(fields, "Сейчас", current, true);
		field(fields, "Запрос", requested, true);
		field(fields, "Координаты", x + " " + y + " " + z + " (" + province.dimension() + ")", false);
		field(fields, "Телепорт", "/tp " + x + " " + y + " " + z, false);
		embed.add("fields", fields);
		JsonArray embeds = new JsonArray();
		embeds.add(embed);
		JsonObject body = new JsonObject();
		body.add("embeds", embeds);
		return body;
	}

	private static String levelName(int level) {
		return LEVEL_NAMES[Mth.clamp(level, 0, LEVEL_NAMES.length - 1)];
	}

	private static String religionName(ProvinceReligion religion) {
		return switch (religion) {
			case FOLK -> "Народная";
			case BUDDHISM -> "Буддизм";
			case CATHOLICISM -> "Католицизм";
			case PROTESTANTISM -> "Протестантизм";
		};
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
}
