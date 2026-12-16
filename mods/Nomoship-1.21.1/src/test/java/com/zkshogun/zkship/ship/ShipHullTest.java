package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.registry.ModTags;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipHullTest {
	@BeforeAll
	static void boot() throws Exception {
		MinecraftBoot.ensure();
		bindHull(Blocks.OAK_PLANKS);
	}

	@Test
	void hullTagAcceptsPlanksAndRejectsStone() {
		assertTrue(ShipAssembler.isHull(Blocks.OAK_PLANKS.defaultBlockState()));
		assertFalse(ShipAssembler.isHull(Blocks.STONE.defaultBlockState()));
		assertFalse(ShipAssembler.isHull(Blocks.BEDROCK.defaultBlockState()));
	}

	private static void bindHull(Block block) throws Exception {
		Holder.Reference<Block> reference = block.builtInRegistryHolder();
		if (reference.is(ModTags.HULL)) {
			return;
		}
		List<TagKey<Block>> next = new ArrayList<>();
		reference.tags().forEach(next::add);
		next.add(ModTags.HULL);
		Method bind = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
		bind.setAccessible(true);
		bind.invoke(reference, next);
	}
}
