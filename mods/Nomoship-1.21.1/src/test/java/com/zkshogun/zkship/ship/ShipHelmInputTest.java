package com.zkshogun.zkship.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipHelmInputTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void clampHelmKeepsUnitRange() {
		assertEquals(0.0F, ShipEntity.clampHelm(0.0F));
		assertEquals(1.0F, ShipEntity.clampHelm(1.0F));
		assertEquals(-1.0F, ShipEntity.clampHelm(-1.0F));
		assertEquals(-0.45F, ShipEntity.clampHelm(-0.45F), 1.0E-6F);
		assertEquals(1.0F, ShipEntity.clampHelm(4.0F));
		assertEquals(-1.0F, ShipEntity.clampHelm(-3.0F));
	}

	@Test
	void helmSeatStandsAftOfTheWheelWhenTheDeckIsClear() {
		ShipBlockStorage deck = new ShipBlockStorage();
		deck.put(new BlockPos(0, 0, -1), Blocks.OAK_PLANKS.defaultBlockState(), null);
		Vec3 onDeck = ShipEntity.helmSeatLocal(deck);
		assertEquals(0.0, onDeck.x, 1.0E-6);
		assertEquals(1.0, onDeck.y, 1.0E-6);
		assertEquals(-1.0, onDeck.z, 1.0E-6);

		ShipBlockStorage below = new ShipBlockStorage();
		below.put(new BlockPos(0, -1, -1), Blocks.OAK_PLANKS.defaultBlockState(), null);
		Vec3 onLower = ShipEntity.helmSeatLocal(below);
		assertEquals(0.0, onLower.y, 1.0E-6);
		assertEquals(-1.0, onLower.z, 1.0E-6);
	}

	@Test
	void helmSeatStaysOnTheWheelWithoutAClearDeck() {
		Vec3 bare = ShipEntity.helmSeatLocal(new ShipBlockStorage());
		assertEquals(0.0, bare.x, 1.0E-6);
		assertEquals(1.0, bare.y, 1.0E-6);
		assertEquals(0.0, bare.z, 1.0E-6);

		ShipBlockStorage crowded = new ShipBlockStorage();
		crowded.put(new BlockPos(0, 0, -1), Blocks.OAK_PLANKS.defaultBlockState(), null);
		crowded.put(new BlockPos(0, 1, -1), Blocks.OAK_PLANKS.defaultBlockState(), null);
		Vec3 fallback = ShipEntity.helmSeatLocal(crowded);
		assertEquals(0.0, fallback.z, 1.0E-6);
		assertEquals(1.0, fallback.y, 1.0E-6);
	}

	@Test
	void steerTowardFollowsLookAndWrapsPastZero() {
		assertEquals(5.25F, ShipMotion.steerToward(0.0F, 90.0F, 0.0), 1.0E-4F);
		assertEquals(15.0F, ShipMotion.steerToward(0.0F, 90.0F, 0.2), 1.0E-4F);
		assertEquals(2.0F, ShipMotion.steerToward(0.0F, 2.0F, 0.0), 1.0E-4F);
		assertEquals(15.0F, net.minecraft.util.Mth.wrapDegrees(ShipMotion.steerToward(350.0F, 10.0F, 0.2) - 350.0F), 1.0E-4F);
	}

	@Test
	void turnScaleRisesFromRestToCruisingSpeed() {
		assertEquals(0.35F, ShipMotion.turnScale(0.0), 1.0E-5F);
		assertEquals(0.675F, ShipMotion.turnScale(0.1), 1.0E-5F);
		assertEquals(1.0F, ShipMotion.turnScale(0.2), 1.0E-5F);
		assertEquals(1.0F, ShipMotion.turnScale(0.42), 1.0E-5F);
	}
}
