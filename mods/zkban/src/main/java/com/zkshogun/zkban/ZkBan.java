package com.zkshogun.zkban;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZkBan implements ModInitializer {
	public static final String MOD_ID = "zkban";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final Component FLINT_DENIED = Component.literal("Зажигалкой поджигать нельзя");
	private static final Component LAVA_DENIED = Component.literal("Лаву разливать нельзя");

	@Override
	public void onInitialize() {
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.FLINT_AND_STEEL)) {
				return InteractionResult.PASS;
			}
			if (!world.isClientSide()) {
				player.displayClientMessage(FLINT_DENIED, true);
			}
			return InteractionResult.FAIL;
		});

		UseItemCallback.EVENT.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.LAVA_BUCKET)) {
				return InteractionResultHolder.pass(stack);
			}
			if (!world.isClientSide()) {
				player.displayClientMessage(LAVA_DENIED, true);
			}
			return InteractionResultHolder.fail(stack);
		});

		LOGGER.info("Flint and steel and lava placement are blocked");
	}
}
