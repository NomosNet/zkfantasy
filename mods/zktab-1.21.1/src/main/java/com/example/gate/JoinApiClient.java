package com.example.gate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import com.example.Zktab;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class JoinApiClient {
	private final JoinGateConfig config;
	private final HttpClient httpClient;

	public JoinApiClient(JoinGateConfig config) {
		this.config = config;
		this.httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofMillis(config.timeoutMs))
			.build();
	}

	public JoinDecision check(UUID uuid, String name) {
		URI uri;
		try {
			uri = URI.create(config.apiUrl.trim());
		} catch (IllegalArgumentException e) {
			Zktab.LOGGER.warn("Join API URL is invalid");
			return unavailable();
		}

		if (uri.getScheme() == null || uri.getHost() == null) {
			Zktab.LOGGER.warn("Join API URL is incomplete");
			return unavailable();
		}

		JsonObject body = new JsonObject();
		body.addProperty("uuid", uuid.toString());
		body.addProperty("name", name);

		HttpRequest.Builder request = HttpRequest.newBuilder(uri)
			.timeout(Duration.ofMillis(config.timeoutMs))
			.header("Content-Type", "application/json")
			.header("Accept", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));

		if (!config.apiToken.isBlank()) {
			request.header("Authorization", "Bearer " + config.apiToken);
		}

		try {
			HttpResponse<String> response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			return parseResponse(response.statusCode(), response.body(), config);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			Zktab.LOGGER.warn("Join API request interrupted for {} ({})", name, uuid);
			return unavailable();
		} catch (Exception e) {
			Zktab.LOGGER.warn("Join API request failed for {} ({}): {}", name, uuid, e.toString());
			return unavailable();
		}
	}

	static JoinDecision parseResponse(int statusCode, String body, JoinGateConfig config) {
		if (statusCode != 200) {
			Zktab.LOGGER.warn("Join API returned HTTP {}", statusCode);
			return unavailable(config);
		}
		if (body == null || body.isBlank()) {
			Zktab.LOGGER.warn("Join API returned an empty body");
			return unavailable(config);
		}

		try {
			JsonElement element = JsonParser.parseString(body);
			if (!element.isJsonObject()) {
				Zktab.LOGGER.warn("Join API returned a non-object JSON body");
				return unavailable(config);
			}

			JsonObject json = element.getAsJsonObject();
			if (!json.has("allow") || json.get("allow").isJsonNull()) {
				Zktab.LOGGER.warn("Join API response is missing allow");
				return unavailable(config);
			}

			boolean allow = json.get("allow").getAsBoolean();
			String status = readNullableString(json, "status");
			if (status == null || status.isBlank()) {
				status = allow ? "unknown" : "denied";
			}

			String message = readNullableString(json, "message");
			if (!allow && (message == null || message.isBlank())) {
				message = config.deniedMessage;
			}

			return new JoinDecision(allow, status, message, false);
		} catch (RuntimeException e) {
			Zktab.LOGGER.warn("Join API response could not be parsed: {}", e.toString());
			return unavailable(config);
		}
	}

	private JoinDecision unavailable() {
		return unavailable(config);
	}

	static JoinDecision unavailable(JoinGateConfig config) {
		if (config.failClosed) {
			return new JoinDecision(false, "unavailable", config.authUnavailableMessage, false);
		}
		return new JoinDecision(true, "unavailable", null, false);
	}

	private static String readNullableString(JsonObject json, String key) {
		if (!json.has(key) || json.get(key).isJsonNull()) {
			return null;
		}
		return json.get(key).getAsString();
	}
}
