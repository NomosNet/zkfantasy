package com.zkjoin.mixin;

import com.zkjoin.freeze.JoinFreeze;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CommandExecutionC2SPacket;
import net.minecraft.network.packet.c2s.play.CreativeInventoryActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.RequestCommandCompletionsC2SPacket;
import net.minecraft.network.packet.c2s.play.VehicleMoveC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
	@Shadow
	public ServerPlayerEntity player;

	@Inject(method = "onPlayerMove", at = @At("HEAD"), cancellable = true)
	private void zkjoin$blockMove(PlayerMoveC2SPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "onVehicleMove", at = @At("HEAD"), cancellable = true)
	private void zkjoin$blockVehicleMove(VehicleMoveC2SPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "onPlayerAction", at = @At("HEAD"), cancellable = true)
	private void zkjoin$blockAction(PlayerActionC2SPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "onCommandExecution", at = @At("HEAD"), cancellable = true)
	private void zkjoin$blockCommand(CommandExecutionC2SPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "onRequestCommandCompletions", at = @At("HEAD"), cancellable = true)
	private void zkjoin$blockCompletions(RequestCommandCompletionsC2SPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "onClickSlot", at = @At("HEAD"), cancellable = true)
	private void zkjoin$blockClickSlot(ClickSlotC2SPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	@Inject(method = "onCreativeInventoryAction", at = @At("HEAD"), cancellable = true)
	private void zkjoin$blockCreative(CreativeInventoryActionC2SPacket packet, CallbackInfo ci) {
		cancelIfFrozen(ci);
	}

	private void cancelIfFrozen(CallbackInfo ci) {
		if (JoinFreeze.isFrozen(this.player)) {
			ci.cancel();
		}
	}
}
