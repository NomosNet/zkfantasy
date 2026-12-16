package com.example.skin;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import com.example.Skinzk;
import com.example.config.SkinzkConfig;

public final class SkinApiClient {
	private final SkinzkConfig config;
	private final HttpClient httpClient;

	public SkinApiClient(SkinzkConfig config) {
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
			Skinzk.LOGGER.warn("Skin API request interrupted for {}", username);
			return SkinApiResult.error();
		} catch (Exception e) {
			Skinzk.LOGGER.warn("Skin API request failed for {}: {}", username, e.toString());
			return SkinApiResult.error();
		}
	}

	private URI resolveUri(String username) {
		String base = config.apiBaseUrl == null ? "" : config.apiBaseUrl.trim();
		if (base.endsWith("/")) {
			base = base.substring(0, base.length() - 1);
		}

		URI uri;
		try {
			String encoded = URLEncoder.encode(username, StandardCharsets.UTF_8).replace("+", "%20");
			uri = URI.create(base + "/v1/skins/" + encoded);
		} catch (IllegalArgumentException e) {
			Skinzk.LOGGER.warn("Skin API URL is invalid for {}", username);
			return null;
		}

		if (uri.getScheme() == null || uri.getHost() == null) {
			Skinzk.LOGGER.warn("Skin API URL is incomplete: {}", config.apiBaseUrl);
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
			Skinzk.LOGGER.warn("Skin API returned HTTP {}", status);
			return SkinApiResult.error();
		}

		byte[] body;
		try (InputStream in = response.body()) {
			body = in.readNBytes(SkinPng.MAX_BYTES + 1);
		} catch (Exception e) {
			Skinzk.LOGGER.warn("Skin API body could not be read: {}", e.toString());
			return SkinApiResult.error();
		}

		if (body.length == 0 || body.length > SkinPng.MAX_BYTES) {
			Skinzk.LOGGER.warn("Skin API returned an empty or oversized PNG");
			return SkinApiResult.error();
		}
		if (SkinPng.parse(body) == null) {
			Skinzk.LOGGER.warn("Skin API returned a PNG that is not a valid Minecraft skin");
			return SkinApiResult.error();
		}
		return SkinApiResult.ok(body, etag(response));
	}

	private static String etag(HttpResponse<?> response) {
		return response.headers().firstValue("ETag").orElse(null);
	}
}
