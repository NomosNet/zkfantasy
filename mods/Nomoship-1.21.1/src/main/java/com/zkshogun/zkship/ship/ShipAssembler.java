package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.registry.ModBlocks;
import com.zkshogun.zkship.registry.ModTags;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ShipAssembler {
	public static final int MAX_BLOCKS = 20480;
	public static final int MAX_HORIZONTAL = 144;
	public static final int MAX_VERTICAL = 96;

	private ShipAssembler() {
	}

	public static boolean tryAssemble(ServerLevel level, BlockPos helmPos, Player player) {
		BlockState helmState = level.getBlockState(helmPos);
		if (!helmState.is(ModBlocks.HELM)) {
			return false;
		}

		List<BlockPos> captured = new ArrayList<>();
		Set<BlockPos> visited = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(helmPos);
		int minX = helmPos.getX();
		int minY = helmPos.getY();
		int minZ = helmPos.getZ();
		int maxX = minX;
		int maxY = minY;
		int maxZ = minZ;
		boolean skipped = false;

		while (!queue.isEmpty()) {
			BlockPos pos = queue.removeFirst();
			if (!visited.add(pos)) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || state.getBlock() instanceof LiquidBlock) {
				continue;
			}
			if (!isHull(state)) {
				skipped = true;
				continue;
			}
			minX = Math.min(minX, pos.getX());
			minY = Math.min(minY, pos.getY());
			minZ = Math.min(minZ, pos.getZ());
			maxX = Math.max(maxX, pos.getX());
			maxY = Math.max(maxY, pos.getY());
			maxZ = Math.max(maxZ, pos.getZ());
			if (exceedsLimits(captured.size() + 1, maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1)) {
				player.displayClientMessage(Component.translatable("message.zk-ship.ship_too_big"), true);
				return false;
			}
			captured.add(pos);
			for (Direction direction : Direction.values()) {
				queue.add(pos.relative(direction));
			}
		}

		if (captured.isEmpty()) {
			return false;
		}

		ShipEntity ship = new ShipEntity(com.zkshogun.zkship.registry.ModEntities.SHIP, level);
		ship.setPos(helmPos.getX() + 0.5, helmPos.getY(), helmPos.getZ() + 0.5);
		float yaw = helmState.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
		ship.setYRot(yaw);
		ship.setYHeadRot(yaw);
		int toLocal = ShipMath.yawQuarters(-yaw);
		List<LivingEntity> cushionRiders = new ArrayList<>();
		List<BlockPos> cushionLocals = new ArrayList<>();
		for (BlockPos pos : captured) {
			if (!(level.getBlockState(pos).getBlock() instanceof CushionBlock)) {
				continue;
			}
			BlockPos local = ShipMath.rotateBlock(pos.subtract(helmPos), toLocal);
			for (LivingEntity rider : CushionSeat.ridersAt(level, pos)) {
				cushionRiders.add(rider);
				cushionLocals.add(local);
			}
		}

		List<CompoundTag> tags = new ArrayList<>(captured.size());
		List<BlockState> states = new ArrayList<>(captured.size());
		for (BlockPos pos : captured) {
			BlockEntity blockEntity = level.getBlockEntity(pos);
			tags.add(blockEntity == null ? null : blockEntity.saveWithId(level.registryAccess()));
			states.add(level.getBlockState(pos));
		}
		for (BlockPos pos : captured) {
			level.removeBlockEntity(pos);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		for (int i = 0; i < captured.size(); i++) {
			BlockPos local = ShipMath.rotateBlock(captured.get(i).subtract(helmPos), toLocal);
			ship.storage().put(local, ShipMath.rotateState(states.get(i), toLocal), tags.get(i));
		}
		ShipLamps.refresh(ship.storage());
		ship.refreshHull();
		ship.storage().discardPendingSync();
		level.addFreshEntity(ship);
		for (int i = 0; i < cushionRiders.size(); i++) {
			LivingEntity rider = cushionRiders.get(i);
			if (rider.isAlive() && !rider.isRemoved() && !rider.isPassenger()) {
				ship.mountCushion(rider, cushionLocals.get(i));
			}
		}
		ship.syncBlocks();
		String message = skipped ? "message.zk-ship.hull_partial" : "message.zk-ship.ship_assembled";
		player.displayClientMessage(Component.translatable(message), true);
		return true;
	}

	public static boolean exceedsLimits(int blockCount, int spanX, int spanY, int spanZ) {
		return blockCount > MAX_BLOCKS
				|| spanX > MAX_HORIZONTAL
				|| spanZ > MAX_HORIZONTAL
				|| spanY > MAX_VERTICAL;
	}

	static boolean isHull(BlockState state) {
		return state.is(ModTags.HULL);
	}
}
