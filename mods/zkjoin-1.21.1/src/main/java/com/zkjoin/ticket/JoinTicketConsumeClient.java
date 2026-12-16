package com.zkjoin.ticket;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zkjoin.Zkjoin;
import com.zkjoin.config.ZkjoinConfig;
import com.zkjoin.gate.JoinGate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class JoinTicketConsumeClient {
	private static final Duration TIMEOUT = Duration.ofSeconds(5);
	private static final HttpClient CLIENT = HttpClient.newBuilder()
		.connectTimeout(TIMEOUT)
		.build();

	private JoinTicketConsumeClient() {
	}

	public record Decision(boolean allowed, String kickMessage) {
		public static Decision allow() {
			return new Decision(true, "");
		}

		public static Decision deny(String message) {
			if (message == null || message.isBlank()) {
				return new Decision(false, JoinGate.LAUNCHER_KICK);
			}
			return new Decision(false, message);
		}
	}

	public static CompletableFuture<Decision> consume(String ticket, String username, String uuid) {
		ZkjoinConfig config = ZkjoinConfig.get();
		if (config.apiUrl == null || config.apiUrl.isBlank() || config.apiKey == null || config.apiKey.isBlank()) {
			return CompletableFuture.completedFuture(Decision.deny(JoinGate.LAUNCHER_KICK));
		}
		if (ticket == null || ticket.isBlank()) {
			return CompletableFuture.completedFuture(Decision.deny(JoinGate.LAUNCHER_KICK));
		}

		JsonObject body = new JsonObject();
		body.addProperty("ticket", ticket);
		body.addProperty("username", username);
		body.addProperty("uuid", uuid);

		HttpRequest request;
		try {
			request = HttpRequest.newBuilder(URI.create(config.consumeUrl()))
				.timeout(TIMEOUT)
				.header("X-Game-Server-Key", config.apiKey)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
				.build();
		} catch (IllegalArgumentException e) {
			Zkjoin.LOGGER.warn("join-ticket consume failed: invalid apiUrl");
			return CompletableFuture.completedFuture(Decision.deny(JoinGate.LAUNCHER_KICK));
		}

		return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString())
			.handle((response, error) -> {
				if (error != null || response == null) {
					Zkjoin.LOGGER.warn("join-ticket consume failed");
					return Decision.deny(JoinGate.LAUNCHER_KICK);
				}
				int status = response.statusCode();
				if (status == 200) {
					return Decision.allow();
				}
				if (status == 403) {
					String message = messageFromBody(response.body());
					if (message == null || message.isBlank()) {
						Zkjoin.LOGGER.warn("join-ticket consume rejected: HTTP 403");
						return Decision.deny(JoinGate.LAUNCHER_KICK);
					}
					Zkjoin.LOGGER.warn("join-ticket consume rejected: HTTP 403");
					return Decision.deny(message);
				}
				Zkjoin.LOGGER.warn("join-ticket consume rejected: HTTP {}", status);
				return Decision.deny(JoinGate.LAUNCHER_KICK);
			});
	}

	private static String messageFromBody(String body) {
		if (body == null || body.isBlank()) {
			return null;
		}
		try {
			JsonElement root = JsonParser.parseString(body);
			if (!root.isJsonObject()) {
				return null;
			}
			JsonObject object = root.getAsJsonObject();
			if (!object.has("message") || object.get("message").isJsonNull()) {
				return null;
			}
			return object.get("message").getAsString();
		} catch (Exception e) {
			return null;
		}
	}
}
