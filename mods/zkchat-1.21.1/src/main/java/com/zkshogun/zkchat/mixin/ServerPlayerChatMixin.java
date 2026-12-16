package com.zkshogun.zkchat.mixin;

import com.zkshogun.zkchat.chat.ChatRoute;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerChatMixin {
	@Inject(
		method = "sendChatMessage(Lnet/minecraft/network/chat/OutgoingChatMessage;ZLnet/minecraft/network/chat/ChatType$Bound;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void zkchat$limitRadius(OutgoingChatMessage message, boolean filtered, ChatType.Bound bound, CallbackInfo ci) {
		if (ci.isCancelled()) {
			return;
		}
		if (!ChatRoute.allows((ServerPlayer) (Object) this)) {
			ci.cancel();
		}
	}
}
