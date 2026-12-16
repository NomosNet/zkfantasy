package com.zkshogun.nomoscity.province;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

public final class ClaimChunks {
	public record Box(int minX, int minZ, int maxX, int maxZ) {
	}

	private ClaimChunks() {
	}

	public static long key(int chunkX, int chunkZ) {
		return (chunkX & 0xFFFFFFFFL) | ((long) chunkZ << 32);
	}

	public static int x(long key) {
		return (int) key;
	}

	public static int z(long key) {
		return (int) (key >> 32);
	}

	public static Box square(Province province) {
		int centerX = province.pos().getX();
		int centerZ = province.pos().getZ();
		int radius = province.radius();
		return new Box(centerX - radius, centerZ - radius, centerX + radius, centerZ + radius);
	}

	public static Box chunkBox(int chunkX, int chunkZ) {
		int minX = chunkX << 4;
		int minZ = chunkZ << 4;
		return new Box(minX, minZ, minX + 15, minZ + 15);
	}

	public static boolean coveredBySquare(Province province, int chunkX, int chunkZ) {
		Box square = square(province);
		Box chunk = chunkBox(chunkX, chunkZ);
		return chunk.minX >= square.minX && chunk.maxX <= square.maxX
			&& chunk.minZ >= square.minZ && chunk.maxZ <= square.maxZ;
	}

	public static boolean overlaps(Province province, int chunkX, int chunkZ) {
		if (province.hasChunk(key(chunkX, chunkZ))) {
			return true;
		}
		Box square = square(province);
		Box chunk = chunkBox(chunkX, chunkZ);
		return overlap(square.minX, square.maxX, chunk.minX, chunk.maxX) > 0
			&& overlap(square.minZ, square.maxZ, chunk.minZ, chunk.maxZ) > 0;
	}

	public static boolean touchesTerritory(Province province, int chunkX, int chunkZ) {
		Box chunk = chunkBox(chunkX, chunkZ);
		if (touches(square(province), chunk)) {
			return true;
		}
		for (long owned : province.chunks()) {
			if (touches(chunkBox(x(owned), z(owned)), chunk)) {
				return true;
			}
		}
		return false;
	}

	/** The whole chunk lies inside the square grown by {@code blocks} on each side. */
	public static boolean withinRange(Province province, int chunkX, int chunkZ, int blocks) {
		Box square = square(province);
		Box chunk = chunkBox(chunkX, chunkZ);
		return chunk.minX >= square.minX - blocks && chunk.maxX <= square.maxX + blocks
			&& chunk.minZ >= square.minZ - blocks && chunk.maxZ <= square.maxZ + blocks;
	}

	/** Every remaining bought chunk must still reach the square by shared sides. */
	public static boolean staysConnected(Province province, long removed) {
		Set<Long> remaining = new HashSet<>(province.chunks());
		remaining.remove(removed);
		if (remaining.isEmpty()) {
			return true;
		}
		Box square = square(province);
		ArrayDeque<Long> queue = new ArrayDeque<>();
		Set<Long> seen = new HashSet<>();
		for (long owned : remaining) {
			if (touches(square, chunkBox(x(owned), z(owned)))) {
				queue.add(owned);
				seen.add(owned);
			}
		}
		while (!queue.isEmpty()) {
			long owned = queue.removeFirst();
			int chunkX = x(owned);
			int chunkZ = z(owned);
			reach(remaining, seen, queue, key(chunkX + 1, chunkZ));
			reach(remaining, seen, queue, key(chunkX - 1, chunkZ));
			reach(remaining, seen, queue, key(chunkX, chunkZ + 1));
			reach(remaining, seen, queue, key(chunkX, chunkZ - 1));
		}
		return seen.size() == remaining.size();
	}

	private static void reach(Set<Long> remaining, Set<Long> seen, ArrayDeque<Long> queue, long next) {
		if (remaining.contains(next) && seen.add(next)) {
			queue.add(next);
		}
	}

	private static boolean touches(Box a, Box b) {
		int overlapX = overlap(a.minX, a.maxX, b.minX, b.maxX);
		int overlapZ = overlap(a.minZ, a.maxZ, b.minZ, b.maxZ);
		boolean besideX = a.maxX + 1 == b.minX || b.maxX + 1 == a.minX;
		boolean besideZ = a.maxZ + 1 == b.minZ || b.maxZ + 1 == a.minZ;
		return (overlapX > 0 && overlapZ > 0) || (besideX && overlapZ > 0) || (besideZ && overlapX > 0);
	}

	private static int overlap(int a0, int a1, int b0, int b1) {
		return Math.min(a1, b1) - Math.max(a0, b0) + 1;
	}

}
