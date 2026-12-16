package com.zkshogun.zkship.mixin;

import com.zkshogun.zkship.ship.ShipDeck;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ShipDeckMoveMixin {
	@Shadow
	public ServerPlayer player;

	@Shadow
	private double firstGoodX;

	@Shadow
	private double firstGoodY;

	@Shadow
	private double firstGoodZ;

	@Shadow
	private double lastGoodX;

	@Shadow
	private double lastGoodY;

	@Shadow
	private double lastGoodZ;

	@Shadow
	private boolean clientIsFloating;

	@Shadow
	private int aboveGroundTickCount;

	private ServerboundMovePlayerPacket zkship$packet;

	@Inject(method = "tick", at = @At("HEAD"))
	private void zkship$clearFlight(CallbackInfo ci) {
		clearFlight();
	}

	@Inject(method = "handleMovePlayer", at = @At("HEAD"))
	private void zkship$rememberMove(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
		this.zkship$packet = packet;
		clearFlight();
	}

	@Inject(method = "handleMovePlayer", at = @At("RETURN"))
	private void zkship$stayGrounded(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
		clearFlight();
	}

	@Redirect(
			method = "handleMovePlayer",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;teleport(DDDFF)V"))
	private void zkship$keepDeck(ServerGamePacketListenerImpl listener, double x, double y, double z, float yRot, float xRot) {
		ServerboundMovePlayerPacket packet = this.zkship$packet;
		if (packet == null || this.player.isSleeping() || !ShipDeck.trustsMovement(this.player)) {
			listener.teleport(x, y, z, yRot, xRot);
			return;
		}
		double acceptedX = packet.getX(x);
		double acceptedY = packet.getY(y);
		double acceptedZ = packet.getZ(z);
		float acceptedYaw = packet.getYRot(yRot);
		float acceptedPitch = packet.getXRot(xRot);
		this.player.absMoveTo(acceptedX, acceptedY, acceptedZ, acceptedYaw, acceptedPitch);
		this.player.setOnGround(packet.isOnGround());
		this.firstGoodX = acceptedX;
		this.firstGoodY = acceptedY;
		this.firstGoodZ = acceptedZ;
		this.lastGoodX = acceptedX;
		this.lastGoodY = acceptedY;
		this.lastGoodZ = acceptedZ;
		clearFlight();
	}

	private void clearFlight() {
		if (!ShipDeck.trustsMovement(this.player)) {
			return;
		}
		this.clientIsFloating = false;
		this.aboveGroundTickCount = 0;
	}
}
