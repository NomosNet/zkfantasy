package com.nomosiki.registry;

import com.nomosiki.NomosikiMod;
import com.nomosiki.entity.NomosikEntity;
import com.nomosiki.entity.NomosikRace;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

public final class ModItems {
	public static final Item NOMOSIK_SPAWN_EGG = register(
		"nomosik_spawn_egg",
		new SpawnEggItem(ModEntities.NOMOSIK, NomosikRace.HUMAN.spawnEggShellRgb(), NomosikRace.HUMAN.spawnEggSpotRgb(), new Item.Properties()));
	public static final Item ARCHER_SPAWN_EGG = register(
		"archer_spawn_egg",
		new SpawnEggItem(ModEntities.ARCHER, 0x8B6D4A, 0x2B2B2B, new Item.Properties()));
	public static final Item KNIGHT_SPAWN_EGG = register(
		"knight_spawn_egg",
		new SpawnEggItem(ModEntities.KNIGHT, 0x5A5A6E, 0xC4A35A, new Item.Properties()));
	public static final Item SAMURAI_SPAWN_EGG = register(
		"samurai_spawn_egg",
		new SpawnEggItem(ModEntities.SAMURAI, 0x7A1F1F, 0xC4A35A, new Item.Properties()));
	public static final Item SAMURAI_ARCHER_SPAWN_EGG = register(
		"samurai_archer_spawn_egg",
		new SpawnEggItem(ModEntities.SAMURAI_ARCHER, 0x6B1A1A, 0x2B2B2B, new Item.Properties()));
	public static final Item SAMURAI_CAVALRY_SPAWN_EGG = register(
		"samurai_cavalry_spawn_egg",
		new SpawnEggItem(ModEntities.SAMURAI_CAVALRY, 0x7A1F1F, 0x5A5A6E, new Item.Properties()));
	public static final Item SAMURAI_ARCHER_CAVALRY_SPAWN_EGG = register(
		"samurai_archer_cavalry_spawn_egg",
		new SpawnEggItem(ModEntities.SAMURAI_ARCHER_CAVALRY, 0x6B1A1A, 0x5A5A6E, new Item.Properties()));
	public static final Item RIDING_STAG_SPAWN_EGG = register(
		"riding_stag_spawn_egg",
		new SpawnEggItem(ModEntities.RIDING_STAG, 0xAD6031, 0x527C29, new Item.Properties()));
	public static final Item NOMAD_SPAWN_EGG = register(
		"nomad_spawn_egg",
		new SpawnEggItem(ModEntities.NOMAD, 0x8B7355, 0x3D5A7A, new Item.Properties()));
	public static final Item BRITISH_SPAWN_EGG = register(
		"british_spawn_egg",
		new SpawnEggItem(ModEntities.BRITISH, 0x8B1E2D, 0xC4A35A, new Item.Properties()));
	public static final Item SPANISH_SPAWN_EGG = register(
		"spanish_spawn_egg",
		new SpawnEggItem(ModEntities.SPANISH, 0xE8E4D8, 0xC9A227, new Item.Properties()));
	public static final Item NINJA_SPAWN_EGG = register(
		"ninja_spawn_egg",
		new SpawnEggItem(ModEntities.NINJA, 0x1A1A1A, 0x8B1E2D, new Item.Properties()));
	public static final Item HUMAN_MAGE_SPAWN_EGG = register("human_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0xefca53, 0x242032, mageProperties("human")));
	public static final Item ELF_MAGE_SPAWN_EGG = register("elf_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0x9966db, 0x242032, mageProperties("elf")));
	public static final Item DEMON_MAGE_SPAWN_EGG = register("demon_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0xda331f, 0x242032, mageProperties("demon")));
	public static final Item DWARF_MAGE_SPAWN_EGG = register("dwarf_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0xbf8024, 0x242032, mageProperties("dwarf")));
	public static final Item UNDEAD_MAGE_SPAWN_EGG = register("undead_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0x34dfde, 0x242032, mageProperties("undead")));
	public static final Item ATLANTEAN_MAGE_SPAWN_EGG = register("atlantean_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0x15899a, 0x242032, mageProperties("atlantean")));
	public static final Item BEASTFOLK_MAGE_SPAWN_EGG = register("beastfolk_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0xc67121, 0x242032, mageProperties("beastfolk")));
	// Register the variant first so byId(MAGE) still returns the standard egg.
	public static final Item ORC_MAGE_SPAWN_EGG = register("orc_mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0x63833B, 0xE2B74D, mageProperties("orc")));
	public static final Item CYCLOPS_SPAWN_EGG = register("cyclops_spawn_egg",
		new SpawnEggItem(ModEntities.CYCLOPS, 0x407477, 0xFFB520, new Item.Properties()));
	public static final Item GOBLIN_SPIDER_SPAWN_EGG = register("goblin_spider_spawn_egg",
		new SpawnEggItem(ModEntities.GOBLIN_SPIDER, 0x352C46, 0xD87236, new Item.Properties()));
	public static final Item ORC_NOMOSIK_SPAWN_EGG = register("orc_nomosik_spawn_egg",
		new SpawnEggItem(ModEntities.ORC_NOMOSIK, NomosikRace.ORC.spawnEggShellRgb(), NomosikRace.ORC.spawnEggSpotRgb(), new Item.Properties()));
	public static final Item GOBLIN_SPAWN_EGG = register("goblin_spawn_egg",
		new SpawnEggItem(ModEntities.GOBLIN, 0x3F8A2E, 0xC4A35A, new Item.Properties()));
	public static final Item GOBLIN_ARCHER_SPAWN_EGG = register("goblin_archer_spawn_egg",
		new SpawnEggItem(ModEntities.GOBLIN_ARCHER, 0x4A7A32, 0x2B2B2B, new Item.Properties()));
	public static final Item HOGLIN_RIDER_SPAWN_EGG = register("hoglin_rider_spawn_egg",
		new SpawnEggItem(ModEntities.HOGLIN_RIDER, 0x6B3A2A, 0xC4A35A, new Item.Properties()));
	public static final Item GOBLIN_SPIDER_RIDER_SPAWN_EGG = register("goblin_spider_rider_spawn_egg",
		new SpawnEggItem(ModEntities.GOBLIN_SPIDER_RIDER, 0x3D4A28, 0x8B1E2D, new Item.Properties()));
	public static final Item SPORE_RIDER_SPAWN_EGG = register("spore_rider_spawn_egg",
		new SpawnEggItem(ModEntities.SPORE_RIDER, 0x8B2E2E, 0xE8D8A0, new Item.Properties()));
	public static final Item MAGE_SPAWN_EGG = register("mage_spawn_egg",
		new SpawnEggItem(ModEntities.MAGE, 0x44326E, 0xC19BFF, new Item.Properties()));
	public static final Item MONK_SPAWN_EGG = register(
		"monk_spawn_egg",
		new SpawnEggItem(ModEntities.MONK, 0xF4E8C8, 0x6B3A1F, new Item.Properties()));
	public static final Item MONK_ARCHER_SPAWN_EGG = register(
		"monk_archer_spawn_egg",
		new SpawnEggItem(ModEntities.MONK_ARCHER, 0xF4E8C8, 0x6B3A1F, new Item.Properties()));
	public static final Item MONK_CAVALRY_SPAWN_EGG = register(
		"monk_cavalry_spawn_egg",
		new SpawnEggItem(ModEntities.MONK_CAVALRY, 0xF4E8C8, 0x6B3A1F, new Item.Properties()));
	public static final Item ARTILLERIST_SPAWN_EGG = register(
		"artillerist_spawn_egg",
		new SpawnEggItem(ModEntities.ARTILLERIST, 0x8B6D4A, 0x5A4632, new Item.Properties()));
	public static final Item SPANISH_ARTILLERIST_SPAWN_EGG = register(
		"spanish_artillerist_spawn_egg",
		new SpawnEggItem(ModEntities.SPANISH_ARTILLERIST, 0xE8E4D8, 0x4A4A4A, new Item.Properties()));
	public static final Item ASHIGARU_MUSKETEER_SPAWN_EGG = register(
		"ashigaru_musketeer_spawn_egg",
		new SpawnEggItem(ModEntities.ASHIGARU_MUSKETEER, 0x8B6D4A, 0x3D4A32, new Item.Properties()));
	public static final Item SAMURAI_MUSKETEER_SPAWN_EGG = register(
		"samurai_musketeer_spawn_egg",
		new SpawnEggItem(ModEntities.SAMURAI_MUSKETEER, 0x7A1F1F, 0x3D4A32, new Item.Properties()));
	public static final Item BRITISH_MUSKETEER_SPAWN_EGG = register(
		"british_musketeer_spawn_egg",
		new SpawnEggItem(ModEntities.BRITISH_MUSKETEER, 0x8B1E2D, 0x3D4A32, new Item.Properties()));
	public static final Item CAPTAIN_SPAWN_EGG = register(
		"captain_spawn_egg",
		new SpawnEggItem(ModEntities.CAPTAIN, 0x1E3A5F, 0xC4A35A, new Item.Properties()));
	public static final Item MERMAID_SPAWN_EGG = register(
		"mermaid_spawn_egg",
		new SpawnEggItem(ModEntities.MERMAID, 0x54DAFF, 0x78FFC0, new Item.Properties()));
	public static final Item ABYSS_MERMAID_SPAWN_EGG = register(
		"abyss_mermaid_spawn_egg",
		new SpawnEggItem(ModEntities.ABYSS_MERMAID, 0x7A1D2A, 0x00FF84, new Item.Properties()));
	public static final Item SOUL_HARVESTER_SPAWN_EGG = register(
		"soul_harvester_spawn_egg",
		new SpawnEggItem(ModEntities.SOUL_HARVESTER, 0x3A3848, 0x76FFDC, new Item.Properties()));
	public static final Item FIRE_CHAOS_SPAWN_EGG = register(
		"fire_chaos_spawn_egg",
		new SpawnEggItem(ModEntities.FIRE_CHAOS, 0x8A1A0A, 0xFF9A1F, new Item.Properties()));
	public static final Item FLESH_GOLEM_SPAWN_EGG = register(
		"flesh_golem_spawn_egg",
		new SpawnEggItem(ModEntities.FLESH_GOLEM, 0x8B2E3A, 0x3DFFF0, new Item.Properties()));

	public static final Item ANCIENT_ENT_SPAWN_EGG = register(
		"ancient_ent_spawn_egg",
		new SpawnEggItem(ModEntities.ANCIENT_ENT, 0x57402C, 0x80AF49, new Item.Properties()));

	public static final Item LUNAR_CHIMERA_SPAWN_EGG = register(
		"lunar_chimera_spawn_egg",
		new SpawnEggItem(ModEntities.LUNAR_CHIMERA, 0x352D60, 0xBCEDFF, new Item.Properties()));

	public static final Item GREAT_HUNT_SPAWN_EGG = register(
		"great_hunt_spawn_egg",
		new SpawnEggItem(ModEntities.GREAT_HUNT, 0x25394A, 0xFFDE91, new Item.Properties()));

	private static final List<Item> ROSTER_SPAWN_EGGS = List.of(
		NOMOSIK_SPAWN_EGG,
		ARCHER_SPAWN_EGG,
		KNIGHT_SPAWN_EGG,
		SAMURAI_SPAWN_EGG,
		SAMURAI_ARCHER_SPAWN_EGG,
		SAMURAI_CAVALRY_SPAWN_EGG,
		SAMURAI_ARCHER_CAVALRY_SPAWN_EGG,
		NOMAD_SPAWN_EGG,
		RIDING_STAG_SPAWN_EGG,
		BRITISH_SPAWN_EGG,
		SPANISH_SPAWN_EGG,
		NINJA_SPAWN_EGG,
		MAGE_SPAWN_EGG,
		HUMAN_MAGE_SPAWN_EGG,
		ELF_MAGE_SPAWN_EGG,
		DEMON_MAGE_SPAWN_EGG,
		DWARF_MAGE_SPAWN_EGG,
		UNDEAD_MAGE_SPAWN_EGG,
		ATLANTEAN_MAGE_SPAWN_EGG,
		BEASTFOLK_MAGE_SPAWN_EGG,
		ORC_MAGE_SPAWN_EGG,
		CYCLOPS_SPAWN_EGG,
		GOBLIN_SPIDER_SPAWN_EGG,
		ORC_NOMOSIK_SPAWN_EGG,
		GOBLIN_SPAWN_EGG,
		GOBLIN_ARCHER_SPAWN_EGG,
		HOGLIN_RIDER_SPAWN_EGG,
		GOBLIN_SPIDER_RIDER_SPAWN_EGG,
		SPORE_RIDER_SPAWN_EGG,
		MONK_SPAWN_EGG,
		MONK_ARCHER_SPAWN_EGG,
		MONK_CAVALRY_SPAWN_EGG,
		ARTILLERIST_SPAWN_EGG,
		SPANISH_ARTILLERIST_SPAWN_EGG,
		ASHIGARU_MUSKETEER_SPAWN_EGG,
		SAMURAI_MUSKETEER_SPAWN_EGG,
		BRITISH_MUSKETEER_SPAWN_EGG,
		CAPTAIN_SPAWN_EGG,
		MERMAID_SPAWN_EGG,
		ABYSS_MERMAID_SPAWN_EGG,
		SOUL_HARVESTER_SPAWN_EGG,
		FIRE_CHAOS_SPAWN_EGG,
		ANCIENT_ENT_SPAWN_EGG,
		LUNAR_CHIMERA_SPAWN_EGG,
		GREAT_HUNT_SPAWN_EGG,
		FLESH_GOLEM_SPAWN_EGG
	);

	private static Item.Properties mageProperties(String school) {
		CompoundTag data = new CompoundTag();
		data.putString("id", NomosikiMod.id("mage").toString());
		data.putString("MageEgg", school);
		return new Item.Properties().component(DataComponents.ENTITY_DATA, CustomData.of(data));
	}

	private ModItems() {
	}

	/** The roster spawn eggs shown in creative. */
	public static List<Item> playableUnitSpawnEggs() {
		return ROSTER_SPAWN_EGGS;
	}

	/** @deprecated use {@link #playableUnitSpawnEggs()} */
	@Deprecated
	public static List<Item> raceUnitSpawnEggs() {
		return playableUnitSpawnEggs();
	}

	/**
	 * Contents of the Nomosiki creative tab: one egg per remaining unit.
	 */
	public static void appendCreativeTabItems(CreativeModeTab.Output entries) {
		entries.accept(ModBlocks.TESTER_SQUAD_SHOP);
		for (Item egg : ROSTER_SPAWN_EGGS) {
			entries.accept(egg);
		}
	}

	public static void register() {
		// Static fields register items on class load.
	}

	/** Spawn egg with {@link DataComponents#ENTITY_DATA} so {@link NomosikEntity#NBT_RACE} is applied on spawn. */
	public static ItemStack spawnEggWithRace(Item spawnEggItem, NomosikRace race) {
		ItemStack stack = new ItemStack(spawnEggItem);
		CompoundTag tag = new CompoundTag();
		tag.putByte(NomosikEntity.NBT_RACE, NomosikRace.normalizeForPlay(race).id());
		stack.set(DataComponents.ENTITY_DATA, CustomData.of(tag));
		return stack;
	}

	private static Item register(String path, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, NomosikiMod.id(path), item);
	}
}
