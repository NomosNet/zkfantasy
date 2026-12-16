package com.zkshogun.zkship.ship;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipMiningTest {
	@Test
	void handOnOakAdvancesSlowly() {
		assertEquals(0.005F, ShipMining.progressPerTick(2.0F, 1.0F, false), 1.0E-6F);
	}

	@Test
	void correctToolUsesThirtyDivisor() {
		assertEquals(1.0F / 30.0F, ShipMining.progressPerTick(2.0F, 2.0F, true), 1.0E-6F);
	}

	@Test
	void negativeHardnessDoesNotBreak() {
		assertEquals(0.0F, ShipMining.progressPerTick(-1.0F, 8.0F, true), 0.0F);
	}

	@Test
	void zeroHardnessBreaksImmediately() {
		assertEquals(1.0F, ShipMining.progressPerTick(0.0F, 1.0F, false), 0.0F);
	}

	@Test
	void crackStageCoversTenFrames() {
		assertEquals(-1, ShipMining.crackStage(0.0F));
		assertEquals(0, ShipMining.crackStage(0.05F));
		assertEquals(9, ShipMining.crackStage(0.95F));
		assertEquals(9, ShipMining.crackStage(1.0F));
	}
}
