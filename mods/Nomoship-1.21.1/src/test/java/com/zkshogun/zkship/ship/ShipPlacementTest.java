package com.zkshogun.zkship.ship;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipPlacementTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void placedStateUsesAxisSlabAndWaterlogged() {
		assertEquals(
				Direction.Axis.Y,
				ShipPlacement.placedState(
						Blocks.OAK_LOG,
						ItemStack.EMPTY,
						Direction.UP,
						0.0F,
						Vec3.ZERO,
						BlockPos.ZERO,
						BlockPos.ZERO.above(),
						new ShipBlockStorage()).getValue(BlockStateProperties.AXIS));

		assertEquals(
				SlabType.BOTTOM,
				ShipPlacement.placedState(
						Blocks.OAK_SLAB,
						ItemStack.EMPTY,
						Direction.UP,
						0.0F,
						Vec3.ZERO,
						BlockPos.ZERO,
						BlockPos.ZERO.above(),
						new ShipBlockStorage()).getValue(BlockStateProperties.SLAB_TYPE));
		assertEquals(
				SlabType.TOP,
				ShipPlacement.placedState(
						Blocks.OAK_SLAB,
						ItemStack.EMPTY,
						Direction.NORTH,
						0.0F,
						new Vec3(0.0, 0.8, 0.0),
						BlockPos.ZERO,
						BlockPos.ZERO.north(),
						new ShipBlockStorage()).getValue(BlockStateProperties.SLAB_TYPE));

		ItemStack waterlogged = new ItemStack(Blocks.OAK_SLAB);
		waterlogged.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("waterlogged", "true")));
		assertTrue(ShipPlacement.placedState(
				Blocks.OAK_SLAB,
				waterlogged,
				Direction.UP,
				0.0F,
				Vec3.ZERO,
				BlockPos.ZERO,
				BlockPos.ZERO.above(),
				new ShipBlockStorage()).getValue(BlockStateProperties.WATERLOGGED));
	}

	@Test
	void placedStateShapesStairsAndAttachesLever() {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(
				new BlockPos(0, 0, 1),
				Blocks.OAK_STAIRS.defaultBlockState()
						.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
						.setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.BOTTOM),
				null);
		assertEquals(
				StairsShape.INNER_LEFT,
				ShipPlacement.placedState(
						Blocks.OAK_STAIRS,
						ItemStack.EMPTY,
						Direction.UP,
						0.0F,
						Vec3.ZERO,
						new BlockPos(0, -1, 0),
						BlockPos.ZERO,
						storage).getValue(BlockStateProperties.STAIRS_SHAPE));

		assertEquals(
				AttachFace.WALL,
				ShipPlacement.placedState(
						Blocks.LEVER,
						ItemStack.EMPTY,
						Direction.NORTH,
						0.0F,
						Vec3.ZERO,
						BlockPos.ZERO,
						BlockPos.ZERO.north(),
						new ShipBlockStorage()).getValue(BlockStateProperties.ATTACH_FACE));
		assertEquals(
				Direction.NORTH,
				ShipPlacement.placedState(
						Blocks.LEVER,
						ItemStack.EMPTY,
						Direction.NORTH,
						0.0F,
						Vec3.ZERO,
						BlockPos.ZERO,
						BlockPos.ZERO.north(),
						new ShipBlockStorage()).getValue(BlockStateProperties.HORIZONTAL_FACING));
	}

	@Test
	void placedTorchStandsOnWallAndLanternHangs() {
		ShipBlockStorage storage = new ShipBlockStorage();
		BlockState wall = ShipPlacement.placedState(
				Blocks.TORCH,
				ItemStack.EMPTY,
				Direction.NORTH,
				0.0F,
				Vec3.ZERO,
				BlockPos.ZERO,
				BlockPos.ZERO.north(),
				storage);
		assertEquals(Blocks.WALL_TORCH, wall.getBlock());
		assertEquals(Direction.NORTH, wall.getValue(BlockStateProperties.HORIZONTAL_FACING));

		BlockState soul = ShipPlacement.placedState(
				Blocks.SOUL_TORCH,
				ItemStack.EMPTY,
				Direction.EAST,
				0.0F,
				Vec3.ZERO,
				BlockPos.ZERO,
				BlockPos.ZERO.east(),
				storage);
		assertEquals(Blocks.SOUL_WALL_TORCH, soul.getBlock());
		assertEquals(Direction.EAST, soul.getValue(BlockStateProperties.HORIZONTAL_FACING));

		assertEquals(
				Blocks.TORCH,
				ShipPlacement.placedState(
						Blocks.TORCH,
						ItemStack.EMPTY,
						Direction.UP,
						0.0F,
						Vec3.ZERO,
						BlockPos.ZERO,
						BlockPos.ZERO.above(),
						storage).getBlock());
		assertNull(ShipPlacement.placedState(
				Blocks.TORCH,
				ItemStack.EMPTY,
				Direction.DOWN,
				0.0F,
				Vec3.ZERO,
				BlockPos.ZERO,
				BlockPos.ZERO.below(),
				storage));

		assertTrue(ShipPlacement.placedState(
				Blocks.LANTERN,
				ItemStack.EMPTY,
				Direction.DOWN,
				0.0F,
				Vec3.ZERO,
				BlockPos.ZERO,
				BlockPos.ZERO.below(),
				storage).getValue(BlockStateProperties.HANGING));
		assertEquals(
				false,
				ShipPlacement.placedState(
						Blocks.SOUL_LANTERN,
						ItemStack.EMPTY,
						Direction.UP,
						0.0F,
						Vec3.ZERO,
						BlockPos.ZERO,
						BlockPos.ZERO.above(),
						storage).getValue(BlockStateProperties.HANGING));
	}
}
