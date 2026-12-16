package com.zkcore.skin;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.zkcore.Zkcore;
import com.zkcore.config.ZkcoreConfig;
import com.zkcore.network.SkinSyncPayload;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class SkinSyncService {
	private final ZkcoreConfig config;
	private final SkinApiClient apiClient;
	private final Map<UUID, CachedSkin> cache = new ConcurrentHashMap<>();
	private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
		Thread thread = new Thread(runnable, "zkcore-skin-http");
		thread.setDaemon(true);
		return thread;
	});

	private SkinSyncService(ZkcoreConfig config) {
		this.config = config;
		this.apiClient = new SkinApiClient(config);
	}

	public static void register() {
		ZkcoreConfig config = ZkcoreConfig.get();
		if (!config.skinsEnabled) {
			Zkcore.LOGGER.info("zkcore skins disabled");
			return;
		}

		new SkinSyncService(config).hook();
		Zkcore.LOGGER.info("zkcore skins enabled; fetching from {} (timeout {} ms, refresh {} s)",
			config.apiUrl, config.timeoutMs, config.skinRefreshSeconds);
	}

	private void hook() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			sendAllCachedTo(player);
			queueFetch(server, player.getUUID(), player.getGameProfile().getName(), false);
		});

		if (config.skinRefreshSeconds > 0) {
			int interval = config.skinRefreshSeconds * 20;
			ServerTickEvents.END_SERVER_TICK.register(server -> {
				int tick = server.getTickCount();
				if (tick == 0 || tick % interval != 0) {
					return;
				}
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					queueFetch(server, player.getUUID(), player.getGameProfile().getName(), false);
				}
			});
		}

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(
				Commands.literal("zkcore")
					.requires(source -> source.hasPermission(2))
					.then(Commands.literal("skins")
						.then(Commands.literal("reload")
							.executes(this::reloadAll)
							.then(Commands.argument("username", StringArgumentType.word())
								.executes(this::reloadOne))))
			));
	}

	private int reloadAll(CommandContext<CommandSourceStack> context) {
		MinecraftServer server = context.getSource().getServer();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			queueFetch(server, player.getUUID(), player.getGameProfile().getName(), true);
		}
		context.getSource().sendSuccess(() -> Component.literal("Перезагрузка скинов всех игроков онлайн"), true);
		return 1;
	}

	private int reloadOne(CommandContext<CommandSourceStack> context) {
		String username = StringArgumentType.getString(context, "username");
		MinecraftServer server = context.getSource().getServer();
		ServerPlayer online = server.getPlayerList().getPlayerByName(username);
		if (online != null) {
			queueFetch(server, online.getUUID(), online.getGameProfile().getName(), true);
			context.getSource().sendSuccess(
				() -> Component.literal("Перезагрузка скина игрока " + online.getGameProfile().getName()),
				true
			);
			return 1;
		}

		CachedSkin cached = findByUsername(username);
		if (cached != null) {
			queueFetch(server, cached.playerId(), username, true);
			context.getSource().sendSuccess(
				() -> Component.literal("Перезагрузка скина игрока " + username),
				true
			);
			return 1;
		}

		context.getSource().sendFailure(Component.literal("Игрок не в сети и скин не в кэше: " + username));
		return 0;
	}

	private void queueFetch(MinecraftServer server, UUID uuid, String username, boolean force) {
		executor.execute(() -> fetchAndMaybeBroadcast(server, uuid, username, force));
	}

	private void fetchAndMaybeBroadcast(MinecraftServer server, UUID uuid, String username, boolean force) {
		CachedSkin existing = cache.get(uuid);
		String etag = (!force && existing != null) ? existing.etag() : null;
		SkinApiResult result = apiClient.fetch(username, etag);

		switch (result.status()) {
			case NOT_MODIFIED, ERROR -> {
			}
			case NOT_FOUND -> {
				cache.remove(uuid);
				broadcast(server, new SkinSyncPayload(uuid, false, new byte[0]));
			}
			case OK -> {
				SkinPng.ParsedSkin parsed = SkinPng.parse(result.png());
				if (parsed == null) {
					return;
				}
				cache.put(uuid, new CachedSkin(uuid, username, result.png(), result.etag(), parsed.slim()));
				Zkcore.LOGGER.info("Loaded skin for {} ({} bytes, slim={})", username, result.png().length, parsed.slim());
				broadcast(server, new SkinSyncPayload(uuid, parsed.slim(), result.png()));
			}
		}
	}

	private void sendAllCachedTo(ServerPlayer player) {
		for (CachedSkin skin : cache.values()) {
			ServerPlayNetworking.send(player, new SkinSyncPayload(skin.playerId(), skin.slim(), skin.png()));
		}
	}

	private void broadcast(MinecraftServer server, SkinSyncPayload payload) {
		server.execute(() -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				ServerPlayNetworking.send(player, payload);
			}
		});
	}

	private CachedSkin findByUsername(String username) {
		String lowered = username.toLowerCase(Locale.ROOT);
		for (CachedSkin skin : cache.values()) {
			if (skin.username() != null && skin.username().toLowerCase(Locale.ROOT).equals(lowered)) {
				return skin;
			}
		}
		return null;
	}
}
