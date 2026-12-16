package com.zkshogun.zkchat.filter;

import java.util.List;

public final class BadWords {
	private static volatile ProfanityFilter filter = new ProfanityFilter(List.of());

	private BadWords() {
	}

	public static void replace(ProfanityFilter next) {
		filter = next == null ? new ProfanityFilter(List.of()) : next;
	}

	public static boolean contains(String message) {
		return filter.containsProfanity(message);
	}
}
