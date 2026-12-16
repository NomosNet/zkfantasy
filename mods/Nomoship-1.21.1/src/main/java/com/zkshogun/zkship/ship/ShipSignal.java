package com.zkshogun.zkship.ship;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ShipSignal {
	public static final int DUST_LIMIT = 15;

	private ShipSignal() {
	}

	public static boolean powered(ShipBlockStorage storage, BlockPos gun) {
		for (Direction direction : Direction.values()) {
			BlockPos neighbor = gun.relative(direction);
			BlockState state = storage.stateAt(neighbor);
			if (state == null) {
				continue;
			}
			if (emits(state, neighbor, gun)) {
				return true;
			}
			if (state.is(Blocks.REDSTONE_WIRE) && dustReachesSource(storage, neighbor)) {
				return true;
			}
		}
		return false;
	}

	private static boolean dustReachesSource(ShipBlockStorage storage, BlockPos start) {
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		Map<BlockPos, Integer> distance = new HashMap<>();
		queue.add(start);
		distance.put(start.immutable(), 1);
		while (!queue.isEmpty()) {
			BlockPos pos = queue.removeFirst();
			int steps = distance.get(pos);
			if (steps > DUST_LIMIT) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				BlockPos neighbor = pos.relative(direction);
				BlockState state = storage.stateAt(neighbor);
				if (state == null) {
					continue;
				}
				if (emits(state, neighbor, pos)) {
					return true;
				}
				if (steps < DUST_LIMIT && state.is(Blocks.REDSTONE_WIRE) && !distance.containsKey(neighbor)) {
					distance.put(neighbor.immutable(), steps + 1);
					queue.add(neighbor.immutable());
				}
			}
		}
		return false;
	}

	private static boolean emits(BlockState state, BlockPos from, BlockPos toward) {
		if (state.is(Blocks.REDSTONE_BLOCK)) {
			return true;
		}
		if (state.getBlock() instanceof LeverBlock || state.getBlock() instanceof ButtonBlock) {
			return state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED);
		}
		if (!(state.getBlock() instanceof RedstoneTorchBlock)) {
			return false;
		}
		if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
			return false;
		}
		return !attached(state, from).equals(toward);
	}

	private static BlockPos attached(BlockState state, BlockPos pos) {
		if (state.getBlock() instanceof RedstoneWallTorchBlock) {
			return pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite());
		}
		return pos.below();
	}
}
