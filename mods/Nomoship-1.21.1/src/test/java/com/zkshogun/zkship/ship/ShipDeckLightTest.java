package com.zkshogun.zkship.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipDeckLightTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void lightFallsOffByOnePerStep() {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(BlockPos.ZERO, Blocks.TORCH.defaultBlockState(), null);
		int emission = Blocks.TORCH.defaultBlockState().getLightEmission();
		ShipDeckLight light = ShipDeckLight.bake(storage);
		assertEquals(emission, light.blockLight(BlockPos.ZERO));
		assertEquals(emission - 3, light.blockLight(new BlockPos(0, 0, 3)));
	}

	@Test
	void plankAndTintedGlassCutLightWhileClearAndStainedPass() {
		int emission = Blocks.TORCH.defaultBlockState().getLightEmission();
		assertEquals(emission - 4, beyond(Blocks.OAK_PLANKS.defaultBlockState()));
		assertEquals(emission - 4, beyond(Blocks.TINTED_GLASS.defaultBlockState()));
		assertEquals(emission - 2, beyond(Blocks.GLASS.defaultBlockState()));
		assertEquals(emission - 2, beyond(Blocks.RED_STAINED_GLASS.defaultBlockState()));
	}

	@Test
	void poweredLeverLightsLamp() {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(BlockPos.ZERO, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.POWERED, true), null);
		BlockPos lamp = new BlockPos(1, 0, 0);
		storage.put(lamp, Blocks.REDSTONE_LAMP.defaultBlockState(), null);
		ShipLamps.refresh(storage);
		assertTrue(storage.stateAt(lamp).getValue(BlockStateProperties.LIT));

		ShipBlockStorage.Entry lever = storage.entryAt(BlockPos.ZERO);
		lever.setState(lever.state().setValue(BlockStateProperties.POWERED, false));
		ShipLamps.refresh(storage);
		assertFalse(storage.stateAt(lamp).getValue(BlockStateProperties.LIT));
	}

	private static int beyond(BlockState obstacle) {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(BlockPos.ZERO, Blocks.TORCH.defaultBlockState(), null);
		storage.put(new BlockPos(0, 0, 1), obstacle, null);
		return ShipDeckLight.bake(storage).blockLight(new BlockPos(0, 0, 2));
	}
}
