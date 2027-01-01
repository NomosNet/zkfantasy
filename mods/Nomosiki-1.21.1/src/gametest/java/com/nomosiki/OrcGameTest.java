package com.nomosiki;

import com.nomosiki.entity.NomosikCombatMode;
import com.nomosiki.entity.NomosikRangedFireMode;
import com.nomosiki.registry.ModEntities;
import com.nomosiki.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;

public class OrcGameTest implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 220)
	public void orcUnits(GameTestHelper test) {
		var level = test.getLevel();
		// Fire above the enclosed test structure so the barrier does not intercept the shot.
		var pos = test.absolutePos(new BlockPos(3, 14, 3));
		var mage = ModEntities.MAGE.spawn(level, new ItemStack(ModItems.ORC_MAGE_SPAWN_EGG),
			null, pos, MobSpawnType.SPAWN_EGG, false, false);
		test.assertTrue(mage != null && mage.isOrcMage() && mage.getTags().contains("zkmagic.ORC")
			&& !mage.getTags().contains("zkmagic.ELF"), "orc egg school");
		test.assertTrue(SpawnEggItem.byId(ModEntities.MAGE) == ModItems.MAGE_SPAWN_EGG, "standard egg mapping");
		var saved = mage.saveWithoutId(new net.minecraft.nbt.CompoundTag());
		mage.setSchool("elf");
		mage.load(saved);
		test.assertTrue(mage.isOrcMage(), "school persisted");
		mage.discard();
		var spider = ModEntities.GOBLIN_SPIDER.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		test.assertTrue(spider.getBbWidth() > 3 && spider.getMaxHealth() == 96, "spider");
		spider.discard();
		for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
			level.setBlockAndUpdate(pos.offset(x,-1,z), Blocks.STONE.defaultBlockState());
		var giant = ModEntities.CYCLOPS.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		giant.setCombatMode(NomosikCombatMode.AGGRESSIVE);
		giant.setRangedFireZone(pos.east(15), 2);
		var inv = giant.getEquipmentInventory();
		inv.setItem(4, new ItemStack(Items.COBBLESTONE, 8));
		test.runAtTickTime(55, () -> {
			test.assertTrue(inv.countItem(Items.COBBLESTONE) == 8, "eight must be untouched");
			inv.setItem(5, new ItemStack(Items.COBBLESTONE, 1));
		});
		test.runAtTickTime(90, () -> test.assertTrue(inv.countItem(Items.COBBLESTONE) == 9, "consumed before launch"));
		test.runAtTickTime(106, () -> {
			test.assertTrue(inv.countItem(Items.COBBLESTONE) == 0, "split stack shot");
			test.assertTrue(!level.getEntitiesOfClass(com.nomosiki.entity.OrcProjectile.class,
				giant.getBoundingBox().inflate(20)).isEmpty(), "rock in flight");
			inv.setItem(4, new ItemStack(Items.COBBLESTONE, 18));
		});
		test.runAtTickTime(180, () -> giant.setRangedFireMode(NomosikRangedFireMode.HOLD_FIRE));
		test.runAtTickTime(212, () -> {
			test.assertTrue(inv.countItem(Items.COBBLESTONE) == 18, "hold fire cancels windup");
			test.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 90)
	public void spiderVolley(GameTestHelper test) {
		var level = test.getLevel();
		var pos = test.absolutePos(new BlockPos(3, 25, 3));
		for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
			level.setBlockAndUpdate(pos.offset(x,-1,z), Blocks.STONE.defaultBlockState());
		var spider = ModEntities.GOBLIN_SPIDER.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		var target = net.minecraft.world.entity.EntityType.IRON_GOLEM.spawn(level, pos.east(10), MobSpawnType.COMMAND);
		target.setNoAi(true);
		target.setNoGravity(true);
		spider.setTarget(target);
		test.runAtTickTime(30, () -> test.assertTrue(
			target.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "web must slow target"));
		test.runAtTickTime(65, () -> {
			test.assertTrue(target.getHealth() < target.getMaxHealth(), "goblin volley must damage target");
			spider.discard();
			target.discard();
			test.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 90)
	public void directShot(GameTestHelper test) {
		var level = test.getLevel();
		var pos = test.absolutePos(new BlockPos(3, 37, 3));
		for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
			level.setBlockAndUpdate(pos.offset(x,-1,z), Blocks.STONE.defaultBlockState());
		var giant = ModEntities.CYCLOPS.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		var target = net.minecraft.world.entity.EntityType.IRON_GOLEM.spawn(level, pos.east(15), MobSpawnType.COMMAND);
		target.setNoAi(true);
		target.setNoGravity(true);
		giant.getEquipmentInventory().setItem(4, new ItemStack(Items.COBBLESTONE, 18));
		giant.setTarget(target);
		test.runAtTickTime(75, () -> {
			test.assertTrue(target.getHealth() < target.getMaxHealth(), "boulder must damage target");
			test.assertTrue(giant.getEquipmentInventory().countItem(Items.COBBLESTONE) == 9, "single shot cost");
			giant.discard();
			target.discard();
			test.succeed();
		});
	}
}
