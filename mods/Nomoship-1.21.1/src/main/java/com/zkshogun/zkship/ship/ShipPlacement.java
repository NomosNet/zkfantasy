package com.zkshogun.zkship.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.Vec3;

public final class ShipPlacement {
	private ShipPlacement() {
	}

	public static BlockState placedState(
			Block block,
			ItemStack stack,
			Direction face,
			float localYaw,
			Vec3 localHit,
			BlockPos clicked,
			BlockPos target,
			ShipBlockStorage storage) {
		BlockState state = block.defaultBlockState();
		if (stack != null && !stack.isEmpty()) {
			BlockItemStateProperties properties = stack.get(DataComponents.BLOCK_STATE);
			if (properties != null) {
				state = properties.apply(state);
			}
		}
		BlockState torch = torchState(block, state, face);
		if (torch != state) {
			return torch;
		}
		Direction look = Direction.fromYRot(localYaw);
		Direction towardPlayer = look.getOpposite();
		if (state.hasProperty(BlockStateProperties.AXIS)) {
			state = state.setValue(BlockStateProperties.AXIS, face.getAxis());
		}
		if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
			state = state.setValue(BlockStateProperties.SLAB_TYPE, slabType(face, localHit, clicked));
		}
		if (state.hasProperty(BlockStateProperties.HALF)) {
			state = state.setValue(BlockStateProperties.HALF, half(face, localHit, clicked));
		}
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			Direction facing = block instanceof BedBlock ? look : towardPlayer;
			state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
		}
		if (state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
			state = attach(state, face, towardPlayer);
		}
		if (block instanceof StairBlock && state.hasProperty(BlockStateProperties.STAIRS_SHAPE)) {
			state = state.setValue(BlockStateProperties.STAIRS_SHAPE, stairsShape(state, storage, target));
		}
		if (block instanceof LanternBlock && state.hasProperty(BlockStateProperties.HANGING)) {
			state = state.setValue(BlockStateProperties.HANGING, face == Direction.DOWN);
		}
		return state;
	}

	private static BlockState torchState(Block block, BlockState floor, Direction face) {
		Block wall = wallTorch(block);
		if (wall == null) {
			return floor;
		}
		if (face == Direction.DOWN) {
			return null;
		}
		if (face == Direction.UP) {
			return floor;
		}
		return wall.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face);
	}

	private static Block wallTorch(Block floor) {
		if (floor == Blocks.TORCH) {
			return Blocks.WALL_TORCH;
		}
		if (floor == Blocks.SOUL_TORCH) {
			return Blocks.SOUL_WALL_TORCH;
		}
		return null;
	}

	private static SlabType slabType(Direction face, Vec3 localHit, BlockPos clicked) {
		if (face == Direction.UP) {
			return SlabType.BOTTOM;
		}
		if (face == Direction.DOWN) {
			return SlabType.TOP;
		}
		return clickHeight(localHit, clicked) > 0.5 ? SlabType.TOP : SlabType.BOTTOM;
	}

	private static Half half(Direction face, Vec3 localHit, BlockPos clicked) {
		if (face == Direction.UP) {
			return Half.BOTTOM;
		}
		if (face == Direction.DOWN) {
			return Half.TOP;
		}
		return clickHeight(localHit, clicked) > 0.5 ? Half.TOP : Half.BOTTOM;
	}

	private static double clickHeight(Vec3 localHit, BlockPos clicked) {
		return localHit.y - clicked.getY();
	}

	private static BlockState attach(BlockState state, Direction face, Direction towardPlayer) {
		if (face.getAxis() == Direction.Axis.Y) {
			AttachFace attach = face == Direction.UP ? AttachFace.FLOOR : AttachFace.CEILING;
			state = state.setValue(BlockStateProperties.ATTACH_FACE, attach);
			if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
				state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, towardPlayer);
			}
			return state;
		}
		state = state.setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL);
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, face);
		}
		return state;
	}

	private static StairsShape stairsShape(BlockState state, ShipBlockStorage storage, BlockPos pos) {
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		BlockState behind = storage.stateAt(pos.relative(facing));
		if (behind != null && sameStairs(state, behind)) {
			Direction behindFacing = behind.getValue(BlockStateProperties.HORIZONTAL_FACING);
			if (behindFacing.getAxis() != facing.getAxis() && canTakeShape(state, storage, pos, behindFacing.getOpposite())) {
				if (behindFacing == facing.getCounterClockWise()) {
					return StairsShape.OUTER_LEFT;
				}
				return StairsShape.OUTER_RIGHT;
			}
		}
		BlockState front = storage.stateAt(pos.relative(facing.getOpposite()));
		if (front != null && sameStairs(state, front)) {
			Direction frontFacing = front.getValue(BlockStateProperties.HORIZONTAL_FACING);
			if (frontFacing.getAxis() != facing.getAxis() && canTakeShape(state, storage, pos, frontFacing)) {
				if (frontFacing == facing.getCounterClockWise()) {
					return StairsShape.INNER_LEFT;
				}
				return StairsShape.INNER_RIGHT;
			}
		}
		return StairsShape.STRAIGHT;
	}

	private static boolean sameStairs(BlockState placed, BlockState other) {
		return other.getBlock() instanceof StairBlock
				&& other.getValue(BlockStateProperties.HALF) == placed.getValue(BlockStateProperties.HALF);
	}

	private static boolean canTakeShape(BlockState state, ShipBlockStorage storage, BlockPos pos, Direction side) {
		BlockState other = storage.stateAt(pos.relative(side));
		if (other == null || !(other.getBlock() instanceof StairBlock)) {
			return true;
		}
		return other.getValue(BlockStateProperties.HORIZONTAL_FACING) != state.getValue(BlockStateProperties.HORIZONTAL_FACING)
				|| other.getValue(BlockStateProperties.HALF) != state.getValue(BlockStateProperties.HALF);
	}
}
