package com.zkcore.mixin;

import com.zkcore.join.JoinFreeze;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
	private void zkcore$blockMove(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "handleMoveVehicle", at = @At("HEAD"), cancellable = true)
	private void zkcore$blockVehicleMove(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
	private void zkcore$blockAction(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "handleChatCommand", at = @At("HEAD"), cancellable = true)
	private void zkcore$blockCommand(ServerboundChatCommandPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "handleCustomCommandSuggestions", at = @At("HEAD"), cancellable = true)
	private void zkcore$blockCompletions(ServerboundCommandSuggestionPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
	private void zkcore$blockClickSlot(ServerboundContainerClickPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"), cancellable = true)
	private void zkcore$blockCreative(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	private void cancelIfFrozen(CallbackInfo ci) {
		if (JoinFreeze.isFrozen(this.player)) {
			ci.cancel();
		}
	}
}
