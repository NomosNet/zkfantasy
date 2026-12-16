package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.registry.ModBlockEntities;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CannonBlockEntity extends BlockEntity implements WorldlyContainer, ExtendedScreenHandlerFactory<GunRef> {
	private final GunState gun = GunState.cannon();

	public CannonBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CANNON, pos, state);
		gun.setListener(this::setChanged);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, CannonBlockEntity cannon) {
		cannon.gun.tickTimers();
		if (cannon.gun.ready() && level.hasNeighborSignal(pos)) {
			cannon.tryFire(null);
		}
	}

	public static void clientTick(Level level, BlockPos pos, BlockState state, CannonBlockEntity cannon) {
		cannon.gun.tickRecoil();
	}

	public boolean tryFire(Player player) {
		if (level == null) {
			return false;
		}
		return gun.tryFire(level, getBlockState(), worldPosition, null, player, () -> {
			kickBarrels();
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
		});
	}

	private void kickBarrels() {
		if (level == null) {
			return;
		}
		BarrelBlockEntity.kick(level, worldPosition, getBlockState());
	}

	@Override
	public GunRef getScreenOpeningData(ServerPlayer player) {
		return GunRef.world(worldPosition, false);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("block.zk-ship.cannon");
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
		return new ArtilleryMenu(id, inventory, gun, false, gun.elevation(), gun.power(), () -> tryFire(player), gun::setElevation, gun::setPower, () -> stillValid(player));
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		gun.write(tag, registries);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		gun.read(tag, registries);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public int getContainerSize() {
		return gun.getContainerSize();
	}

	@Override
	public boolean isEmpty() {
		return gun.isEmpty();
	}

	@Override
	public ItemStack getItem(int slot) {
		return gun.getItem(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		return gun.removeItem(slot, amount);
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return gun.removeItemNoUpdate(slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		gun.setItem(slot, stack);
	}

	@Override
	public boolean stillValid(Player player) {
		return net.minecraft.world.Container.stillValidBlockEntity(this, player);
	}

	@Override
	public void clearContent() {
		gun.clearContent();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (slot == 0) {
			return stack.is(Items.GUNPOWDER);
		}
		return AmmoType.fromStack(stack) != null;
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return new int[] {0, 1};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
		return true;
	}
}
