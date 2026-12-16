package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
	public static final TagKey<Block> BUOYANT = TagKey.create(Registries.BLOCK, ZkShip.id("buoyant"));
	public static final TagKey<Block> HULL = TagKey.create(Registries.BLOCK, ZkShip.id("hull"));
	public static final TagKey<Block> CANNON_BARRELS = TagKey.create(Registries.BLOCK, ZkShip.id("cannon_barrels"));

	private ModTags() {
	}
}
