package com.zkshogun.nomoscity.recipe;

import com.zkshogun.nomoscity.province.Coins;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class CoinExchangeRecipe implements CraftingRecipe {
	public enum Mode {
		COMPRESS,
		SPLIT
	}

	private final Mode mode;
	private final Ingredient ingredient;
	private final ItemStack result;
	private final RecipeSerializer<?> serializer;

	public CoinExchangeRecipe(Mode mode, Ingredient ingredient, ItemStack result, RecipeSerializer<?> serializer) {
		this.mode = mode;
		this.ingredient = ingredient;
		this.result = result;
		this.serializer = serializer;
	}

	public Mode mode() {
		return this.mode;
	}

	public Ingredient ingredient() {
		return this.ingredient;
	}

	public ItemStack result() {
		return this.result;
	}

	public int consumed() {
		return this.mode == Mode.COMPRESS ? Coins.EXCHANGE : 1;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		ItemStack found = null;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			if (found != null || !this.ingredient.test(stack)) {
				return false;
			}
			found = stack;
		}
		if (found == null) {
			return false;
		}
		if (this.mode == Mode.COMPRESS) {
			return found.getCount() >= Coins.EXCHANGE;
		}
		return found.getCount() >= 1 && (found.getCount() < Coins.EXCHANGE || !Coins.canCompress(found));
	}

	@Override
	public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
		return this.result.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return width * height >= 1;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries) {
		return this.result;
	}

	@Override
	public NonNullList<Ingredient> getIngredients() {
		NonNullList<Ingredient> list = NonNullList.create();
		list.add(this.ingredient);
		return list;
	}

	@Override
	public boolean isSpecial() {
		return this.mode == Mode.COMPRESS;
	}

	@Override
	public CraftingBookCategory category() {
		return CraftingBookCategory.MISC;
	}

	@Override
	public RecipeSerializer<?> getSerializer() {
		return this.serializer;
	}
}
