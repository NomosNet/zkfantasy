package com.zkstats.collect;

import com.zkstats.Zkstats;
import com.zkstats.config.ZkstatsConfig;
import com.zkstats.state.UploadState;
import com.zkstats.upload.StatsUploadClient;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class StatsCollector {
	private static final long MIN_DELAY_MS = 1000L;

	private static ScheduledExecutorService executor;
	private static volatile MinecraftServer server;

	private StatsCollector() {
	}

	public static void start(MinecraftServer minecraft) {
		stop();
		server = minecraft;
		ZkstatsConfig.load();
		UploadState.load();
		executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
			Thread thread = new Thread(runnable, "zkstats");
			thread.setDaemon(true);
			return thread;
		});
		executor.execute(StatsCollector::tick);
	}

	public static void stop() {
		server = null;
		ScheduledExecutorService running = executor;
		executor = null;
		if (running != null) {
			running.shutdownNow();
		}
	}

	private static void tick() {
		try {
			ZoneId zone = ZkstatsConfig.get().zoneId();
			ZonedDateTime now = ZonedDateTime.now(zone);
			LocalDate today = now.toLocalDate();
			ZonedDateTime noon = today.atTime(LocalTime.of(12, 0)).atZone(zone);
			if (!now.isBefore(noon) && !UploadState.sentOn(today)) {
				if (collect()) {
					UploadState.markSent(today);
				}
			}
			scheduleNext(zone);
		} catch (Exception e) {
			Zkstats.LOGGER.warn("Stats schedule failed");
		}
	}

	private static void scheduleNext(ZoneId zone) {
		ScheduledExecutorService running = executor;
		if (running == null || running.isShutdown()) {
			return;
		}
		ZonedDateTime now = ZonedDateTime.now(zone);
		ZonedDateTime noon = now.toLocalDate().atTime(LocalTime.of(12, 0)).atZone(zone);
		ZonedDateTime next = now.isBefore(noon) ? noon : noon.plusDays(1);
		long delay = Math.max(MIN_DELAY_MS, Duration.between(now, next).toMillis());
		running.schedule(StatsCollector::tick, delay, TimeUnit.MILLISECONDS);
	}

	private static boolean collect() {
		MinecraftServer current = server;
		if (current == null) {
			return false;
		}
		ZkstatsConfig config = ZkstatsConfig.get();
		CompletableFuture<SnapshotSource> source = new CompletableFuture<>();
		current.execute(() -> {
			try {
				Path statsDir = current.getWorldPath(LevelResource.PLAYER_STATS_DIR);
				String factions = NomosikiBridge.snapshot(current);
				source.complete(new SnapshotSource(statsDir, factions));
			} catch (Throwable e) {
				source.completeExceptionally(e);
			}
		});

		SnapshotSource snap;
		try {
			snap = source.get(30, TimeUnit.SECONDS);
		} catch (Exception e) {
			Zkstats.LOGGER.warn("Stats snapshot failed");
			return false;
		}

		List<PlayerStat> players;
		try {
			players = VanillaStatsReader.read(snap.statsDir());
		} catch (Exception e) {
			Zkstats.LOGGER.warn("Failed to read the stats directory");
			return false;
		}

		if (players.isEmpty() && snap.factionsJson() == null) {
			Zkstats.LOGGER.info("No player stats and no Nomosiki snapshot; nothing to upload");
			return true;
		}

		if (!config.isReady()) {
			Zkstats.LOGGER.warn("Stats upload skipped: apiUrl or apiKey is empty");
			return false;
		}

		for (int offset = 0; offset < players.size(); offset += StatsUploadClient.BATCH_SIZE) {
			int end = Math.min(players.size(), offset + StatsUploadClient.BATCH_SIZE);
			if (!StatsUploadClient.postPlayers(players.subList(offset, end))) {
				return false;
			}
		}
		if (snap.factionsJson() != null && !StatsUploadClient.postFactions(snap.factionsJson())) {
			return false;
		}
		Zkstats.LOGGER.info("Uploaded stats for {} players", players.size());
		return true;
	}

	private record SnapshotSource(Path statsDir, String factionsJson) {
	}
}
