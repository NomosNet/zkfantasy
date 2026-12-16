package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.BarrelBlockEntity;
import com.zkshogun.zkship.cannon.CannonBlockEntity;
import com.zkshogun.zkship.cannon.MortarBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
	public static BlockEntityType<CannonBlockEntity> CANNON;
	public static BlockEntityType<MortarBlockEntity> MORTAR;
	public static BlockEntityType<BarrelBlockEntity> BARREL;

	private ModBlockEntities() {
	}

	public static void register() {
		CANNON = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				ZkShip.id("cannon"),
				BlockEntityType.Builder.of(CannonBlockEntity::new, ModBlocks.CANNON).build(null));
		MORTAR = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				ZkShip.id("mortar"),
				BlockEntityType.Builder.of(MortarBlockEntity::new, ModBlocks.MORTAR).build(null));
		BARREL = Registry.register(
				BuiltInRegistries.BLOCK_ENTITY_TYPE,
				ZkShip.id("cannon_barrel"),
				BlockEntityType.Builder.of(BarrelBlockEntity::new, ModBlocks.barrels()).build(null));
	}
}
