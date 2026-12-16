package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.cannon.ShipGunContainer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class ShipFurnace {
	private static final int LIT_REMAINING = 0;
	private static final int LIT_DURATION = 1;
	private static final int COOK_PROGRESS = 2;
	private static final int COOK_TOTAL = 3;

	private final ShipEntity ship;
	private final Map<BlockPos, Runtime> runtimes = new HashMap<>();

	ShipFurnace(ShipEntity ship) {
		this.ship = ship;
	}

	void forget(BlockPos local) {
		runtimes.remove(local.immutable());
	}

	void forgetAll() {
		runtimes.clear();
	}

	void open(ServerPlayer player, BlockPos local) {
		ShipBlockStorage.Entry entry = ship.storage().entryAt(local);
		if (entry == null || !(entry.state().getBlock() instanceof AbstractFurnaceBlock)) {
			return;
		}
		Runtime runtime = runtime(local);
		if (runtime == null) {
			return;
		}
		BlockState state = entry.state();
		player.openMenu(new MenuProvider() {
			@Override
			public Component getDisplayName() {
				if (state.getBlock() instanceof BlastFurnaceBlock) {
					return Component.translatable("container.blast_furnace");
				}
				if (state.getBlock() instanceof SmokerBlock) {
					return Component.translatable("container.smoker");
				}
				return Component.translatable("container.furnace");
			}

			@Override
			public AbstractContainerMenu createMenu(int id, Inventory inventory, Player user) {
				if (state.getBlock() instanceof BlastFurnaceBlock) {
					return new BlastFurnaceMenu(id, inventory, runtime.items, runtime.data);
				}
				if (state.getBlock() instanceof SmokerBlock) {
					return new SmokerMenu(id, inventory, runtime.items, runtime.data);
				}
				return new FurnaceMenu(id, inventory, runtime.items, runtime.data);
			}
		});
	}

	void tick(ServerLevel level) {
		for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
			if (entry.state().getBlock() instanceof AbstractFurnaceBlock) {
				tickOne(level, entry);
			}
		}
	}

	private void tickOne(ServerLevel level, ShipBlockStorage.Entry entry) {
		Runtime runtime = runtime(entry.local());
		if (runtime == null) {
			return;
		}
		ContainerData data = runtime.data;
		int progressBefore = data.get(COOK_PROGRESS);
		boolean wasLit = data.get(LIT_REMAINING) > 0;
		if (wasLit) {
			data.set(LIT_REMAINING, data.get(LIT_REMAINING) - 1);
		}
		ItemStack input = runtime.items.getItem(0);
		ItemStack fuel = runtime.items.getItem(1);
		ItemStack output = runtime.items.getItem(2);
		Optional<AbstractCookingRecipe> recipe = findRecipe(level, entry.state(), input);
		ItemStack result = recipe.map(value -> value.assemble(new SingleRecipeInput(input), level.registryAccess())).orElse(ItemStack.EMPTY);
		boolean canCook = recipe.isPresent() && canTake(result, output, runtime.items.getMaxStackSize());
		boolean burning = data.get(LIT_REMAINING) > 0;
		if (!burning && canCook && !fuel.isEmpty()) {
			int duration = burnDuration(fuel, entry.state());
			if (duration > 0) {
				consumeFuel(runtime, fuel);
				data.set(LIT_REMAINING, duration);
				data.set(LIT_DURATION, duration);
				burning = true;
			}
		}
		if (burning && canCook) {
			int total = Math.max(1, recipe.get().getCookingTime());
			data.set(COOK_TOTAL, total);
			int progress = data.get(COOK_PROGRESS) + 1;
			if (progress >= total) {
				data.set(COOK_PROGRESS, 0);
				finishCook(runtime, result);
			} else {
				data.set(COOK_PROGRESS, progress);
			}
		} else if (data.get(COOK_PROGRESS) > 0) {
			data.set(COOK_PROGRESS, Math.max(0, data.get(COOK_PROGRESS) - 2));
		}
		if (wasLit || data.get(LIT_REMAINING) > 0 || data.get(COOK_PROGRESS) != progressBefore) {
			save(entry.local(), runtime);
		}
		boolean lit = data.get(LIT_REMAINING) > 0;
		BlockState state = ship.storage().entryAt(entry.local()) == null
				? entry.state()
				: ship.storage().entryAt(entry.local()).state();
		if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) != lit) {
			ShipBlockStorage.Entry current = ship.storage().entryAt(entry.local());
			if (current != null) {
				current.setState(current.state().setValue(BlockStateProperties.LIT, lit));
				ship.syncBlocks();
			}
		}
	}

	private void finishCook(Runtime runtime, ItemStack result) {
		ItemStack output = runtime.items.getItem(2);
		if (output.isEmpty()) {
			runtime.items.setItem(2, result.copy());
		} else {
			output.grow(result.getCount());
			runtime.items.setChanged();
		}
		runtime.items.removeItem(0, 1);
	}

	private void consumeFuel(Runtime runtime, ItemStack fuel) {
		Item item = fuel.getItem();
		ItemStack remainder = item.hasCraftingRemainingItem()
				? new ItemStack(item.getCraftingRemainingItem())
				: ItemStack.EMPTY;
		fuel.shrink(1);
		if (fuel.isEmpty()) {
			runtime.items.setItem(1, remainder);
		} else {
			runtime.items.setChanged();
		}
	}

	private static boolean canTake(ItemStack result, ItemStack output, int maxStack) {
		if (result.isEmpty()) {
			return false;
		}
		if (output.isEmpty()) {
			return true;
		}
		if (!ItemStack.isSameItemSameComponents(output, result)) {
			return false;
		}
		return output.getCount() + result.getCount() <= Math.min(maxStack, output.getMaxStackSize());
	}

	private static int burnDuration(ItemStack fuel, BlockState state) {
		if (fuel.isEmpty()) {
			return 0;
		}
		Object raw = AbstractFurnaceBlockEntity.getFuel().get(fuel.getItem());
		if (!(raw instanceof Integer duration) || duration <= 0) {
			return 0;
		}
		if (!(state.getBlock() instanceof net.minecraft.world.level.block.FurnaceBlock)) {
			duration /= 2;
		}
		return duration;
	}

	private static Optional<AbstractCookingRecipe> findRecipe(ServerLevel level, BlockState state, ItemStack input) {
		if (input.isEmpty()) {
			return Optional.empty();
		}
		SingleRecipeInput recipeInput = new SingleRecipeInput(input);
		RecipeType<? extends AbstractCookingRecipe> type = recipeType(state);
		if (type == RecipeType.SMOKING) {
			return level.getRecipeManager().getRecipeFor(RecipeType.SMOKING, recipeInput, level).map(RecipeHolder::value);
		}
		if (type == RecipeType.BLASTING) {
			return level.getRecipeManager().getRecipeFor(RecipeType.BLASTING, recipeInput, level).map(RecipeHolder::value);
		}
		return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInput, level).map(RecipeHolder::value);
	}

	private static RecipeType<? extends AbstractCookingRecipe> recipeType(BlockState state) {
		if (state.getBlock() instanceof SmokerBlock) {
			return RecipeType.SMOKING;
		}
		if (state.getBlock() instanceof BlastFurnaceBlock) {
			return RecipeType.BLASTING;
		}
		return RecipeType.SMELTING;
	}

	private Runtime runtime(BlockPos local) {
		BlockPos key = local.immutable();
		Runtime existing = runtimes.get(key);
		if (existing != null) {
			return existing;
		}
		ShipBlockStorage.Entry entry = ship.storage().entryAt(key);
		if (entry == null) {
			return null;
		}
		Runtime created = new Runtime(key);
		created.load(entry.blockEntity());
		runtimes.put(key, created);
		return created;
	}

	private void save(BlockPos local, Runtime runtime) {
		ShipBlockStorage.Entry entry = ship.storage().entryAt(local);
		if (entry == null) {
			return;
		}
		CompoundTag tag = entry.blockEntity() == null ? new CompoundTag() : entry.blockEntity().copy();
		tag.put("Items", ShipGunContainer.saveItems(runtime.items, ship.registryAccess()));
		tag.putShort("BurnTime", (short) runtime.data.get(LIT_REMAINING));
		tag.putShort("LitDuration", (short) runtime.data.get(LIT_DURATION));
		tag.putShort("CookTime", (short) runtime.data.get(COOK_PROGRESS));
		tag.putShort("CookTimeTotal", (short) runtime.data.get(COOK_TOTAL));
		entry.setBlockEntity(tag);
	}

	private final class Runtime {
		private final BlockPos local;
		private final SimpleContainerData data = new SimpleContainerData(4);
		private boolean loading;
		private final SimpleContainer items = new SimpleContainer(3) {
			@Override
			public void setChanged() {
				super.setChanged();
				if (!loading) {
					save(local, Runtime.this);
				}
			}
		};

		private Runtime(BlockPos local) {
			this.local = local;
		}

		private void load(CompoundTag tag) {
			if (tag == null) {
				return;
			}
			loading = true;
			ShipGunContainer.loadItems(items, tag, ship.registryAccess());
			int burn = shortOf(tag, "BurnTime", "burn_time");
			int duration = tag.contains("LitDuration") ? tag.getShort("LitDuration") : burn;
			data.set(LIT_REMAINING, burn);
			data.set(LIT_DURATION, Math.max(duration, burn));
			data.set(COOK_PROGRESS, shortOf(tag, "CookTime", "cook_time"));
			data.set(COOK_TOTAL, shortOf(tag, "CookTimeTotal", "cook_time_total"));
			loading = false;
		}

		private static int shortOf(CompoundTag tag, String primary, String alternate) {
			if (tag.contains(primary)) {
				return tag.getShort(primary);
			}
			if (tag.contains(alternate)) {
				return tag.getInt(alternate);
			}
			return 0;
		}
	}
}
