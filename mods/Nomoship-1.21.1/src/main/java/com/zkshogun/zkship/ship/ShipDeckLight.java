package com.zkshogun.zkship.ship;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block light carried by the hull. Opaque blocks and tinted glass stop the flood.
 * An opaque cell's vertices take the brightest open neighbor.
 */
public final class ShipDeckLight {
	private static final ShipDeckLight EMPTY = new ShipDeckLight(null, Map.of());

	private final ShipBlockStorage storage;
	private final Map<BlockPos, Integer> reached;

	private ShipDeckLight(ShipBlockStorage storage, Map<BlockPos, Integer> reached) {
		this.storage = storage;
		this.reached = reached;
	}

	public static ShipDeckLight empty() {
		return EMPTY;
	}

	public static ShipDeckLight bake(ShipBlockStorage storage) {
		Map<BlockPos, Integer> reached = new HashMap<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		for (ShipBlockStorage.Entry entry : storage.entries()) {
			int emission = entry.state().getLightEmission();
			if (emission > 0) {
				offer(queue, reached, entry.local(), emission);
			}
		}
		while (!queue.isEmpty()) {
			BlockPos pos = queue.removeFirst();
			int level = reached.getOrDefault(pos, 0);
			if (level <= 1) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				BlockState state = storage.stateAt(next);
				if (state != null && blocksLight(state)) {
					continue;
				}
				offer(queue, reached, next, level - 1);
			}
		}
		return new ShipDeckLight(storage, reached);
	}

	public int blockLight(BlockPos pos) {
		Integer direct = reached.get(pos);
		if (direct != null) {
			return direct;
		}
		if (storage == null) {
			return 0;
		}
		BlockState state = storage.stateAt(pos);
		if (state == null || !blocksLight(state)) {
			return 0;
		}
		int max = 0;
		for (Direction direction : Direction.values()) {
			max = Math.max(max, reached.getOrDefault(pos.relative(direction), 0));
		}
		return max;
	}

	private static boolean blocksLight(BlockState state) {
		return state.canOcclude() || state.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 15;
	}

	private static void offer(ArrayDeque<BlockPos> queue, Map<BlockPos, Integer> reached, BlockPos pos, int level) {
		if (level <= 0) {
			return;
		}
		BlockPos key = pos.immutable();
		if (reached.getOrDefault(key, 0) >= level) {
			return;
		}
		reached.put(key, level);
		queue.add(key);
	}
}
