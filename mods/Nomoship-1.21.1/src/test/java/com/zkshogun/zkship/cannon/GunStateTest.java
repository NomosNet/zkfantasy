package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.ship.MinecraftBoot;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GunStateTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void readsLegacyTagTicksAndRefusesCooldown() {
		GunState gun = GunState.mortar();
		CompoundTag tag = new CompoundTag();
		tag.putInt("Cooldown", 2);
		tag.putInt("Recoil", 1);
		tag.putInt("Power", 9);
		tag.putInt("Elevation", 70);
		tag.putString("Keep", "yes");
		gun.read(tag, null);

		assertEquals(2, gun.cooldown());
		assertEquals(1, gun.recoil());
		assertEquals(ArtilleryFire.MAX_POWER, gun.power());
		assertEquals(70, gun.elevation());
		assertFalse(gun.ready());

		assertTrue(gun.tickTimers());
		assertEquals(1, gun.cooldown());
		assertEquals(0, gun.recoil());
		assertFalse(gun.tryFire(null, Blocks.AIR.defaultBlockState(), BlockPos.ZERO, null, null, null));
		assertEquals(1, gun.cooldown());
		assertEquals(0, gun.recoil());

		assertTrue(gun.tickTimers());
		assertTrue(gun.ready());
		assertFalse(gun.tickTimers());

		CompoundTag saved = new CompoundTag();
		saved.putString("Keep", "yes");
		gun.write(saved, null);
		assertEquals("yes", saved.getString("Keep"));
		assertEquals(0, saved.getInt("Cooldown"));
		assertEquals(0, saved.getInt("Recoil"));
		assertEquals(ArtilleryFire.MAX_POWER, saved.getInt("Power"));
		assertEquals(70, saved.getInt("Elevation"));
	}

	@Test
	void mortarDefaultsElevationAndCannonKeepsZero() {
		GunState mortar = GunState.mortar();
		mortar.read(new CompoundTag(), null);
		assertEquals(GunState.DEFAULT_ELEVATION, mortar.elevation());
		assertEquals(ArtilleryFire.MIN_POWER, mortar.power());

		GunState cannon = GunState.cannon();
		cannon.read(new CompoundTag(), null);
		assertEquals(0, cannon.elevation());
		assertEquals(GunState.CANNON_COOLDOWN, 30);
		assertEquals(GunState.MORTAR_COOLDOWN, 40);
		assertEquals(GunState.CANNON_RECOIL, 20);
		assertEquals(GunState.MORTAR_RECOIL, 10);
	}
}
