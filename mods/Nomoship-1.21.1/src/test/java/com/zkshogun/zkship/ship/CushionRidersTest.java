package com.zkshogun.zkship.ship;

import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CushionRidersTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void pilotStaysOutsideTheMapAndABrokenCellDropsOnlyItsRider() {
		CushionRiders riders = new CushionRiders();
		UUID pilot = UUID.randomUUID();
		UUID redRider = UUID.randomUUID();
		UUID blueRider = UUID.randomUUID();
		BlockPos red = new BlockPos(2, 1, -3);
		BlockPos blue = new BlockPos(4, 1, -3);

		assertTrue(riders.mount(redRider, red));
		assertTrue(riders.mount(blueRider, blue));
		assertFalse(riders.mount(UUID.randomUUID(), red));
		assertFalse(riders.isRider(pilot));
		assertTrue(riders.isRider(redRider));

		Vec3 feet = riders.seatLocal(redRider);
		assertEquals(2.0, feet.x, 1.0E-6);
		assertEquals(1.0 + CushionBlock.SEAT_HEIGHT, feet.y, 1.0E-6);
		assertEquals(-3.0, feet.z, 1.0E-6);
		assertNull(riders.seatLocal(pilot));

		assertEquals(List.of(redRider), riders.clearCell(red));
		assertFalse(riders.isRider(redRider));
		assertTrue(riders.isRider(blueRider));
		assertEquals(blue, riders.seat(blueRider));

		CompoundTag saved = riders.toTag();
		CushionRiders loaded = CushionRiders.fromTag(saved);
		assertFalse(loaded.isRider(redRider));
		assertEquals(blue, loaded.seat(blueRider));
		Vec3 kept = loaded.seatLocal(blueRider);
		assertEquals(4.0, kept.x, 1.0E-6);
		assertEquals(1.0 + CushionBlock.SEAT_HEIGHT, kept.y, 1.0E-6);
		assertEquals(-3.0, kept.z, 1.0E-6);
	}
}
