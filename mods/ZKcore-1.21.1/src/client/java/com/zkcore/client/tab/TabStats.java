package com.zkcore.client.tab;

import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;

public final class TabStats {
	private TabStats() {
	}

	public static Component line() {
		Minecraft minecraft = Minecraft.getInstance();

		MutableComponent line = Component.empty();
		appendFps(line, minecraft);
		appendSeparator(line);
		appendTps(line, minecraft);
		appendSeparator(line);
		appendPing(line, minecraft);
		return line;
	}

	private static void appendFps(MutableComponent line, Minecraft minecraft) {
		int fps = minecraft.getFps();
		line.append(label("FPS: "));
		line.append(value(String.valueOf(fps), fpsColor(fps)));
	}

	private static void appendTps(MutableComponent line, Minecraft minecraft) {
		line.append(label("TPS: "));

		Double tps = resolveTps(minecraft);
		if (tps == null || !Double.isFinite(tps)) {
			line.append(value("—", ChatFormatting.DARK_GRAY));
			return;
		}

		double clamped = Math.max(0.0, tps);
		line.append(value(String.format(Locale.ROOT, "%.1f", clamped), tpsColor(clamped)));
	}

	private static void appendPing(MutableComponent line, Minecraft minecraft) {
		line.append(label("Ping: "));

		Integer ping = resolvePing(minecraft);
		if (ping == null) {
			line.append(value("—", ChatFormatting.DARK_GRAY));
			return;
		}

		line.append(value(ping + "ms", pingColor(ping)));
	}

	private static Double resolveTps(Minecraft minecraft) {
		MinecraftServer server = minecraft.getSingleplayerServer();
		if (server != null) {
			long nanos = server.getAverageTickTimeNanos();
			float tickRate = server.tickRateManager().tickrate();
			if (nanos <= 0L) {
				return (double) tickRate;
			}
			return Math.min(tickRate, 1_000_000_000.0 / nanos);
		}

		double estimated = TabTpsTracker.getEstimatedTps();
		return Double.isFinite(estimated) ? estimated : null;
	}

	private static Integer resolvePing(Minecraft minecraft) {
		if (minecraft.player == null) {
			return null;
		}

		ClientPacketListener connection = minecraft.getConnection();
		if (connection == null) {
			return null;
		}

		PlayerInfo info = connection.getPlayerInfo(minecraft.player.getUUID());
		if (info == null) {
			return null;
		}

		return info.getLatency();
	}

	private static ChatFormatting fpsColor(int fps) {
		if (fps >= 60) {
			return ChatFormatting.GREEN;
		}
		if (fps >= 30) {
			return ChatFormatting.YELLOW;
		}
		return ChatFormatting.RED;
	}

	private static ChatFormatting tpsColor(double tps) {
		if (tps >= 19.0) {
			return ChatFormatting.GREEN;
		}
		if (tps >= 15.0) {
			return ChatFormatting.YELLOW;
		}
		return ChatFormatting.RED;
	}

	private static ChatFormatting pingColor(int ping) {
		if (ping <= 80) {
			return ChatFormatting.GREEN;
		}
		if (ping <= 150) {
			return ChatFormatting.YELLOW;
		}
		return ChatFormatting.RED;
	}

	private static Component label(String text) {
		return Component.literal(text).withStyle(ChatFormatting.GRAY);
	}

	private static Component value(String text, ChatFormatting color) {
		return Component.literal(text).withStyle(color);
	}

	private static void appendSeparator(MutableComponent line) {
		line.append(Component.literal("  |  ").withStyle(ChatFormatting.DARK_GRAY));
	}
}
