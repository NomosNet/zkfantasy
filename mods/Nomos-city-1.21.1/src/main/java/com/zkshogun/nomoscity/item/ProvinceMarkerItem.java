package com.zkshogun.nomoscity.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

public class ProvinceMarkerItem extends BlockItem {
	public ProvinceMarkerItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getPlayer() != null && !context.getPlayer().hasPermissions(2)) {
			if (!context.getLevel().isClientSide) {
				context.getPlayer().sendSystemMessage(Component.translatable("message.nomos-city.admin_only"));
			}
			return InteractionResult.FAIL;
		}
		return super.useOn(context);
	}
}
