package com.zkshogun.zkchat.filter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ProfanityFilter {
	private static final List<String> SAFE = List.of(
		"блях",
		"бляш"
	).stream().map(ProfanityFilter::normalize).distinct().toList();

	private static final Set<String> TOKEN_START = Set.of(
		"бля",
		"блять",
		"блядь",
		"бляд",
		"сука",
		"суки",
		"суку",
		"суке",
		"пидар",
		"пидор",
		"пидр",
		"пидорас",
		"пидарас"
	).stream().map(ProfanityFilter::normalize).collect(java.util.stream.Collectors.toUnmodifiableSet());

	private final List<String> stems;

	public ProfanityFilter(Collection<String> words) {
		LinkedHashSet<String> unique = new LinkedHashSet<>();
		if (words != null) {
			for (String word : words) {
				String stem = normalize(word);
				if (stem.length() >= 3) {
					unique.add(stem);
				}
			}
		}
		this.stems = List.copyOf(unique);
	}

	public static ProfanityFilter load(InputStream bundled, InputStream extra) throws IOException {
		List<String> words = new ArrayList<>();
		words.addAll(readWords(bundled));
		words.addAll(readWords(extra));
		return new ProfanityFilter(words);
	}

	public static List<String> readWords(InputStream in) throws IOException {
		if (in == null) {
			return List.of();
		}
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			List<String> words = new ArrayList<>();
			String line;
			while ((line = reader.readLine()) != null) {
				if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
					line = line.substring(1);
				}
				String trimmed = line.trim();
				if (trimmed.isEmpty() || trimmed.startsWith("#")) {
					continue;
				}
				words.add(trimmed);
			}
			return words;
		}
	}

	public int size() {
		return this.stems.size();
	}

	public boolean containsProfanity(String raw) {
		if (raw == null || raw.isEmpty() || this.stems.isEmpty()) {
			return false;
		}
		List<String> tokens = tokens(raw);
		for (String token : tokens) {
			if (tokenHits(token)) {
				return true;
			}
		}
		return spansSeveralTokens(tokens);
	}

	public static String normalize(String raw) {
		if (raw == null || raw.isEmpty()) {
			return "";
		}
		String mapped = mapKeepingSeparators(raw);
		StringBuilder letters = new StringBuilder(mapped.length());
		for (int i = 0; i < mapped.length(); i++) {
			char c = mapped.charAt(i);
			if (Character.isLetter(c)) {
				letters.append(c);
			}
		}
		return collapse(letters);
	}

	private boolean tokenHits(String token) {
		for (String stem : this.stems) {
			int from = 0;
			while (from <= token.length() - stem.length()) {
				int at = token.indexOf(stem, from);
				if (at < 0) {
					break;
				}
				if (at > 0 && TOKEN_START.contains(stem)) {
					from = at + 1;
					continue;
				}
				if (!coveredBySafe(token, at, stem.length())) {
					return true;
				}
				from = at + 1;
			}
		}
		return false;
	}

	private boolean spansSeveralTokens(List<String> tokens) {
		if (tokens.size() < 2) {
			return false;
		}
		int[] starts = new int[tokens.size()];
		StringBuilder joined = new StringBuilder();
		int cursor = 0;
		for (int i = 0; i < tokens.size(); i++) {
			starts[i] = cursor;
			joined.append(tokens.get(i));
			cursor += tokens.get(i).length();
		}
		String all = joined.toString();
		for (String stem : this.stems) {
			int from = 0;
			while (from <= all.length() - stem.length()) {
				int at = all.indexOf(stem, from);
				if (at < 0) {
					break;
				}
				int startToken = tokenIndex(starts, at);
				int endToken = tokenIndex(starts, at + stem.length() - 1);
				if (startToken != endToken) {
					return true;
				}
				from = at + 1;
			}
		}
		return false;
	}

	private static List<String> tokens(String raw) {
		String mapped = mapKeepingSeparators(raw);
		List<String> tokens = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (int i = 0; i < mapped.length(); i++) {
			char c = mapped.charAt(i);
			if (Character.isLetter(c)) {
				current.append(c);
			} else if (!current.isEmpty()) {
				tokens.add(collapse(current));
				current.setLength(0);
			}
		}
		if (!current.isEmpty()) {
			tokens.add(collapse(current));
		}
		return tokens;
	}

	private static String mapKeepingSeparators(String raw) {
		String lower = raw.toLowerCase(Locale.forLanguageTag("ru"));
		StringBuilder mapped = new StringBuilder(lower.length());
		for (int i = 0; i < lower.length(); i++) {
			mapped.append(mapChar(lower.charAt(i)));
		}
		return mapped.toString();
	}

	private static char mapChar(char c) {
		return switch (c) {
			case 'a' -> 'а';
			case 'e' -> 'е';
			case 'o', '0' -> 'о';
			case 'p' -> 'р';
			case 'c' -> 'с';
			case 'x' -> 'х';
			case 'y' -> 'у';
			case '3' -> 'з';
			case '4' -> 'ч';
			case '6' -> 'б';
			case 'ё' -> 'е';
			default -> c;
		};
	}

	private static String collapse(CharSequence letters) {
		StringBuilder collapsed = new StringBuilder(letters.length());
		char previous = 0;
		for (int i = 0; i < letters.length(); i++) {
			char c = letters.charAt(i);
			if (collapsed.length() > 0 && c == previous) {
				continue;
			}
			collapsed.append(c);
			previous = c;
		}
		return collapsed.toString();
	}

	private static boolean coveredBySafe(String token, int start, int length) {
		for (String safe : SAFE) {
			int from = 0;
			while (from <= token.length() - safe.length()) {
				int at = token.indexOf(safe, from);
				if (at < 0) {
					break;
				}
				if (start >= at && start + length <= at + safe.length()) {
					return true;
				}
				from = at + 1;
			}
		}
		return false;
	}

	private static int tokenIndex(int[] starts, int charIndex) {
		int found = 0;
		for (int i = 1; i < starts.length; i++) {
			if (starts[i] <= charIndex) {
				found = i;
			} else {
				break;
			}
		}
		return found;
	}
}
