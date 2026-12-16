package com.zkshogun.nomoscity.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.recipe.CoinExchangeRecipe.Mode;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipes {
	public static final RecipeSerializer<CoinExchangeRecipe> COIN_COMPRESS = register("coin_compress", Mode.COMPRESS);
	public static final RecipeSerializer<CoinExchangeRecipe> COIN_SPLIT = register("coin_split", Mode.SPLIT);

	private ModRecipes() {
	}

	private static RecipeSerializer<CoinExchangeRecipe> register(String name, Mode mode) {
		RecipeSerializer<CoinExchangeRecipe>[] holder = new RecipeSerializer[1];
		MapCodec<CoinExchangeRecipe> codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(CoinExchangeRecipe::ingredient),
			ItemStack.CODEC.fieldOf("result").forGetter(CoinExchangeRecipe::result)
		).apply(instance, (ingredient, result) -> new CoinExchangeRecipe(mode, ingredient, result, holder[0])));
		StreamCodec<RegistryFriendlyByteBuf, CoinExchangeRecipe> stream = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, CoinExchangeRecipe::ingredient,
			ItemStack.STREAM_CODEC, CoinExchangeRecipe::result,
			(ingredient, result) -> new CoinExchangeRecipe(mode, ingredient, result, holder[0])
		);
		RecipeSerializer<CoinExchangeRecipe> serializer = new RecipeSerializer<>() {
			@Override
			public MapCodec<CoinExchangeRecipe> codec() {
				return codec;
			}

			@Override
			public StreamCodec<RegistryFriendlyByteBuf, CoinExchangeRecipe> streamCodec() {
				return stream;
			}
		};
		holder[0] = serializer;
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, NomosCity.id(name), serializer);
		return serializer;
	}

	public static void register() {
		NomosCity.LOGGER.debug("Registered coin recipes");
	}
}
