package com.zkshogun.zkship.ship;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ShipLamps {
	private ShipLamps() {
	}

	public static void refresh(ShipBlockStorage storage) {
		for (ShipBlockStorage.Entry entry : storage.entries()) {
			BlockState state = entry.state();
			if (!state.is(Blocks.REDSTONE_LAMP) || !state.hasProperty(BlockStateProperties.LIT)) {
				continue;
			}
			boolean lit = ShipSignal.powered(storage, entry.local());
			if (state.getValue(BlockStateProperties.LIT) != lit) {
				entry.setState(state.setValue(BlockStateProperties.LIT, lit));
			}
		}
	}
}
