package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.ArtilleryProjectile;
import com.zkshogun.zkship.ship.CushionSeat;
import com.zkshogun.zkship.ship.ShipEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
	public static final EntityType<ShipEntity> SHIP = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ZkShip.id("ship"),
			EntityType.Builder.<ShipEntity>of(ShipEntity::new, MobCategory.MISC)
					.sized(1.0F, 1.0F)
					.clientTrackingRange(12)
					.updateInterval(1)
					.build("ship"));

	public static final EntityType<CushionSeat> CUSHION_SEAT = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ZkShip.id("cushion_seat"),
			EntityType.Builder.<CushionSeat>of(CushionSeat::new, MobCategory.MISC)
					.sized(0.0F, 0.0F)
					.clientTrackingRange(8)
					.updateInterval(20)
					.fireImmune()
					.build("cushion_seat"));

	public static final EntityType<ArtilleryProjectile> PROJECTILE = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			ZkShip.id("artillery_projectile"),
			EntityType.Builder.<ArtilleryProjectile>of(ArtilleryProjectile::new, MobCategory.MISC)
					.sized(0.5F, 0.5F)
					.clientTrackingRange(8)
					.updateInterval(1)
					.build("artillery_projectile"));

	private ModEntities() {
	}

	public static void register() {
		ZkShip.LOGGER.debug("Registered entities");
	}
}
