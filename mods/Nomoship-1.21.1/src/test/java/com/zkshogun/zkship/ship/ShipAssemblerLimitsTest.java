package com.zkshogun.zkship.ship;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipAssemblerLimitsTest {
	@Test
	void acceptsCountAndSpansOnTheLimit() {
		assertFalse(ShipAssembler.exceedsLimits(ShipAssembler.MAX_BLOCKS, ShipAssembler.MAX_HORIZONTAL, ShipAssembler.MAX_VERTICAL, ShipAssembler.MAX_HORIZONTAL));
		assertFalse(ShipAssembler.exceedsLimits(20480, 144, 96, 144));
	}

	@Test
	void rejectsOneBlockOrOneCellOverTheLimit() {
		assertTrue(ShipAssembler.exceedsLimits(20481, 144, 96, 144));
		assertTrue(ShipAssembler.exceedsLimits(1, 145, 1, 1));
		assertTrue(ShipAssembler.exceedsLimits(1, 1, 1, 145));
		assertFalse(ShipAssembler.exceedsLimits(1, 1, 96, 1));
		assertTrue(ShipAssembler.exceedsLimits(1, 1, 97, 1));
	}
}
