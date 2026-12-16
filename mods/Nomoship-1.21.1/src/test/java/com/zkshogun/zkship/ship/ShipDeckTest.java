package com.zkshogun.zkship.ship;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipDeckTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void deckSurfaceUsesFullBlockAndSlabTops() {
		ShipBlockStorage planks = new ShipBlockStorage();
		planks.put(BlockPos.ZERO, Blocks.OAK_PLANKS.defaultBlockState(), null);
		Optional<Double> plankTop = ShipDeck.deckSurface(planks, 0.0, 0.0, 1.0);
		assertTrue(plankTop.isPresent());
		assertEquals(1.0, plankTop.get(), 1.0E-6);

		ShipBlockStorage slab = new ShipBlockStorage();
		slab.put(BlockPos.ZERO, Blocks.OAK_SLAB.defaultBlockState(), null);
		Optional<Double> slabTop = ShipDeck.deckSurface(slab, 0.0, 0.0, 0.5);
		assertTrue(slabTop.isPresent());
		assertEquals(0.5, slabTop.get(), 1.0E-6);
	}

	@Test
	void bodyHitsMastAndMissesEmptyCell() {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(new BlockPos(0, 1, 0), Blocks.OAK_PLANKS.defaultBlockState(), null);
		assertTrue(ShipDeck.bodyIntersects(storage, 0.0, 0.0, 1.0));
		assertFalse(ShipDeck.bodyIntersects(storage, 3.0, 0.0, 1.0));

		Vec3 freed = ShipDeck.separateBody(storage, 0.45, 0.0, 1.0);
		assertNotNull(freed);
		assertFalse(ShipDeck.bodyIntersects(storage, freed.x, freed.z, freed.y));
	}

	@Test
	void hullsOverlapOnBlocksAndPassThroughAHole() {
		ShipBlockStorage raft = new ShipBlockStorage();
		raft.put(new BlockPos(0, 0, 0), Blocks.OAK_PLANKS.defaultBlockState(), null);
		raft.put(new BlockPos(2, 0, 0), Blocks.OAK_PLANKS.defaultBlockState(), null);
		ShipBlockStorage other = new ShipBlockStorage();
		other.put(BlockPos.ZERO, Blocks.OAK_PLANKS.defaultBlockState(), null);

		assertTrue(ShipCollision.hullsOverlap(raft, Vec3.ZERO, 0.0F, other, Vec3.ZERO, 0.0F));
		assertFalse(ShipCollision.hullsOverlap(raft, Vec3.ZERO, 0.0F, other, new Vec3(1.0, 0.0, 0.0), 0.0F));

		ShipBlockStorage swung = new ShipBlockStorage();
		swung.put(new BlockPos(2, 0, 0), Blocks.OAK_PLANKS.defaultBlockState(), null);
		ShipBlockStorage target = new ShipBlockStorage();
		target.put(new BlockPos(0, 0, 2), Blocks.OAK_PLANKS.defaultBlockState(), null);
		assertTrue(ShipCollision.hullsOverlap(swung, Vec3.ZERO, 90.0F, target, Vec3.ZERO, 0.0F));
		assertFalse(ShipCollision.hullsOverlap(swung, Vec3.ZERO, 0.0F, target, Vec3.ZERO, 0.0F));
	}

	@Test
	void carryKeepsPredictedPoseAndMovesOldPoseOnce() {
		Vec3 from = Vec3.ZERO;
		Vec3 now = new Vec3(1.0, 0.2, 0.0);
		Vec3 carried = ShipDeck.carryWorld(0.0, 0.0, from, 0.0F, now, 0.0F, now);
		assertEquals(now.x, carried.x, 1.0E-6);
		assertEquals(now.y, carried.y, 1.0E-6);
		assertEquals(now.z, carried.z, 1.0E-6);

		Vec3 once = ShipDeck.carryWorld(0.0, 0.0, from, 0.0F, now, 0.0F, from);
		assertEquals(now.x, once.x, 1.0E-6);
		assertEquals(now.y, once.y, 1.0E-6);
		assertEquals(now.z, once.z, 1.0E-6);

		Vec3 walked = new Vec3(0.25, 0.0, 0.0);
		Vec3 withStep = ShipDeck.carryWorld(0.0, 0.0, from, 0.0F, now, 0.0F, walked);
		assertEquals(1.25, withStep.x, 1.0E-6);
		assertEquals(0.2, withStep.y, 1.0E-6);
		assertEquals(0.0, withStep.z, 1.0E-6);
	}

	@Test
	void trustCoversTheFallAfterLeavingTheDeck() {
		int deadline = ShipDeck.trustDeadline(10);
		assertEquals(10 + ShipDeck.TRUST_TICKS, deadline);
		assertTrue(ShipDeck.withinTrust(10, deadline));
		assertTrue(ShipDeck.withinTrust(deadline, deadline));
		assertFalse(ShipDeck.withinTrust(deadline + 1, deadline));
		assertFalse(ShipDeck.withinTrust(10, null));
	}
}
