package com.nomosiki.registry;

import com.nomosiki.NomosikiMod;
import com.nomosiki.entity.AbyssMermaidEntity;
import com.nomosiki.entity.ArcherEntity;
import com.nomosiki.entity.BlastFungusEntity;
import com.nomosiki.entity.BritishEntity;
import com.nomosiki.entity.BossMonsterEntity;
import com.nomosiki.entity.CaptainEntity;
import com.nomosiki.entity.FireChaosEntity;
import com.nomosiki.entity.ForestSpiritEntity;
import com.nomosiki.entity.EntRoots;
import com.nomosiki.entity.LunarFireball;
import com.nomosiki.entity.OrcBeastEntity;
import com.nomosiki.entity.OrcProjectile;
import com.nomosiki.entity.FleshGolemEntity;
import com.nomosiki.entity.GoblinArcherEntity;
import com.nomosiki.entity.GoblinEntity;
import com.nomosiki.entity.GoblinSpiderRiderEntity;
import com.nomosiki.entity.HoglinRiderEntity;
import com.nomosiki.entity.OrcNomosikEntity;
import com.nomosiki.entity.SoulHarvesterEntity;
import com.nomosiki.entity.SporeRiderEntity;
import com.nomosiki.entity.KnightEntity;
import com.nomosiki.entity.MermaidEntity;
import com.nomosiki.entity.AshigaruArtilleristEntity;
import com.nomosiki.entity.MonkArcherEntity;
import com.nomosiki.entity.MonkCavalryEntity;
import com.nomosiki.entity.MonkEntity;
import com.nomosiki.entity.MageEntity;
import com.nomosiki.entity.NinjaEntity;
import com.nomosiki.entity.AshigaruMusketeerEntity;
import com.nomosiki.entity.BritishMusketeerEntity;
import com.nomosiki.entity.SpanishArtilleristEntity;
import com.nomosiki.entity.SamuraiMusketeerEntity;
import com.nomosiki.entity.NomadEntity;
import com.nomosiki.entity.RidingStagEntity;
import com.nomosiki.entity.NomosikEntity;
import com.nomosiki.entity.SamuraiArcherCavalryEntity;
import com.nomosiki.entity.SamuraiArcherEntity;
import com.nomosiki.entity.SamuraiCavalryEntity;
import com.nomosiki.entity.SamuraiEntity;
import com.nomosiki.entity.SpanishEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModEntities {
	public static final EntityType<NomosikEntity> NOMOSIK = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("nomosik"),
		EntityType.Builder.of(NomosikEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("nomosik").toString()));
	public static final EntityType<ArcherEntity> ARCHER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("archer"),
		EntityType.Builder.of(ArcherEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("archer").toString()));
	public static final EntityType<KnightEntity> KNIGHT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("knight"),
		EntityType.Builder.of(KnightEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("knight").toString()));
	public static final EntityType<RidingStagEntity> RIDING_STAG = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("riding_stag"),
		EntityType.Builder.of(RidingStagEntity::new, MobCategory.CREATURE)
			.sized(EntityType.HORSE.getWidth(), EntityType.HORSE.getHeight()).eyeHeight(1.52F)
			.passengerAttachments(RidingStagEntity.SEAT_HEIGHT).clientTrackingRange(10)
			.build(NomosikiMod.id("riding_stag").toString()));
	public static final EntityType<NomadEntity> STAG_ARCHER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("stag_archer"),
		EntityType.Builder.of(NomadEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F).vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10).build(NomosikiMod.id("stag_archer").toString()));
	public static final EntityType<NomadEntity> NOMAD = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("nomad"),
		EntityType.Builder.of(NomadEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("nomad").toString()));
	public static final EntityType<SamuraiEntity> SAMURAI = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("samurai"),
		EntityType.Builder.of(SamuraiEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("samurai").toString()));
	public static final EntityType<SamuraiArcherEntity> SAMURAI_ARCHER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("samurai_archer"),
		EntityType.Builder.of(SamuraiArcherEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("samurai_archer").toString()));
	public static final EntityType<SamuraiCavalryEntity> SAMURAI_CAVALRY = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("samurai_cavalry"),
		EntityType.Builder.of(SamuraiCavalryEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("samurai_cavalry").toString()));
	public static final EntityType<SamuraiArcherCavalryEntity> SAMURAI_ARCHER_CAVALRY = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("samurai_archer_cavalry"),
		EntityType.Builder.of(SamuraiArcherCavalryEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("samurai_archer_cavalry").toString()));
	public static final EntityType<BritishEntity> BRITISH = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("british"),
		EntityType.Builder.of(BritishEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("british").toString()));
	public static final EntityType<SpanishEntity> SPANISH = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("spanish"),
		EntityType.Builder.of(SpanishEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("spanish").toString()));
	public static final EntityType<NinjaEntity> NINJA = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("ninja"),
		EntityType.Builder.of(NinjaEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("ninja").toString()));
	public static final EntityType<MageEntity> MAGE = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("mage"),
        EntityType.Builder.of(MageEntity::new, MobCategory.CREATURE).sized(0.6F,1.8F)
            .vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10)
            .build(NomosikiMod.id("mage").toString()));
    public static final EntityType<MonkEntity> MONK = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("monk"),
		EntityType.Builder.of(MonkEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("monk").toString()));
	public static final EntityType<MonkArcherEntity> MONK_ARCHER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("monk_archer"),
		EntityType.Builder.of(MonkArcherEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("monk_archer").toString()));
	public static final EntityType<MonkCavalryEntity> MONK_CAVALRY = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("monk_cavalry"),
		EntityType.Builder.of(MonkCavalryEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("monk_cavalry").toString()));
	public static final EntityType<AshigaruArtilleristEntity> ARTILLERIST = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("artillerist"),
		EntityType.Builder.of(AshigaruArtilleristEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("artillerist").toString()));
	public static final EntityType<SpanishArtilleristEntity> SPANISH_ARTILLERIST = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("spanish_artillerist"),
		EntityType.Builder.of(SpanishArtilleristEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("spanish_artillerist").toString()));
	public static final EntityType<AshigaruMusketeerEntity> ASHIGARU_MUSKETEER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("ashigaru_musketeer"),
		EntityType.Builder.of(AshigaruMusketeerEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("ashigaru_musketeer").toString()));
	public static final EntityType<SamuraiMusketeerEntity> SAMURAI_MUSKETEER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("samurai_musketeer"),
		EntityType.Builder.of(SamuraiMusketeerEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("samurai_musketeer").toString()));
	public static final EntityType<BritishMusketeerEntity> BRITISH_MUSKETEER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("british_musketeer"),
		EntityType.Builder.of(BritishMusketeerEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("british_musketeer").toString()));
	public static final EntityType<MermaidEntity> MERMAID = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("mermaid"),
		EntityType.Builder.of(MermaidEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("mermaid").toString()));
	public static final EntityType<AbyssMermaidEntity> ABYSS_MERMAID = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("abyss_mermaid"),
		EntityType.Builder.of(AbyssMermaidEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("abyss_mermaid").toString()));
	public static final EntityType<CaptainEntity> CAPTAIN = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("captain"),
		EntityType.Builder.of(CaptainEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("captain").toString()));
	public static final EntityType<SoulHarvesterEntity> SOUL_HARVESTER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("soul_harvester"),
		EntityType.Builder.of(SoulHarvesterEntity::new, MobCategory.CREATURE)
			.sized(1.2F, 2.8F)
			.eyeHeight(2.2F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("soul_harvester").toString()));
	public static final EntityType<FireChaosEntity> FIRE_CHAOS = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("fire_chaos"),
		EntityType.Builder.of(FireChaosEntity::new, MobCategory.CREATURE)
			.sized(1.2F, 2.8F)
			.eyeHeight(2.2F)
			.fireImmune()
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(10)
			.build(NomosikiMod.id("fire_chaos").toString()));
	public static final EntityType<FleshGolemEntity> FLESH_GOLEM = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("flesh_golem"),
		EntityType.Builder.of(FleshGolemEntity::new, MobCategory.CREATURE)
			.sized(2.0F, 4.0F)
			.eyeHeight(3.4F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(12)
			.build(NomosikiMod.id("flesh_golem").toString()));

	public static final EntityType<ForestSpiritEntity> ANCIENT_ENT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("ancient_ent"),
		EntityType.Builder.<ForestSpiritEntity>of((type, level) ->
			new ForestSpiritEntity(type, level, ForestSpiritEntity.Kind.ANCIENT_ENT), MobCategory.CREATURE)
			.sized(2.1F, 5.0F)
			.eyeHeight(4.0F)
			.clientTrackingRange(12)
			.build(NomosikiMod.id("ancient_ent").toString()));

	public static final EntityType<ForestSpiritEntity> LUNAR_CHIMERA = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("lunar_chimera"),
		EntityType.Builder.<ForestSpiritEntity>of((type, level) ->
			new ForestSpiritEntity(type, level, ForestSpiritEntity.Kind.LUNAR_CHIMERA), MobCategory.CREATURE)
			.sized(1.0F, 1.75F)
			.eyeHeight(1.48F)
			.clientTrackingRange(12)
			.build(NomosikiMod.id("lunar_chimera").toString()));

	public static final EntityType<ForestSpiritEntity> GREAT_HUNT = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		NomosikiMod.id("great_hunt"),
		EntityType.Builder.<ForestSpiritEntity>of((type, level) ->
			new ForestSpiritEntity(type, level, ForestSpiritEntity.Kind.GREAT_HUNT), MobCategory.CREATURE)
			.sized(1.1F, 2.25F)
			.eyeHeight(1.95F)
			.clientTrackingRange(12)
			.build(NomosikiMod.id("great_hunt").toString()));

	public static final EntityType<EntRoots> ENT_ROOTS = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("ent_roots"),
		EntityType.Builder.<EntRoots>of(EntRoots::new, MobCategory.MISC)
			.sized(1.8F, 1.5F).noSave().noSummon().clientTrackingRange(8)
			.build(NomosikiMod.id("ent_roots").toString()));

	public static final EntityType<OrcBeastEntity> CYCLOPS = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("cyclops"),
		EntityType.Builder.<OrcBeastEntity>of(OrcBeastEntity::new, MobCategory.CREATURE)
			.sized(2.2F, 3.55F).eyeHeight(3.12F).clientTrackingRange(12)
			.build(NomosikiMod.id("cyclops").toString()));

	public static final EntityType<OrcBeastEntity> GOBLIN_SPIDER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("goblin_spider"),
		EntityType.Builder.<OrcBeastEntity>of(OrcBeastEntity::new, MobCategory.CREATURE)
			.sized(3.3F, 3.1F).eyeHeight(1.35F).clientTrackingRange(12)
			.build(NomosikiMod.id("goblin_spider").toString()));

	public static final EntityType<OrcNomosikEntity> ORC_NOMOSIK = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("orc_nomosik"),
		EntityType.Builder.of(OrcNomosikEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F).vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10)
			.build(NomosikiMod.id("orc_nomosik").toString()));
	public static final EntityType<GoblinEntity> GOBLIN = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("goblin"),
		EntityType.Builder.of(GoblinEntity::new, MobCategory.CREATURE)
			.sized(0.4F, 1.2F).eyeHeight(1.08F).vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10)
			.build(NomosikiMod.id("goblin").toString()));
	public static final EntityType<GoblinArcherEntity> GOBLIN_ARCHER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("goblin_archer"),
		EntityType.Builder.of(GoblinArcherEntity::new, MobCategory.CREATURE)
			.sized(0.4F, 1.2F).eyeHeight(1.08F).vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10)
			.build(NomosikiMod.id("goblin_archer").toString()));
	public static final EntityType<HoglinRiderEntity> HOGLIN_RIDER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("hoglin_rider"),
		EntityType.Builder.of(HoglinRiderEntity::new, MobCategory.CREATURE)
			.sized(0.6F, 1.8F).vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10)
			.build(NomosikiMod.id("hoglin_rider").toString()));
	public static final EntityType<GoblinSpiderRiderEntity> GOBLIN_SPIDER_RIDER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("goblin_spider_rider"),
		EntityType.Builder.of(GoblinSpiderRiderEntity::new, MobCategory.CREATURE)
			.sized(0.4F, 1.2F).eyeHeight(1.08F).vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10)
			.build(NomosikiMod.id("goblin_spider_rider").toString()));
	public static final EntityType<SporeRiderEntity> SPORE_RIDER = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("spore_rider"),
		EntityType.Builder.of(SporeRiderEntity::new, MobCategory.CREATURE)
			.sized(0.4F, 1.2F).eyeHeight(1.08F).vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(10)
			.build(NomosikiMod.id("spore_rider").toString()));
	public static final EntityType<BlastFungusEntity> BLAST_FUNGUS = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("blast_fungus"),
		EntityType.Builder.of(BlastFungusEntity::new, MobCategory.CREATURE)
			.sized(0.9F, 1.4F).eyeHeight(1.3F).passengerAttachments(BlastFungusEntity.SEAT_HEIGHT).clientTrackingRange(10)
			.build(NomosikiMod.id("blast_fungus").toString()));

	public static final EntityType<OrcProjectile> ORC_PROJECTILE = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("orc_projectile"),
		EntityType.Builder.<OrcProjectile>of(OrcProjectile::new, MobCategory.MISC)
			.sized(0.35F, 0.35F).noSave().noSummon().clientTrackingRange(12).updateInterval(1)
			.build(NomosikiMod.id("orc_projectile").toString()));

	public static final EntityType<LunarFireball> LUNAR_FIREBALL = Registry.register(
		BuiltInRegistries.ENTITY_TYPE, NomosikiMod.id("lunar_fireball"),
		EntityType.Builder.<LunarFireball>of(LunarFireball::new, MobCategory.MISC)
			.sized(0.45F, 0.45F).noSave().noSummon().clientTrackingRange(8).updateInterval(1)
			.build(NomosikiMod.id("lunar_fireball").toString()));

	private ModEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(NOMOSIK, NomosikEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ARCHER, ArcherEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(KNIGHT, NomosikEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(NOMAD, NomadEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(STAG_ARCHER, NomadEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(RIDING_STAG, RidingStagEntity.createBaseHorseAttributes());
		FabricDefaultAttributeRegistry.register(SAMURAI, SamuraiEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SAMURAI_ARCHER, SamuraiArcherEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SAMURAI_CAVALRY, SamuraiCavalryEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SAMURAI_ARCHER_CAVALRY, SamuraiArcherCavalryEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(BRITISH, BritishEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SPANISH, SpanishEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(NINJA, NinjaEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(MAGE, MageEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(MONK, MonkEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(MONK_ARCHER, MonkArcherEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(MONK_CAVALRY, MonkCavalryEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ARTILLERIST, AshigaruArtilleristEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SPANISH_ARTILLERIST, SpanishArtilleristEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ASHIGARU_MUSKETEER, AshigaruMusketeerEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SAMURAI_MUSKETEER, SamuraiMusketeerEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(BRITISH_MUSKETEER, BritishMusketeerEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(CAPTAIN, CaptainEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(MERMAID, NomosikEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ABYSS_MERMAID, AbyssMermaidEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SOUL_HARVESTER, BossMonsterEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(FIRE_CHAOS, BossMonsterEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(CYCLOPS, OrcBeastEntity.attributes(true));
		FabricDefaultAttributeRegistry.register(GOBLIN_SPIDER, OrcBeastEntity.attributes(false));
		FabricDefaultAttributeRegistry.register(ORC_NOMOSIK, NomosikEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(GOBLIN, NomosikEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(GOBLIN_ARCHER, ArcherEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(HOGLIN_RIDER, NomosikEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(GOBLIN_SPIDER_RIDER, ArcherEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(SPORE_RIDER, NomosikEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(BLAST_FUNGUS, BlastFungusEntity.createAttributes());
		FabricDefaultAttributeRegistry.register(ANCIENT_ENT, ForestSpiritEntity.Kind.ANCIENT_ENT.attributes());
		FabricDefaultAttributeRegistry.register(LUNAR_CHIMERA, ForestSpiritEntity.Kind.LUNAR_CHIMERA.attributes());
		FabricDefaultAttributeRegistry.register(GREAT_HUNT, ForestSpiritEntity.Kind.GREAT_HUNT.attributes());
		FabricDefaultAttributeRegistry.register(FLESH_GOLEM, FleshGolemEntity.createAttributes());
		registerGroundPlacement(NOMOSIK);
		registerGroundPlacement(ARCHER);
		registerGroundPlacement(KNIGHT);
		registerGroundPlacement(NOMAD);
		registerGroundPlacement(SAMURAI);
		registerGroundPlacement(SAMURAI_ARCHER);
		registerGroundPlacement(SAMURAI_CAVALRY);
		registerGroundPlacement(SAMURAI_ARCHER_CAVALRY);
		registerGroundPlacement(BRITISH);
		registerGroundPlacement(SPANISH);
		registerGroundPlacement(NINJA);
		registerGroundPlacement(MONK);
		registerGroundPlacement(MONK_ARCHER);
		registerGroundPlacement(MONK_CAVALRY);
		registerGroundPlacement(ARTILLERIST);
		registerGroundPlacement(SPANISH_ARTILLERIST);
		registerGroundPlacement(ASHIGARU_MUSKETEER);
		registerGroundPlacement(SAMURAI_MUSKETEER);
		registerGroundPlacement(BRITISH_MUSKETEER);
		registerGroundPlacement(CAPTAIN);
		registerGroundPlacement(MERMAID);
		registerGroundPlacement(ABYSS_MERMAID);
		registerGroundPlacement(SOUL_HARVESTER);
		registerGroundPlacement(FIRE_CHAOS);
		registerGroundPlacement(CYCLOPS);
		registerGroundPlacement(GOBLIN_SPIDER);
		registerGroundPlacement(ORC_NOMOSIK);
		registerGroundPlacement(GOBLIN);
		registerGroundPlacement(GOBLIN_ARCHER);
		registerGroundPlacement(HOGLIN_RIDER);
		registerGroundPlacement(GOBLIN_SPIDER_RIDER);
		registerGroundPlacement(SPORE_RIDER);
		registerGroundPlacement(BLAST_FUNGUS);
		registerGroundPlacement(ANCIENT_ENT);
		registerGroundPlacement(LUNAR_CHIMERA);
		registerGroundPlacement(GREAT_HUNT);
		registerGroundPlacement(FLESH_GOLEM);
	}

	private static <T extends net.minecraft.world.entity.Mob> void registerGroundPlacement(EntityType<T> type) {
		SpawnPlacements.register(
			type,
			SpawnPlacementTypes.ON_GROUND,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			(entityType, level, spawnReason, pos, random) -> true);
	}
}
