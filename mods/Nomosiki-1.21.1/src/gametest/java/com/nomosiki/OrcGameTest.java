package com.nomosiki;

import com.nomosiki.entity.BlastFungusEntity;
import com.nomosiki.entity.GoblinArcherEntity;
import com.nomosiki.entity.HoglinRiderEntity;
import com.nomosiki.entity.NomosikCombatMode;
import com.nomosiki.entity.NomosikEntity;
import com.nomosiki.entity.NomosikRace;
import com.nomosiki.entity.NomosikRangedFireMode;
import com.nomosiki.entity.NomosikiHorseMount;
import com.nomosiki.entity.SporeRiderEntity;
import com.nomosiki.registry.ModEntities;
import com.nomosiki.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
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

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void orcRosterSpawn(GameTestHelper test) {
		var level = test.getLevel();
		var pos = test.absolutePos(new BlockPos(3, 4, 3));
		for (int x = -3; x <= 8; x++) for (int z = -3; z <= 3; z++)
			level.setBlockAndUpdate(pos.offset(x, -1, z), Blocks.STONE.defaultBlockState());

		var choppa = ModEntities.ORC_NOMOSIK.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		test.assertTrue(choppa.getNomosikRace() == NomosikRace.ORC && !choppa.isGoblin(), "choppa race");
		test.assertTrue(Math.abs(choppa.getBbWidth() - 0.6F) < 0.01F && Math.abs(choppa.getBbHeight() - 1.8F) < 0.01F, "choppa size");

		var goblinFoot = ModEntities.GOBLIN.spawn(level, pos.south(2), MobSpawnType.SPAWN_EGG);
		test.assertTrue(goblinFoot.isGoblin() && goblinFoot.getNomosikRace() == NomosikRace.ORC, "goblin infantry");
		test.assertTrue(Math.abs(goblinFoot.getBbWidth() - 0.4F) < 0.01F && Math.abs(goblinFoot.getBbHeight() - 1.2F) < 0.01F, "goblin infantry size");

		GoblinArcherEntity goblin = ModEntities.GOBLIN_ARCHER.spawn(level, pos.east(2), MobSpawnType.SPAWN_EGG);
		test.assertTrue(goblin.isGoblin() && goblin.getNomosikRace() == NomosikRace.ORC, "goblin archer");
		test.assertTrue(Math.abs(goblin.getBbWidth() - 0.4F) < 0.01F && Math.abs(goblin.getBbHeight() - 1.2F) < 0.01F, "goblin size");

		HoglinRiderEntity hoglinRider = ModEntities.HOGLIN_RIDER.spawn(level, pos.east(4), MobSpawnType.SPAWN_EGG);
		test.assertTrue(hoglinRider.getVehicle() instanceof Hoglin hoglin
			&& NomosikiHorseMount.isNomosikiMountEntity(hoglin), "hoglin mount");

		var spiderRider = ModEntities.GOBLIN_SPIDER_RIDER.spawn(level, pos.east(6), MobSpawnType.SPAWN_EGG);
		test.assertTrue(spiderRider.isGoblin() && spiderRider.getVehicle() != null
			&& spiderRider.getVehicle().getType() == EntityType.SPIDER
			&& NomosikiHorseMount.isNomosikiMountEntity(spiderRider.getVehicle()), "spider mount");

		SporeRiderEntity spore = ModEntities.SPORE_RIDER.spawn(level, pos.west(2), MobSpawnType.SPAWN_EGG);
		test.assertTrue(spore.isGoblin() && spore.getVehicle() instanceof BlastFungusEntity, "fungus mount");

		choppa.discard();
		goblinFoot.discard();
		goblin.discard();
		NomosikiHorseMount.discardMountOf(hoglinRider);
		hoglinRider.discard();
		NomosikiHorseMount.discardMountOf(spiderRider);
		spiderRider.discard();
		NomosikiHorseMount.discardMountOf(spore);
		spore.discard();
		test.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
	public void armyMountNeutral(GameTestHelper test) {
		var level = test.getLevel();
		var pos = test.absolutePos(new BlockPos(3, 4, 3));
		for (int x = -2; x <= 4; x++) for (int z = -2; z <= 2; z++)
			level.setBlockAndUpdate(pos.offset(x, -1, z), Blocks.STONE.defaultBlockState());
		HoglinRiderEntity rider = ModEntities.HOGLIN_RIDER.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		Hoglin mount = (Hoglin) rider.getVehicle();
		NomosikEntity ally = ModEntities.ORC_NOMOSIK.spawn(level, pos.east(2), MobSpawnType.SPAWN_EGG);
		ally.setOwnerUUID(rider.getUUID());
		rider.setOwnerUUID(rider.getUUID());
		mount.setTarget(ally);
		test.runAtTickTime(10, () -> {
			test.assertTrue(mount.getTarget() == null, "army hoglin stays neutral");
			test.assertTrue(mount.isAlive() && mount.getType() == EntityType.HOGLIN, "army hoglin stays a hoglin");
			var wild = EntityType.HOGLIN.spawn(level, pos.south(3), MobSpawnType.COMMAND);
			test.assertTrue(wild != null && !NomosikiHorseMount.isNomosikiMountEntity(wild), "wild hoglin untagged");
			wild.discard();
			NomosikiHorseMount.discardMountOf(rider);
			rider.discard();
			ally.discard();
			test.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 50)
	public void sporeBlastKeepsBlocks(GameTestHelper test) {
		var level = test.getLevel();
		var pos = test.absolutePos(new BlockPos(3, 4, 3));
		for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++)
			level.setBlockAndUpdate(pos.offset(x, -1, z), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos.east(), Blocks.OAK_PLANKS.defaultBlockState());
		SporeRiderEntity rider = ModEntities.SPORE_RIDER.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		var fungus = (BlastFungusEntity) rider.getVehicle();
		var enemy = EntityType.IRON_GOLEM.spawn(level, pos.east(2), MobSpawnType.COMMAND);
		enemy.setNoAi(true);
		test.runAtTickTime(20, () -> {
			test.assertTrue(!rider.isAlive() || rider.isRemoved(), "rider dies with fungus");
			test.assertTrue(fungus.isRemoved() || !fungus.isAlive(), "fungus detonated");
			test.assertTrue(level.getBlockState(pos.below()).is(Blocks.STONE), "floor remains");
			test.assertTrue(level.getBlockState(pos.east()).is(Blocks.OAK_PLANKS), "nearby block remains");
			enemy.discard();
			test.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 140)
	public void cyclopsBreaksBlocks(GameTestHelper test) {
		var level = test.getLevel();
		var pos = test.absolutePos(new BlockPos(3, 20, 3));
		for (int x = -2; x <= 14; x++) for (int z = -3; z <= 3; z++)
			level.setBlockAndUpdate(pos.offset(x, -1, z), Blocks.STONE.defaultBlockState());
		BlockPos pad = pos.east(10);
		for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
			level.setBlockAndUpdate(pad.offset(x, 0, z), Blocks.OAK_PLANKS.defaultBlockState());
		var giant = ModEntities.CYCLOPS.spawn(level, pos, MobSpawnType.SPAWN_EGG);
		giant.getEquipmentInventory().setItem(4, new ItemStack(Items.COBBLESTONE, 18));
		giant.setCombatMode(NomosikCombatMode.AGGRESSIVE);
		giant.setRangedFireZone(pad, 1);
		test.runAtTickTime(110, () -> {
			boolean broken = false;
			for (int x = -1; x <= 1 && !broken; x++) for (int z = -1; z <= 1; z++) {
				if (!level.getBlockState(pad.offset(x, 0, z)).is(Blocks.OAK_PLANKS)) {
					broken = true;
					break;
				}
			}
			test.assertTrue(broken, "boulder must damage wall blocks");
			giant.discard();
			test.succeed();
		});
	}
}
