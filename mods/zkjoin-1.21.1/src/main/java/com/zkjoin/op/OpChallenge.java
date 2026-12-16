package com.zkjoin.op;

import com.zkjoin.config.ZkjoinConfig;
import com.zkjoin.freeze.JoinFreeze;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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

	public static void start(ServerPlayerEntity player) {
		JoinFreeze.freeze(player);
		long now = System.currentTimeMillis();
		State state = new State(now);
		ACTIVE.put(player.getUuid(), state);
		sendPrompt(player, state, now);
	}

	public static boolean isActive(ServerPlayerEntity player) {
		return player != null && ACTIVE.containsKey(player.getUuid());
	}

	public static void handleAnswer(ServerPlayerEntity player, String raw) {
		State state = ACTIVE.get(player.getUuid());
		if (state == null) {
			return;
		}
		String answer = raw == null ? "" : raw.trim();
		String expected = LocalDate.now(ZkjoinConfig.get().zoneId()).format(DATE);
		if (answer.equals(expected)) {
			ACTIVE.remove(player.getUuid());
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
		List<ServerPlayerEntity> toKick = new ArrayList<>();
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			State state = ACTIVE.get(player.getUuid());
			if (state == null) {
				continue;
			}
			if (now - state.startedAtMs >= TIMEOUT_MS) {
				toKick.add(player);
				continue;
			}
			if (now - state.lastPromptAtMs >= REMIND_INTERVAL_MS) {
				sendPrompt(player, state, now);
			}
		}
		for (ServerPlayerEntity player : toKick) {
			kickSilent(player);
		}
	}

	private static void sendPrompt(ServerPlayerEntity player, State state, long now) {
		player.sendMessage(Text.literal(PROMPT), false);
		state.lastPromptAtMs = now;
	}

	private static void kickSilent(ServerPlayerEntity player) {
		ACTIVE.remove(player.getUuid());
		player.networkHandler.disconnect(Text.empty());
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
