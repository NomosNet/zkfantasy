package com.zkshogun.zkchat.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class ProfanityFilterTest {
	@Test
	void normalizesCaseHomoglyphsSeparatorsAndRepeats() {
		assertEquals("хуй", ProfanityFilter.normalize("х уу й"));
		assertEquals("хуй", ProfanityFilter.normalize("х.у.й"));
		assertEquals("хуй", ProfanityFilter.normalize("ХУЙ"));
		assertEquals("хуй", ProfanityFilter.normalize("xyй"));
		assertEquals("похуй", ProfanityFilter.normalize("п0ХУЙ"));
		assertEquals("блядь", ProfanityFilter.normalize("6лядь"));
		assertEquals("заеб", ProfanityFilter.normalize("заёб"));
	}

	@Test
	void blocksObfuscatedProfanityAndKeepsOrdinaryWords() throws IOException {
		ProfanityFilter filter = bundled();
		assertTrue(filter.containsProfanity("хуй"));
		assertTrue(filter.containsProfanity("х у й"));
		assertTrue(filter.containsProfanity("х.у.й"));
		assertTrue(filter.containsProfanity("хуууй"));
		assertTrue(filter.containsProfanity("!хуй"));
		assertTrue(filter.containsProfanity("привет, п0хуй"));
		assertTrue(filter.containsProfanity("6лядь"));
		assertTrue(filter.containsProfanity("похую"));
		assertFalse(filter.containsProfanity("привет"));
		assertFalse(filter.containsProfanity("оскорблять"));
		assertFalse(filter.containsProfanity("оскорбляет"));
		assertFalse(filter.containsProfanity("употреблять"));
		assertFalse(filter.containsProfanity("расслаблять"));
		assertFalse(filter.containsProfanity("скипидар"));
		assertFalse(filter.containsProfanity("барсука"));
		assertFalse(filter.containsProfanity("бляха"));
		assertFalse(filter.containsProfanity("похуже"));
		assertFalse(filter.containsProfanity("колебание"));
		assertFalse(filter.containsProfanity("колебать"));
		assertTrue(filter.containsProfanity("бар сука"));
	}

	@Test
	void configWordsAreAddedToTheBundledList() throws IOException {
		try (InputStream bundled = resource();
			 InputStream extra = new ByteArrayInputStream("абракадабра\n# комментарий\n".getBytes(StandardCharsets.UTF_8))) {
			ProfanityFilter filter = ProfanityFilter.load(bundled, extra);
			assertTrue(filter.containsProfanity("абракадабра"));
			assertTrue(filter.containsProfanity("хуй"));
			assertFalse(filter.containsProfanity("привет"));
		}
	}

	private static ProfanityFilter bundled() throws IOException {
		try (InputStream in = resource()) {
			return ProfanityFilter.load(in, null);
		}
	}

	private static InputStream resource() {
		InputStream in = ProfanityFilterTest.class.getResourceAsStream("/data/zkchat/badwords.txt");
		if (in == null) {
			throw new IllegalStateException("missing badwords.txt");
		}
		return in;
	}
}
