package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.cannon.BarrelBlock;
import com.zkshogun.zkship.cannon.CannonBlock;
import com.zkshogun.zkship.cannon.MortarBlock;
import com.zkshogun.zkship.ship.CushionBlock;
import com.zkshogun.zkship.ship.HelmBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
	public static final Block HELM = register("helm", new HelmBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.strength(2.0F)
			.sound(SoundType.WOOD)
			.noOcclusion()));

	public static final Block CANNON = register("cannon", new CannonBlock(metal()));
	public static final Block MORTAR = register("mortar", new MortarBlock(metal()));

	public static final Block BARREL_STRAIGHT = register("cannon_barrel_straight", new BarrelBlock(metal()));

	public static final List<Block> CUSHIONS = cushions();

	private ModBlocks() {
	}

	private static List<Block> cushions() {
		List<Block> blocks = new ArrayList<>();
		for (DyeColor color : DyeColor.values()) {
			blocks.add(register(color.getName() + "_cushion", new CushionBlock(BlockBehaviour.Properties.of()
					.mapColor(color.getMapColor())
					.strength(0.8F)
					.sound(SoundType.WOOL)
					.noOcclusion())));
		}
		return List.copyOf(blocks);
	}

	private static BlockBehaviour.Properties metal() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(4.0F, 6.0F)
				.sound(SoundType.METAL)
				.noOcclusion();
	}

	private static Block register(String name, Block block) {
		return Registry.register(BuiltInRegistries.BLOCK, ZkShip.id(name), block);
	}

	public static void register() {
		ZkShip.LOGGER.debug("Registered blocks");
	}

	public static Block[] barrels() {
		return new Block[] { BARREL_STRAIGHT };
	}
}
