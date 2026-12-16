package com.zkshogun.nomoscity.mixin;

import com.zkshogun.nomoscity.province.Coins;
import com.zkshogun.nomoscity.recipe.CoinExchangeRecipe;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
	@Shadow
	@Final
	private CraftingContainer craftSlots;

	@Shadow
	protected abstract void checkTakeAchievements(ItemStack stack);

	@Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
	private void nomosCity$compressCoins(Player player, ItemStack stack, CallbackInfo ci) {
		Optional<RecipeHolder<CraftingRecipe>> found = player.level().getRecipeManager().getRecipeFor(
			RecipeType.CRAFTING,
			this.craftSlots.asCraftInput(),
			player.level()
		);
		if (found.isEmpty() || !(found.get().value() instanceof CoinExchangeRecipe recipe) || recipe.mode() != CoinExchangeRecipe.Mode.COMPRESS) {
			return;
		}
		int slot = -1;
		for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
			if (this.craftSlots.getItem(i).isEmpty()) {
				continue;
			}
			if (slot != -1) {
				return;
			}
			slot = i;
		}
		if (slot < 0) {
			return;
		}
		ItemStack grid = this.craftSlots.getItem(slot);
		if (grid.getCount() < Coins.EXCHANGE) {
			return;
		}
		this.checkTakeAchievements(stack);
		grid.shrink(Coins.EXCHANGE);
		ci.cancel();
	}
}
