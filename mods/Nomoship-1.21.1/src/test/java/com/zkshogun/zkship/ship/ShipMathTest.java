package com.zkshogun.zkship.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipMathTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void rotateAndInverseRestoreVector() {
		Vec3 original = new Vec3(1.0, 2.0, 3.0);
		Vec3 rotated = ShipMath.rotate(original, 90.0F);
		Vec3 restored = ShipMath.inverse(rotated, 90.0F);
		assertEquals(original.x, restored.x, 1.0E-6);
		assertEquals(original.y, restored.y, 1.0E-6);
		assertEquals(original.z, restored.z, 1.0E-6);
		assertEquals(-3.0, rotated.x, 1.0E-6);
		assertEquals(2.0, rotated.y, 1.0E-6);
		assertEquals(1.0, rotated.z, 1.0E-6);
	}

	@Test
	void rotationMatrixMatchesRotate() {
		Vec3 local = new Vec3(1.0, 2.0, 3.0);
		for (float yaw : new float[] {0.0F, 90.0F, -90.0F, 37.0F, 180.0F}) {
			Vec3 rotated = ShipMath.rotate(local, yaw);
			Vector3f rendered = new Vector3f();
			ShipMath.rotationMatrix(yaw).transformPosition((float) local.x, (float) local.y, (float) local.z, rendered);
			assertEquals(rotated.x, rendered.x(), 1.0E-3);
			assertEquals(rotated.y, rendered.y(), 1.0E-3);
			assertEquals(rotated.z, rendered.z(), 1.0E-3);
		}
	}

	@Test
	void yawQuartersWrapsToFourTurns() {
		assertEquals(0, ShipMath.yawQuarters(0.0F));
		assertEquals(1, ShipMath.yawQuarters(90.0F));
		assertEquals(3, ShipMath.yawQuarters(-90.0F));
		assertEquals(0, ShipMath.yawQuarters(360.0F));
	}

	@Test
	void rotateBlockFourTimesReturnsStart() {
		BlockPos start = new BlockPos(1, 2, 3);
		assertEquals(new BlockPos(-3, 2, 1), ShipMath.rotateBlock(start, 1));
		BlockPos turned = start;
		for (int i = 0; i < 4; i++) {
			turned = ShipMath.rotateBlock(turned, 1);
		}
		assertEquals(start, turned);
	}

	@Test
	void rotateStateTurnsFacingAxisAndRotation() {
		BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
		assertEquals(Direction.SOUTH, ShipMath.rotateState(stairs, 1).getValue(BlockStateProperties.HORIZONTAL_FACING));

		BlockState log = Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
		assertEquals(Direction.Axis.Z, ShipMath.rotateState(log, 1).getValue(BlockStateProperties.AXIS));
		assertEquals(Direction.Axis.X, ShipMath.rotateState(log, 2).getValue(BlockStateProperties.AXIS));

		BlockState sign = Blocks.OAK_SIGN.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 1);
		assertEquals(5, ShipMath.rotateState(sign, 1).getValue(BlockStateProperties.ROTATION_16));
	}

	@Test
	void rotateStateTurnsFenceSidesAndRails() {
		BlockState fence = Blocks.OAK_FENCE.defaultBlockState()
				.setValue(BlockStateProperties.NORTH, true)
				.setValue(BlockStateProperties.EAST, false)
				.setValue(BlockStateProperties.SOUTH, false)
				.setValue(BlockStateProperties.WEST, false);
		BlockState turned = ShipMath.rotateState(fence, 1);
		assertTrue(turned.getValue(BlockStateProperties.EAST));
		assertFalse(turned.getValue(BlockStateProperties.NORTH));

		BlockState wall = Blocks.COBBLESTONE_WALL.defaultBlockState()
				.setValue(BlockStateProperties.NORTH_WALL, WallSide.LOW);
		assertEquals(WallSide.LOW, ShipMath.rotateState(wall, 1).getValue(BlockStateProperties.EAST_WALL));
		assertEquals(WallSide.NONE, ShipMath.rotateState(wall, 1).getValue(BlockStateProperties.NORTH_WALL));

		BlockState rail = Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, RailShape.ASCENDING_EAST);
		assertEquals(RailShape.ASCENDING_SOUTH, ShipMath.rotateState(rail, 1).getValue(BlockStateProperties.RAIL_SHAPE));
		BlockState corner = Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, RailShape.SOUTH_EAST);
		assertEquals(RailShape.SOUTH_WEST, ShipMath.rotateState(corner, 1).getValue(BlockStateProperties.RAIL_SHAPE));

		BlockState powered = Blocks.POWERED_RAIL.defaultBlockState()
				.setValue(BlockStateProperties.RAIL_SHAPE_STRAIGHT, RailShape.ASCENDING_NORTH);
		assertEquals(RailShape.ASCENDING_EAST, ShipMath.rotateState(powered, 1).getValue(BlockStateProperties.RAIL_SHAPE_STRAIGHT));
	}

	@Test
	void rotateStateKeepsDoorHinge() {
		BlockState door = Blocks.OAK_DOOR.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
				.setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.LEFT);
		BlockState turned = ShipMath.rotateState(door, 1);
		assertEquals(Direction.SOUTH, turned.getValue(BlockStateProperties.HORIZONTAL_FACING));
		assertEquals(DoorHingeSide.LEFT, turned.getValue(BlockStateProperties.DOOR_HINGE));
	}

	@Test
	void rotateStateFourTimesReturnsStart() {
		BlockState fence = Blocks.OAK_FENCE.defaultBlockState()
				.setValue(BlockStateProperties.NORTH, true)
				.setValue(BlockStateProperties.EAST, true);
		BlockState rail = Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE, RailShape.ASCENDING_EAST);
		BlockState turnedFence = fence;
		BlockState turnedRail = rail;
		for (int i = 0; i < 4; i++) {
			turnedFence = ShipMath.rotateState(turnedFence, 1);
			turnedRail = ShipMath.rotateState(turnedRail, 1);
		}
		assertEquals(fence, turnedFence);
		assertEquals(rail, turnedRail);
	}

	@Test
	void rotationFaithfulRejectsOrientation() {
		assertTrue(ShipMath.rotationFaithful(Blocks.OAK_FENCE.defaultBlockState()));
		assertTrue(ShipMath.rotationFaithful(Blocks.OAK_DOOR.defaultBlockState()));
		assertTrue(ShipMath.rotationFaithful(Blocks.OAK_STAIRS.defaultBlockState()));
		assertFalse(ShipMath.rotationFaithful(Blocks.CRAFTER.defaultBlockState()));
	}
}
