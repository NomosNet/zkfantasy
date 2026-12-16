package com.zkcore.join;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Consumer;

import com.google.gson.JsonObject;
import com.zkcore.Zkcore;
import com.zkcore.config.ZkcoreConfig;

public final class JoinTicketConsumeClient {
	private JoinTicketConsumeClient() {
	}

	public static void consume(String ticket, String username, String uuid, Consumer<Boolean> callback) {
		ZkcoreConfig config = ZkcoreConfig.get();
		if (config.apiUrl == null || config.apiUrl.isBlank() || config.apiKey == null || config.apiKey.isBlank()) {
			callback.accept(false);
			return;
		}
		if (ticket == null || ticket.isBlank()) {
			callback.accept(false);
			return;
		}

		Duration timeout = Duration.ofMillis(config.timeoutMs);
		JsonObject body = new JsonObject();
		body.addProperty("ticket", ticket);
		body.addProperty("username", username);
		body.addProperty("uuid", uuid);

		HttpRequest request;
		try {
			request = HttpRequest.newBuilder(URI.create(config.consumeUrl()))
				.timeout(timeout)
				.header("X-Game-Server-Key", config.apiKey)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
				.build();
		} catch (IllegalArgumentException e) {
			Zkcore.LOGGER.warn("join-ticket consume failed: invalid apiUrl");
			callback.accept(false);
			return;
		}

		HttpClient.newBuilder()
			.connectTimeout(timeout)
			.build()
			.sendAsync(request, HttpResponse.BodyHandlers.discarding())
			.whenComplete((response, error) -> {
				if (error != null) {
					Zkcore.LOGGER.warn("join-ticket consume failed");
					callback.accept(false);
					return;
				}
				int status = response.statusCode();
				if (status != 200) {
					Zkcore.LOGGER.warn("join-ticket consume rejected: HTTP {}", status);
					callback.accept(false);
					return;
				}
				callback.accept(true);
			});
	}
}
