package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

import java.util.ArrayDeque;

/**
 * Estimates remote-server TPS from world gameTime vs wall clock over a sliding window.
 */
public final class TabTpsTracker {
	private static final long WINDOW_NANOS = 2_000_000_000L;
	private static final long MIN_WINDOW_NANOS = 500_000_000L;

	private static final ArrayDeque<Sample> samples = new ArrayDeque<>();
	private static double estimatedTps = Double.NaN;

	private TabTpsTracker() {
	}

	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		ClientLevel level = minecraft.level;
		if (level == null || minecraft.getSingleplayerServer() != null) {
			reset();
			return;
		}

		long gameTime = level.getGameTime();
		long now = System.nanoTime();

		if (!samples.isEmpty() && gameTime < samples.getLast().gameTime) {
			samples.clear();
			estimatedTps = Double.NaN;
		}

		samples.addLast(new Sample(now, gameTime));
		while (samples.size() > 1 && now - samples.getFirst().nanos > WINDOW_NANOS) {
			samples.removeFirst();
		}

		Sample first = samples.getFirst();
		Sample last = samples.getLast();
		long elapsedNanos = last.nanos - first.nanos;
		if (elapsedNanos < MIN_WINDOW_NANOS) {
			return;
		}

		double seconds = elapsedNanos / 1_000_000_000.0;
		double tps = (last.gameTime - first.gameTime) / seconds;
		float tickRate = level.tickRateManager().tickrate();
		estimatedTps = Math.max(0.0, Math.min(tickRate, tps));
	}

	public static double getEstimatedTps() {
		return estimatedTps;
	}

	public static void reset() {
		samples.clear();
		estimatedTps = Double.NaN;
	}

	private record Sample(long nanos, long gameTime) {
	}
}
