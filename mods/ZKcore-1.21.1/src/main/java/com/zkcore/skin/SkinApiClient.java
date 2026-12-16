package com.zkcore.skin;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import com.zkcore.Zkcore;
import com.zkcore.config.ZkcoreConfig;

public final class SkinApiClient {
	private final ZkcoreConfig config;
	private final HttpClient httpClient;

	public SkinApiClient(ZkcoreConfig config) {
		this.config = config;
		this.httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofMillis(config.timeoutMs))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();
	}

	public SkinApiResult fetch(String username, String previousEtag) {
		if (username == null || username.isBlank()) {
			return SkinApiResult.error();
		}

		URI uri = resolveUri(username);
		if (uri == null) {
			return SkinApiResult.error();
		}

		HttpRequest.Builder request = HttpRequest.newBuilder(uri)
			.timeout(Duration.ofMillis(config.timeoutMs))
			.header("Accept", "image/png")
			.GET();
		if (previousEtag != null && !previousEtag.isBlank()) {
			request.header("If-None-Match", previousEtag);
		}

		try {
			HttpResponse<InputStream> response = httpClient.send(
				request.build(),
				HttpResponse.BodyHandlers.ofInputStream()
			);
			return parseResponse(response);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			Zkcore.LOGGER.warn("Skin API request interrupted for {}", username);
			return SkinApiResult.error();
		} catch (Exception e) {
			Zkcore.LOGGER.warn("Skin API request failed for {}: {}", username, e.toString());
			return SkinApiResult.error();
		}
	}

	private URI resolveUri(String username) {
		URI uri;
		try {
			String encoded = URLEncoder.encode(username, StandardCharsets.UTF_8).replace("+", "%20");
			uri = URI.create(config.skinUrl(encoded));
		} catch (IllegalArgumentException e) {
			Zkcore.LOGGER.warn("Skin API URL is invalid for {}", username);
			return null;
		}

		if (uri.getScheme() == null || uri.getHost() == null) {
			Zkcore.LOGGER.warn("Skin API URL is incomplete");
			return null;
		}
		return uri;
	}

	private static SkinApiResult parseResponse(HttpResponse<InputStream> response) {
		int status = response.statusCode();
		if (status == 304) {
			return SkinApiResult.notModified(etag(response));
		}
		if (status == 404) {
			return SkinApiResult.notFound();
		}
		if (status != 200) {
			Zkcore.LOGGER.warn("Skin API returned HTTP {}", status);
			return SkinApiResult.error();
		}

		byte[] body;
		try (InputStream in = response.body()) {
			body = in.readNBytes(SkinPng.MAX_BYTES + 1);
		} catch (Exception e) {
			Zkcore.LOGGER.warn("Skin API body could not be read: {}", e.toString());
			return SkinApiResult.error();
		}

		if (body.length == 0 || body.length > SkinPng.MAX_BYTES) {
			Zkcore.LOGGER.warn("Skin API returned an empty or oversized PNG");
			return SkinApiResult.error();
		}
		if (SkinPng.parse(body) == null) {
			Zkcore.LOGGER.warn("Skin API returned a PNG that is not a valid Minecraft skin");
			return SkinApiResult.error();
		}
		return SkinApiResult.ok(body, etag(response));
	}

	private static String etag(HttpResponse<?> response) {
		return response.headers().firstValue("ETag").orElse(null);
	}
}
