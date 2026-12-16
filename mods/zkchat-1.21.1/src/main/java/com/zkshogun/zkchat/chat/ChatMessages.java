package com.zkshogun.zkchat.chat;

import net.minecraft.network.chat.PlayerChatMessage;

public final class ChatMessages {
	private ChatMessages() {
	}

	public static String text(PlayerChatMessage message) {
		String raw = message.signedContent();
		return raw == null ? "" : raw;
	}

	public static boolean isGlobal(String text) {
		return !text.isEmpty() && text.charAt(0) == '!';
	}

	public static String globalBody(String text) {
		return text.substring(1).stripLeading();
	}

	public static boolean isEmptyGlobal(String text) {
		return isGlobal(text) && globalBody(text).isEmpty();
	}
}
