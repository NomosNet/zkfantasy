package com.zkshogun.zkchat.mixin;

import com.zkshogun.zkchat.chat.ChatMessages;
import com.zkshogun.zkchat.chat.ChatRoute;

import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerList.class, priority = 500)
public class PlayerListChatMixin {
	@Inject(
		method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void zkchat$route(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound bound, CallbackInfo ci) {
		if (ci.isCancelled() || ChatRoute.bypass() || sender == null || !bound.chatType().is(ChatType.CHAT)) {
			return;
		}
		String text = ChatMessages.text(message);
		boolean global = ChatMessages.isGlobal(text);
		PlayerChatMessage outgoing = message;
		if (global) {
			String body = ChatMessages.globalBody(text);
			if (body.isEmpty()) {
				ci.cancel();
				return;
			}
			outgoing = message.withUnsignedContent(Component.literal(body));
		}
		ci.cancel();
		ChatRoute.enter(sender, global);
		ChatRoute.bypass(true);
		try {
			((PlayerList) (Object) this).broadcastChatMessage(outgoing, sender, bound);
		} finally {
			ChatRoute.bypass(false);
			ChatRoute.exit();
		}
	}
}
