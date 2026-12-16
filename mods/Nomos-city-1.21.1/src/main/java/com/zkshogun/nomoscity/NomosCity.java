package com.zkshogun.nomoscity;

import com.zkshogun.nomoscity.command.ProvinceCommands;
import com.zkshogun.nomoscity.compat.BlueMapCompat;
import com.zkshogun.nomoscity.config.CityConfig;
import com.zkshogun.nomoscity.network.CityNetworking;
import com.zkshogun.nomoscity.province.ProvinceProtection;
import com.zkshogun.nomoscity.province.ProvinceService;
import com.zkshogun.nomoscity.recipe.ModRecipes;
import com.zkshogun.nomoscity.recipe.VanillaArmorBan;
import com.zkshogun.nomoscity.registry.ModBlocks;
import com.zkshogun.nomoscity.registry.ModCreativeTabs;
import com.zkshogun.nomoscity.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NomosCity implements ModInitializer {
	public static final String MOD_ID = "nomos-city";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CityConfig.load();
		BlueMapCompat.init();
		ModBlocks.register();
		ModItems.register();
		ModRecipes.register();
		VanillaArmorBan.register();
		ModCreativeTabs.register();
		CityNetworking.register();
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ProvinceCommands.register(dispatcher));
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer serverPlayer
				&& ProvinceProtection.blocked(serverPlayer, pos, ProvinceProtection.Action.BREAK, state)) {
				return false;
			}
			if (state.is(ModBlocks.PROVINCE_MARKER) && !player.hasPermissions(2)) {
				return false;
			}
			return true;
		});
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			BlockPos clicked = hit.getBlockPos();
			if (ProvinceProtection.blocked(serverPlayer, clicked, ProvinceProtection.Action.USE, world.getBlockState(clicked))) {
				return InteractionResult.FAIL;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (stack.getItem() instanceof BlockItem blockItem) {
				BlockPos place = clicked.relative(hit.getDirection());
				if (!place.equals(clicked) && ProvinceProtection.blocked(
					serverPlayer, place, ProvinceProtection.Action.PLACE, blockItem.getBlock().defaultBlockState())) {
					return InteractionResult.FAIL;
				}
			}
			return InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(ProvinceService::tick);
		LOGGER.info("Nomos-city provinces ready");
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}
}
