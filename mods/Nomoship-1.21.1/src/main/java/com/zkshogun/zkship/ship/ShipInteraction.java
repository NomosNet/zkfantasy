package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.cannon.ArtilleryMenu;
import com.zkshogun.zkship.cannon.CannonBlock;
import com.zkshogun.zkship.cannon.GunRef;
import com.zkshogun.zkship.cannon.MortarBlock;
import com.zkshogun.zkship.cannon.ShipGunContainer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

final class ShipInteraction {
	private static final int BUTTON_TICKS = 20;

	private final ShipEntity ship;
	private final ShipFurnace furnace;
	private final Map<BlockPos, SimpleContainer> containers = new HashMap<>();
	private final Map<BlockPos, Integer> buttons = new HashMap<>();
	private final Map<BlockPos, UUID> sleepers = new HashMap<>();

	ShipInteraction(ShipEntity ship) {
		this.ship = ship;
		this.furnace = new ShipFurnace(ship);
	}

	InteractionResult useOrPlace(Player player, InteractionHand hand, ShipRaycast.Hit hit) {
		ItemStack held = player.getItemInHand(hand);
		if (held.getItem() instanceof BlockItem blockItem) {
			return placeBlock(player, blockItem, hit) ? InteractionResult.CONSUME : InteractionResult.PASS;
		}
		return useBlock(player, hit) ? InteractionResult.CONSUME : InteractionResult.PASS;
	}

	void tickServer() {
		if (!(ship.level() instanceof ServerLevel level)) {
			return;
		}
		tickButtons();
		furnace.tick(level);
		tickSleepers(level);
	}

	void forget(BlockPos local) {
		BlockPos key = local.immutable();
		containers.remove(key);
		buttons.remove(key);
		furnace.forget(key);
		if (sleepers.remove(key) != null) {
			clearOccupied(key);
			return;
		}
		List<BlockPos> heads = new ArrayList<>();
		for (BlockPos headPos : sleepers.keySet()) {
			ShipBlockStorage.Entry head = ship.storage().entryAt(headPos);
			if (head == null || !head.state().hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
				continue;
			}
			BlockPos foot = headPos.relative(head.state().getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite());
			if (foot.equals(key)) {
				heads.add(headPos);
			}
		}
		for (BlockPos headPos : heads) {
			clearOccupied(headPos);
			sleepers.remove(headPos);
		}
	}

	void forgetAll() {
		containers.clear();
		buttons.clear();
		sleepers.clear();
		furnace.forgetAll();
	}

	private boolean placeBlock(Player player, BlockItem blockItem, ShipRaycast.Hit hit) {
		Block block = blockItem.getBlock();
		if (!ShipAssembler.isHull(block.defaultBlockState())) {
			return false;
		}
		BlockPos target = hit.local().relative(hit.face());
		if (!canOccupy(target)) {
			return false;
		}
		float localYaw = Mth.wrapDegrees(player.getYRot() - ship.getYRot());
		BlockState state = ShipPlacement.placedState(
				block,
				player.getItemInHand(InteractionHand.MAIN_HAND),
				hit.face(),
				localYaw,
				hit.localHit(),
				hit.local(),
				target,
				ship.storage());
		if (state == null) {
			return false;
		}
		List<BlockPos> cells = new ArrayList<>();
		List<BlockState> states = new ArrayList<>();
		cells.add(target);
		states.add(state);
		if (block instanceof DoorBlock) {
			BlockPos above = target.above();
			if (!canOccupy(above)) {
				return false;
			}
			states.set(0, state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
			cells.add(above);
			states.add(state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
		} else if (block instanceof BedBlock) {
			Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
			BlockPos head = target.relative(facing);
			if (!canOccupy(head)) {
				return false;
			}
			states.set(0, state.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
			cells.add(head);
			states.add(state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
		}
		if (ship.storage().size() + cells.size() > ShipAssembler.MAX_BLOCKS) {
			return false;
		}
		for (int i = 0; i < cells.size(); i++) {
			ship.storage().put(cells.get(i), states.get(i), null);
		}
		ShipLamps.refresh(ship.storage());
		if (!player.getAbilities().instabuild) {
			player.getItemInHand(InteractionHand.MAIN_HAND).shrink(1);
		}
		ship.refreshHull();
		ship.syncBlocks();
		return true;
	}

	private boolean canOccupy(BlockPos target) {
		if (ship.storage().contains(target)) {
			return false;
		}
		return Math.abs(target.getX()) <= ShipAssembler.MAX_HORIZONTAL
				&& Math.abs(target.getZ()) <= ShipAssembler.MAX_HORIZONTAL
				&& target.getY() >= -4
				&& target.getY() <= ShipAssembler.MAX_VERTICAL;
	}

	private boolean useBlock(Player player, ShipRaycast.Hit hit) {
		ShipBlockStorage.Entry entry = ship.storage().entryAt(hit.local());
		if (entry == null || !(player instanceof ServerPlayer serverPlayer)) {
			return false;
		}
		BlockState state = entry.state();
		Block block = state.getBlock();
		if (block instanceof CannonBlock || block instanceof MortarBlock) {
			openGun(serverPlayer, hit.local(), block instanceof MortarBlock);
			return true;
		}
		if (block instanceof CraftingTableBlock) {
			serverPlayer.openMenu(new MenuProvider() {
				@Override
				public Component getDisplayName() {
					return Component.translatable("container.crafting");
				}

				@Override
				public AbstractContainerMenu createMenu(int id, Inventory inventory, Player user) {
					return new CraftingMenu(id, inventory);
				}
			});
			return true;
		}
		if (block instanceof ChestBlock || block instanceof net.minecraft.world.level.block.BarrelBlock) {
			openStoredContainer(serverPlayer, hit.local(), 27, block.getName());
			return true;
		}
		if (block instanceof AbstractFurnaceBlock) {
			furnace.open(serverPlayer, hit.local());
			return true;
		}
		if (block instanceof LeverBlock) {
			toggle(hit.local(), state, BlockStateProperties.POWERED);
			return true;
		}
		if (block instanceof DoorBlock) {
			toggleDoor(hit.local(), state);
			return true;
		}
		if (block instanceof TrapDoorBlock) {
			toggle(hit.local(), state, BlockStateProperties.OPEN);
			return true;
		}
		if (block instanceof ButtonBlock) {
			pressButton(hit.local(), state);
			return true;
		}
		if (block instanceof BedBlock) {
			sleep(serverPlayer, hit.local(), state);
			return true;
		}
		if (block instanceof CushionBlock) {
			if (player.isShiftKeyDown()) {
				return false;
			}
			ship.mountCushion(player, hit.local());
			return true;
		}
		return false;
	}

	private void toggle(BlockPos local, BlockState state, net.minecraft.world.level.block.state.properties.BooleanProperty property) {
		if (!state.hasProperty(property)) {
			return;
		}
		writeState(local, state.setValue(property, !state.getValue(property)));
		ShipLamps.refresh(ship.storage());
		ship.syncBlocks();
	}

	private void toggleDoor(BlockPos local, BlockState state) {
		if (!state.hasProperty(BlockStateProperties.OPEN) || !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return;
		}
		boolean open = !state.getValue(BlockStateProperties.OPEN);
		writeState(local, state.setValue(BlockStateProperties.OPEN, open));
		DoubleBlockHalf half = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
		BlockPos otherPos = half == DoubleBlockHalf.LOWER ? local.above() : local.below();
		ShipBlockStorage.Entry other = ship.storage().entryAt(otherPos);
		if (other != null
				&& other.state().getBlock() == state.getBlock()
				&& other.state().hasProperty(BlockStateProperties.OPEN)) {
			other.setState(other.state().setValue(BlockStateProperties.OPEN, open));
		}
		ship.syncBlocks();
	}

	private void pressButton(BlockPos local, BlockState state) {
		if (!state.hasProperty(BlockStateProperties.POWERED)) {
			return;
		}
		writeState(local, state.setValue(BlockStateProperties.POWERED, true));
		buttons.put(local.immutable(), BUTTON_TICKS);
		ShipLamps.refresh(ship.storage());
		ship.syncBlocks();
	}

	private void tickButtons() {
		if (buttons.isEmpty()) {
			return;
		}
		boolean changed = false;
		Iterator<Map.Entry<BlockPos, Integer>> iterator = buttons.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<BlockPos, Integer> pressed = iterator.next();
			int left = pressed.getValue() - 1;
			if (left > 0) {
				pressed.setValue(left);
				continue;
			}
			iterator.remove();
			ShipBlockStorage.Entry entry = ship.storage().entryAt(pressed.getKey());
			if (entry != null && entry.state().hasProperty(BlockStateProperties.POWERED)) {
				entry.setState(entry.state().setValue(BlockStateProperties.POWERED, false));
				changed = true;
			}
		}
		if (changed) {
			ShipLamps.refresh(ship.storage());
			ship.syncBlocks();
		}
	}

	private void sleep(ServerPlayer player, BlockPos local, BlockState state) {
		if (!(ship.level() instanceof ServerLevel level)) {
			return;
		}
		if (!level.dimensionType().bedWorks()) {
			player.displayClientMessage(Component.translatable("block.minecraft.bed.not_possible_now"), true);
			return;
		}
		if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) || !state.hasProperty(BlockStateProperties.BED_PART)) {
			return;
		}
		Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
		boolean head = state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
		BlockPos headPos = head ? local : local.relative(facing);
		BlockPos footPos = head ? local.relative(facing.getOpposite()) : local;
		ShipBlockStorage.Entry headEntry = ship.storage().entryAt(headPos);
		ShipBlockStorage.Entry footEntry = ship.storage().entryAt(footPos);
		if (headEntry == null || footEntry == null) {
			return;
		}
		if (!headEntry.state().hasProperty(BlockStateProperties.OCCUPIED)
				|| !footEntry.state().hasProperty(BlockStateProperties.OCCUPIED)) {
			return;
		}
		if (headEntry.state().getValue(BlockStateProperties.OCCUPIED)
				|| footEntry.state().getValue(BlockStateProperties.OCCUPIED)) {
			return;
		}
		headEntry.setState(headEntry.state().setValue(BlockStateProperties.OCCUPIED, true));
		footEntry.setState(footEntry.state().setValue(BlockStateProperties.OCCUPIED, true));
		Vec3 world = ship.blockCenterWorld(headPos);
		BlockPos worldPos = BlockPos.containing(world);
		player.startSleeping(worldPos);
		player.setRespawnPosition(level.dimension(), worldPos, player.getYRot(), false, true);
		sleepers.put(headPos.immutable(), player.getUUID());
		ship.syncBlocks();
	}

	private void tickSleepers(ServerLevel level) {
		if (sleepers.isEmpty()) {
			return;
		}
		boolean changed = false;
		Iterator<Map.Entry<BlockPos, UUID>> iterator = sleepers.entrySet().iterator();
		while (iterator.hasNext()) {
			Map.Entry<BlockPos, UUID> sleeper = iterator.next();
			Player player = level.getPlayerByUUID(sleeper.getValue());
			ShipBlockStorage.Entry head = ship.storage().entryAt(sleeper.getKey());
			if (player == null || !player.isSleeping() || head == null) {
				clearOccupied(sleeper.getKey());
				iterator.remove();
				changed = true;
			}
		}
		if (changed) {
			ship.syncBlocks();
		}
	}

	private void clearOccupied(BlockPos headPos) {
		ShipBlockStorage.Entry head = ship.storage().entryAt(headPos);
		if (head == null || !head.state().hasProperty(BlockStateProperties.OCCUPIED)) {
			return;
		}
		Direction facing = head.state().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
				? head.state().getValue(BlockStateProperties.HORIZONTAL_FACING)
				: Direction.NORTH;
		head.setState(head.state().setValue(BlockStateProperties.OCCUPIED, false));
		ShipBlockStorage.Entry foot = ship.storage().entryAt(headPos.relative(facing.getOpposite()));
		if (foot != null && foot.state().hasProperty(BlockStateProperties.OCCUPIED)) {
			foot.setState(foot.state().setValue(BlockStateProperties.OCCUPIED, false));
		}
	}

	private void writeState(BlockPos local, BlockState state) {
		ShipBlockStorage.Entry entry = ship.storage().entryAt(local);
		if (entry != null) {
			entry.setState(state);
		}
	}

	private void openGun(ServerPlayer player, BlockPos local, boolean mortar) {
		player.openMenu(new ExtendedScreenHandlerFactory<GunRef>() {
			@Override
			public GunRef getScreenOpeningData(ServerPlayer serverPlayer) {
				return new GunRef(true, ship.getId(), local, mortar);
			}

			@Override
			public Component getDisplayName() {
				return mortar
						? Component.translatable("block.zk-ship.mortar")
						: Component.translatable("block.zk-ship.cannon");
			}

			@Override
			public AbstractContainerMenu createMenu(int id, Inventory inventory, Player user) {
				return ArtilleryMenu.forShip(id, inventory, ship, local, mortar);
			}
		});
	}

	private void openStoredContainer(ServerPlayer player, BlockPos local, int size, Component title) {
		SimpleContainer container = containerAt(local, size);
		if (container == null) {
			return;
		}
		player.openMenu(new MenuProvider() {
			@Override
			public Component getDisplayName() {
				return title;
			}

			@Override
			public AbstractContainerMenu createMenu(int id, Inventory inventory, Player user) {
				return ChestMenu.threeRows(id, inventory, container);
			}
		});
	}

	private SimpleContainer containerAt(BlockPos local, int size) {
		BlockPos key = local.immutable();
		SimpleContainer existing = containers.get(key);
		if (existing != null && existing.getContainerSize() == size) {
			return existing;
		}
		ShipBlockStorage.Entry entry = ship.storage().entryAt(key);
		if (entry == null) {
			return null;
		}
		boolean[] loading = { true };
		SimpleContainer created = new SimpleContainer(size) {
			@Override
			public void setChanged() {
				super.setChanged();
				if (loading[0]) {
					return;
				}
				ShipBlockStorage.Entry current = ship.storage().entryAt(key);
				if (current == null) {
					return;
				}
				CompoundTag tag = current.blockEntity() == null ? new CompoundTag() : current.blockEntity().copy();
				tag.put("Items", ShipGunContainer.saveItems(this, ship.registryAccess()));
				current.setBlockEntity(tag);
				ship.syncBlocks();
			}
		};
		if (entry.blockEntity() != null && entry.blockEntity().contains("Items")) {
			ShipGunContainer.loadItems(created, entry.blockEntity(), ship.registryAccess());
		}
		loading[0] = false;
		containers.put(key, created);
		return created;
	}
}
