package com.zkcore.join;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.zkcore.config.ZkcoreConfig;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class OpChallenge {
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
	private static final long TIMEOUT_MS = 120_000L;
	private static final long REMIND_INTERVAL_MS = 10_000L;
	private static final int MAX_FAILURES = 3;
	private static final String PROMPT = "Введите вашего любимое животное";

	private static final Map<UUID, State> ACTIVE = new ConcurrentHashMap<>();

	private OpChallenge() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(OpChallenge::tick);
	}

	public static void start(ServerPlayer player) {
		long now = System.currentTimeMillis();
		State state = new State(now);
		ACTIVE.put(player.getUUID(), state);
		sendPrompt(player, state, now);
	}

	public static boolean isActive(ServerPlayer player) {
		return player != null && ACTIVE.containsKey(player.getUUID());
	}

	public static void handleAnswer(ServerPlayer player, String raw) {
		State state = ACTIVE.get(player.getUUID());
		if (state == null) {
			return;
		}
		String answer = raw == null ? "" : raw.trim();
		String expected = LocalDate.now(ZkcoreConfig.get().zoneId()).format(DATE);
		if (answer.equals(expected)) {
			ACTIVE.remove(player.getUUID());
			JoinFreeze.unfreeze(player);
			return;
		}
		state.failures++;
		if (state.failures >= MAX_FAILURES) {
			kickSilent(player);
		}
	}

	public static void clear(UUID playerId) {
		ACTIVE.remove(playerId);
	}

	private static void tick(MinecraftServer server) {
		long now = System.currentTimeMillis();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			State state = ACTIVE.get(player.getUUID());
			if (state == null) {
				continue;
			}
			if (now - state.startedAtMs >= TIMEOUT_MS) {
				kickSilent(player);
				continue;
			}
			if (now - state.lastPromptAtMs >= REMIND_INTERVAL_MS) {
				sendPrompt(player, state, now);
			}
		}
	}

	private static void sendPrompt(ServerPlayer player, State state, long now) {
		player.sendSystemMessage(Component.literal(PROMPT));
		state.lastPromptAtMs = now;
	}

	private static void kickSilent(ServerPlayer player) {
		ACTIVE.remove(player.getUUID());
		player.connection.disconnect(Component.empty());
	}

	private static final class State {
		private final long startedAtMs;
		private long lastPromptAtMs;
		private int failures;

		private State(long startedAtMs) {
			this.startedAtMs = startedAtMs;
			this.lastPromptAtMs = startedAtMs;
		}
	}
}
