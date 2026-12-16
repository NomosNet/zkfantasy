package com.zkshogun.zkship.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ShipRaycastTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void hitsTheOnlyBlockOnTheWestFace() {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(new BlockPos(2, 0, 0), Blocks.OAK_PLANKS.defaultBlockState(), null);
		ShipRaycast.Hit hit = ShipRaycast.clip(
				storage,
				new Vec3(0.0, 0.5, 0.0),
				new Vec3(4.0, 0.5, 0.0));
		assertEquals(new BlockPos(2, 0, 0), hit.local());
		assertEquals(Direction.WEST, hit.face());
	}

	@Test
	void missesWhenTheRayStaysClear() {
		ShipBlockStorage storage = new ShipBlockStorage();
		storage.put(new BlockPos(2, 0, 0), Blocks.OAK_PLANKS.defaultBlockState(), null);
		ShipRaycast.Hit hit = ShipRaycast.clip(
				storage,
				new Vec3(0.0, 0.5, 5.0),
				new Vec3(4.0, 0.5, 5.0));
		assertNull(hit);
	}
}
