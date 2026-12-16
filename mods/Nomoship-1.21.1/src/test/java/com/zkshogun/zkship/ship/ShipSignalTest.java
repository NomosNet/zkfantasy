package com.zkshogun.zkship.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipSignalTest {
	private static final BlockPos GUN = BlockPos.ZERO;

	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void directSourcesPowerTheGun() {
		assertTrue(powered(Blocks.REDSTONE_BLOCK.defaultBlockState()));
		assertTrue(powered(Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.POWERED, true)));
		assertTrue(powered(Blocks.OAK_BUTTON.defaultBlockState().setValue(BlockStateProperties.POWERED, true)));
		assertTrue(powered(Blocks.REDSTONE_TORCH.defaultBlockState()));
		assertFalse(powered(Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.POWERED, false)));
		assertFalse(powered(Blocks.REDSTONE_TORCH.defaultBlockState().setValue(BlockStateProperties.LIT, false)));
		assertFalse(powered(Blocks.TORCH.defaultBlockState()));
		assertFalse(ShipSignal.powered(new ShipBlockStorage(), GUN));
	}

	@Test
	void torchDoesNotPowerTheBlockItIsAttachedTo() {
		ShipBlockStorage floor = new ShipBlockStorage();
		floor.put(new BlockPos(0, 1, 0), Blocks.REDSTONE_TORCH.defaultBlockState(), null);
		assertFalse(ShipSignal.powered(floor, GUN));

		ShipBlockStorage wall = new ShipBlockStorage();
		BlockState attached = Blocks.REDSTONE_WALL_TORCH.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
		wall.put(new BlockPos(1, 0, 0), attached, null);
		assertFalse(ShipSignal.powered(wall, GUN));

		ShipBlockStorage aside = new ShipBlockStorage();
		BlockState free = Blocks.REDSTONE_WALL_TORCH.defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
		aside.put(new BlockPos(1, 0, 0), free, null);
		assertTrue(ShipSignal.powered(aside, GUN));
	}

	@Test
	void dustCarriesALeverUpToFifteenBlocks() {
		assertFalse(ShipSignal.powered(dustLine(1, false), GUN));
		assertTrue(ShipSignal.powered(dustLine(1, true), GUN));
		assertTrue(ShipSignal.powered(dustLine(ShipSignal.DUST_LIMIT, true), GUN));
		assertFalse(ShipSignal.powered(dustLine(ShipSignal.DUST_LIMIT + 1, true), GUN));
	}

	private static boolean powered(BlockState neighbor) {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(new BlockPos(1, 0, 0), neighbor, null);
		return ShipSignal.powered(storage, GUN);
	}

	private static ShipBlockStorage dustLine(int dust, boolean lever) {
		ShipBlockStorage storage = new ShipBlockStorage();
		for (int step = 1; step <= dust; step++) {
			storage.put(new BlockPos(step, 0, 0), Blocks.REDSTONE_WIRE.defaultBlockState(), null);
		}
		if (lever) {
			BlockState powered = Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.POWERED, true);
			storage.put(new BlockPos(dust + 1, 0, 0), powered, null);
		}
		return storage;
	}
}
