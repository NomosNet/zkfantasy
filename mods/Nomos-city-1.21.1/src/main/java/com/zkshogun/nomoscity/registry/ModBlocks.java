package com.zkshogun.nomoscity.registry;

import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.block.ProvinceMarkerBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
	public static final ProvinceMarkerBlock PROVINCE_MARKER = Registry.register(
		BuiltInRegistries.BLOCK,
		NomosCity.id("province_marker"),
		new ProvinceMarkerBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BROWN)
			.strength(2.5F, 6.0F)
			.sound(SoundType.STONE)
			.pushReaction(PushReaction.BLOCK))
	);

	private ModBlocks() {
	}

	public static void register() {
		NomosCity.LOGGER.debug("Registered province marker");
	}
}
