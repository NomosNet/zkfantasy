package com.example.gate;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.example.Zktab;
import com.example.mixin.ServerLoginPacketListenerImplAccessor;
import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.networking.v1.LoginPacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;

public final class JoinGate {
	private static final ExecutorService HTTP_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "zktab-join-gate");
		thread.setDaemon(true);
		return thread;
	});

	private final JoinGateConfig config;
	private final JoinApiClient apiClient;
	private final JoinDecisionCache cache = new JoinDecisionCache();

	private JoinGate(JoinGateConfig config) {
		this.config = config;
		this.apiClient = new JoinApiClient(config);
	}

	public static void register() {
		JoinGateConfig config = JoinGateConfig.load();
		if (!config.joinGateEnabled) {
			Zktab.LOGGER.info("Join gate disabled (set joinGateEnabled=true in config/zktab.json)");
			return;
		}

		JoinGate gate = new JoinGate(config);
		ServerLoginConnectionEvents.QUERY_START.register(gate::onLoginStart);
		Zktab.LOGGER.info("Join gate enabled; checking {} (timeout {} ms, cache {} s, failClosed={})",
			config.apiUrl, config.timeoutMs, config.cacheTtlSeconds, config.failClosed);
	}

	private void onLoginStart(
		ServerLoginPacketListenerImpl handler,
		MinecraftServer server,
		LoginPacketSender sender,
		ServerLoginNetworking.LoginSynchronizer synchronizer
	) {
		GameProfile profile = ((ServerLoginPacketListenerImplAccessor) handler).getAuthenticatedProfile();
		if (profile == null || profile.getId() == null) {
			Zktab.LOGGER.warn("Join gate: authenticated profile missing; disconnecting");
			synchronizer.waitFor(CompletableFuture.runAsync(
				() -> handler.disconnect(Component.literal(config.missingProfileMessage)),
				server
			));
			return;
		}

		UUID uuid = profile.getId();
		String name = profile.getName() == null ? "" : profile.getName();

		synchronizer.waitFor(
			CompletableFuture.supplyAsync(() -> resolve(uuid, name), HTTP_EXECUTOR)
				.thenCompose(decision -> apply(handler, server, uuid, name, decision))
		);
	}

	private JoinDecision resolve(UUID uuid, String name) {
		try {
			JoinDecision cached = cache.get(uuid);
			if (cached != null) {
				return cached;
			}

			JoinDecision decision = apiClient.check(uuid, name);
			if (!"unavailable".equals(decision.status())) {
				cache.put(uuid, decision, Duration.ofSeconds(config.cacheTtlSeconds));
			}
			return decision;
		} catch (Exception e) {
			Zktab.LOGGER.warn("Join check failed for {} ({}): {}", name, uuid, e.toString());
			return JoinApiClient.unavailable(config);
		}
	}

	private CompletableFuture<Void> apply(
		ServerLoginPacketListenerImpl handler,
		MinecraftServer server,
		UUID uuid,
		String name,
		JoinDecision decision
	) {
		if (decision.allow()) {
			Zktab.LOGGER.debug("Join allowed for {} ({}) status={} cached={}", name, uuid, decision.status(), decision.cached());
			return CompletableFuture.completedFuture(null);
		}

		String message = decision.message() == null || decision.message().isBlank()
			? config.deniedMessage
			: decision.message();
		Zktab.LOGGER.info("Join denied for {} ({}) status={} cached={}", name, uuid, decision.status(), decision.cached());
		return CompletableFuture.runAsync(
			() -> handler.disconnect(Component.literal(message)),
			server
		);
	}
}
