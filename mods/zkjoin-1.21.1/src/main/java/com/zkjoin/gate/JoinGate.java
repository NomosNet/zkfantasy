package com.zkjoin.gate;

import com.mojang.authlib.GameProfile;
import com.zkjoin.Zkjoin;
import com.zkjoin.freeze.JoinFreeze;
import com.zkjoin.mixin.ServerLoginNetworkHandlerAccessor;
import com.zkjoin.network.ZkjoinNetworking;
import com.zkjoin.op.OpChallenge;
import com.zkjoin.ticket.JoinTicketConsumeClient;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.LoginPacketSender;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public final class JoinGate {
	public static final String LAUNCHER_KICK = "Зайдите через официальный лаунчер";
	private static final Pattern TICKET_SHAPE = Pattern.compile("^[A-Za-z0-9+/]{43}=$");

	private JoinGate() {
	}

	public static void register() {
		ServerLoginNetworking.registerGlobalReceiver(ZkjoinNetworking.CHANNEL, JoinGate::onLoginResponse);
		ServerLoginConnectionEvents.QUERY_START.register(JoinGate::onQueryStart);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onDisconnect(handler.player));
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
			if (!JoinFreeze.isFrozen(sender)) {
				return true;
			}
			if (OpChallenge.isActive(sender)) {
				OpChallenge.handleAnswer(sender, message.getSignedContent());
			}
			return false;
		});
	}

	private static boolean shouldEnforce(MinecraftServer server) {
		return server != null && server.isDedicated();
	}

	private static void onQueryStart(
		ServerLoginNetworkHandler handler,
		MinecraftServer server,
		LoginPacketSender sender,
		ServerLoginNetworking.LoginSynchronizer synchronizer
	) {
		if (!shouldEnforce(server)) {
			return;
		}
		sender.sendPacket(ZkjoinNetworking.CHANNEL, PacketByteBufs.create());
	}

	private static void onLoginResponse(
		MinecraftServer server,
		ServerLoginNetworkHandler handler,
		boolean understood,
		PacketByteBuf buf,
		ServerLoginNetworking.LoginSynchronizer synchronizer,
		PacketSender responseSender
	) {
		if (!shouldEnforce(server)) {
			return;
		}
		if (!understood) {
			deny(server, handler, synchronizer, LAUNCHER_KICK);
			return;
		}

		String ticket;
		try {
			ticket = buf.readString();
		} catch (RuntimeException e) {
			deny(server, handler, synchronizer, LAUNCHER_KICK);
			return;
		}
		if (!looksLikeTicket(ticket)) {
			deny(server, handler, synchronizer, LAUNCHER_KICK);
			return;
		}

		GameProfile profile = ((ServerLoginNetworkHandlerAccessor) handler).getProfile();
		if (profile == null || profile.getId() == null || profile.getName() == null || profile.getName().isBlank()) {
			deny(server, handler, synchronizer, LAUNCHER_KICK);
			return;
		}

		synchronizer.waitFor(
			JoinTicketConsumeClient.consume(ticket, profile.getName(), profile.getId().toString())
				.thenAcceptAsync(decision -> {
					if (!decision.allowed()) {
						disconnect(handler, decision.kickMessage());
					}
				}, server)
				.exceptionally(error -> {
					Zkjoin.LOGGER.warn("join gate failed");
					disconnect(handler, LAUNCHER_KICK);
					return null;
				})
		);
	}

	private static void deny(
		MinecraftServer server,
		ServerLoginNetworkHandler handler,
		ServerLoginNetworking.LoginSynchronizer synchronizer,
		String message
	) {
		synchronizer.waitFor(CompletableFuture.runAsync(
			() -> disconnect(handler, message),
			server
		));
	}

	private static void disconnect(ServerLoginNetworkHandler handler, String message) {
		String text = message == null || message.isBlank() ? LAUNCHER_KICK : message;
		try {
			handler.disconnect(Text.literal(text));
		} catch (RuntimeException e) {
			Zkjoin.LOGGER.warn("join gate disconnect failed");
		}
	}

	private static boolean looksLikeTicket(String ticket) {
		return ticket != null && TICKET_SHAPE.matcher(ticket).matches();
	}

	private static void onJoin(ServerPlayerEntity player) {
		if (!shouldEnforce(player.getServer())) {
			return;
		}
		if (player.hasPermissionLevel(2)) {
			OpChallenge.start(player);
		}
	}

	private static void onDisconnect(ServerPlayerEntity player) {
		UUID id = player.getUuid();
		JoinFreeze.remove(id);
		OpChallenge.clear(id);
	}
}
