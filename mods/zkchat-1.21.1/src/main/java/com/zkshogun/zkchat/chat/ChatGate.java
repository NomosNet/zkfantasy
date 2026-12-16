package com.zkshogun.zkchat.chat;

import com.zkshogun.zkchat.filter.BadWords;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;

public final class ChatGate {
	public static final String PROFANITY_DENIED = "Сообщение не отправлено: запрещённые слова.";
	public static final String EMPTY_DENIED = "Сообщение не отправлено.";

	private ChatGate() {
	}

	public static boolean allow(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound params) {
		String text = ChatMessages.text(message);
		if (BadWords.contains(text)) {
			deny(sender, PROFANITY_DENIED);
			return false;
		}
		if (ChatMessages.isEmptyGlobal(text)) {
			deny(sender, EMPTY_DENIED);
			return false;
		}
		return true;
	}

	private static void deny(ServerPlayer sender, String text) {
		sender.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.RED));
	}
}
