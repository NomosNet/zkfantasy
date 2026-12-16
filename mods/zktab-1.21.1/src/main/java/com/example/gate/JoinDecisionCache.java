package com.example.gate;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

public final class JoinDecisionCache {
	private final ConcurrentHashMap<UUID, Entry> entries = new ConcurrentHashMap<>();

	@Nullable
	public JoinDecision get(UUID uuid) {
		Entry entry = entries.get(uuid);
		if (entry == null) {
			return null;
		}
		if (System.nanoTime() - entry.expiresAtNanos >= 0) {
			entries.remove(uuid, entry);
			return null;
		}
		return new JoinDecision(entry.decision.allow(), entry.decision.status(), entry.decision.message(), true);
	}

	public void put(UUID uuid, JoinDecision decision, Duration ttl) {
		if (ttl.isZero() || ttl.isNegative()) {
			return;
		}
		entries.put(uuid, new Entry(decision, System.nanoTime() + ttl.toNanos()));
	}

	private record Entry(JoinDecision decision, long expiresAtNanos) {
	}
}
