package com.zkshogun.zkship.ship;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipBuoyancyTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void bottomCellsSkipBlocksThatHaveSupport() {
		ShipBlockStorage storage = new ShipBlockStorage();
		BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
		storage.put(new BlockPos(0, 0, 0), planks, null);
		storage.put(new BlockPos(1, 0, 0), planks, null);
		storage.put(new BlockPos(2, 0, 0), planks, null);
		assertEquals(3, ShipBuoyancy.bottomCells(storage).size());

		storage.put(new BlockPos(1, 1, 0), planks, null);
		List<BlockPos> bottom = ShipBuoyancy.bottomCells(storage);
		assertEquals(3, bottom.size());
		assertEquals(0, ShipBuoyancy.keelLocalY(bottom));
		for (BlockPos cell : bottom) {
			assertEquals(0, cell.getY());
		}
	}

	@Test
	void lightHullAtFullSupportSitsShallow() {
		ShipBuoyancy.Draft draft = ShipBuoyancy.draft(20, 1, 1.0);
		assertTrue(draft.afloat());
		assertEquals(0.2 + (1.0 / 30.0) * 2.3, draft.depth(), 1.0E-9);
		assertEquals(0.18, draft.spring(), 1.0E-9);
		assertEquals(63.0 - draft.depth() + 1.0, ShipBuoyancy.targetY(63.0, draft.depth(), -1), 1.0E-9);
	}

	@Test
	void halfSupportSitsDeeperThanFullSupport() {
		ShipBuoyancy.Draft full = ShipBuoyancy.draft(20, 1, 1.0);
		ShipBuoyancy.Draft half = ShipBuoyancy.draft(20, 1, 0.5);
		assertTrue(half.afloat());
		assertEquals(0.2 + (1.0 / 15.0) * 2.3, half.depth(), 1.0E-9);
		assertTrue(half.depth() > full.depth());
		assertEquals(0.18 * 0.7, half.spring(), 1.0E-9);
	}

	@Test
	void partialSupportSinksHullThatWouldFloat() {
		ShipBuoyancy.Draft full = ShipBuoyancy.draft(20, 20, 1.0);
		assertTrue(full.afloat());
		assertEquals(0.2 + (1.0 - 10.0 / 30.0) * 2.3, full.depth(), 1.0E-9);
		assertFalse(ShipBuoyancy.draft(20, 20, 0.5).afloat());
	}

	@Test
	void overloadedHullSinksOnFullSupport() {
		assertFalse(ShipBuoyancy.draft(20, 30, 1.0).afloat());
		assertFalse(ShipBuoyancy.draft(10, 0, 0.0).afloat());
	}

	@Test
	void waterFarBelowKeelDoesNotCount() {
		assertFalse(ShipBuoyancy.keelTouchesWater(64.0, 52.0));
		assertFalse(ShipBuoyancy.countsAsWet(64.0, 52.0, false));
	}

	@Test
	void waterWithinBandAboveKeelCounts() {
		assertTrue(ShipBuoyancy.keelTouchesWater(64.0, 64.35));
		assertTrue(ShipBuoyancy.keelTouchesWater(64.0, 64.0));
		assertFalse(ShipBuoyancy.keelTouchesWater(64.36, 64.0));
	}

	@Test
	void keelInsideWaterStaysWetBelowTouchBand() {
		assertFalse(ShipBuoyancy.keelTouchesWater(64.0, 66.0));
		assertTrue(ShipBuoyancy.countsAsWet(64.0, 66.0, true));
	}
}
