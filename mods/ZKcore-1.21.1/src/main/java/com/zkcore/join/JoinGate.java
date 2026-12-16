package com.zkcore.join;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.zkcore.network.JoinTicketPayload;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class JoinGate {
	public static final String LAUNCHER_KICK = "Зайдите через официальный лаунчер";
	private static final long TICKET_TIMEOUT_MS = 10_000L;

	private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
	private static final Map<UUID, String> PENDING_TICKETS = new ConcurrentHashMap<>();

	private JoinGate() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(JoinTicketPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			String ticket = payload.ticket();
			context.server().execute(() -> onTicket(player, ticket));
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onDisconnect(handler.getPlayer()));
		ServerTickEvents.END_SERVER_TICK.register(JoinGate::tick);
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
			if (!JoinFreeze.isFrozen(sender)) {
				return true;
			}
			if (OpChallenge.isActive(sender)) {
				OpChallenge.handleAnswer(sender, message.signedContent());
			}
			return false;
		});
	}

	private static boolean shouldEnforce(MinecraftServer server) {
		return server != null && server.isDedicatedServer();
	}

	private static void onJoin(ServerPlayer player) {
		if (!shouldEnforce(player.getServer())) {
			return;
		}
		UUID id = player.getUUID();
		JoinFreeze.freeze(player);
		SESSIONS.put(id, new Session(System.currentTimeMillis()));
		String pending = PENDING_TICKETS.remove(id);
		if (pending != null) {
			consume(player, pending);
		}
	}

	private static void onTicket(ServerPlayer player, String ticket) {
		if (!shouldEnforce(player.getServer())) {
			return;
		}
		UUID id = player.getUUID();
		Session session = SESSIONS.get(id);
		if (session == null) {
			PENDING_TICKETS.put(id, ticket);
			return;
		}
		consume(player, ticket);
	}

	private static void consume(ServerPlayer player, String ticket) {
		Session session = SESSIONS.get(player.getUUID());
		if (session == null || session.ticketHandled) {
			return;
		}
		session.ticketHandled = true;
		MinecraftServer server = player.getServer();
		if (server == null) {
			kickLauncher(player);
			return;
		}
		String username = player.getGameProfile().getName();
		String uuid = player.getUUID().toString();
		JoinTicketConsumeClient.consume(ticket, username, uuid, ok ->
			server.execute(() -> onConsumeResult(server, player.getUUID(), ok)));
	}

	private static void onConsumeResult(MinecraftServer server, UUID playerId, boolean ok) {
		ServerPlayer player = server.getPlayerList().getPlayer(playerId);
		if (player == null) {
			return;
		}
		Session session = SESSIONS.get(playerId);
		if (session == null) {
			return;
		}
		if (!ok) {
			kickLauncher(player);
			return;
		}
		if (player.hasPermissions(2)) {
			OpChallenge.start(player);
			return;
		}
		JoinFreeze.unfreeze(player);
		SESSIONS.remove(playerId);
	}

	private static void kickLauncher(ServerPlayer player) {
		player.connection.disconnect(Component.literal(LAUNCHER_KICK));
	}

	private static void onDisconnect(ServerPlayer player) {
		UUID id = player.getUUID();
		SESSIONS.remove(id);
		PENDING_TICKETS.remove(id);
		JoinFreeze.remove(id);
		OpChallenge.clear(id);
	}

	private static void tick(MinecraftServer server) {
		if (!shouldEnforce(server)) {
			return;
		}
		long now = System.currentTimeMillis();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Session session = SESSIONS.get(player.getUUID());
			if (session == null || session.ticketHandled) {
				continue;
			}
			if (now - session.joinedAtMs >= TICKET_TIMEOUT_MS) {
				kickLauncher(player);
			}
		}
	}

	private static final class Session {
		private final long joinedAtMs;
		private boolean ticketHandled;

		private Session(long joinedAtMs) {
			this.joinedAtMs = joinedAtMs;
		}
	}
}
