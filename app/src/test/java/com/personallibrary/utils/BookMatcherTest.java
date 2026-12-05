package com.personallibrary.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Search ignores case, surrounding spaces and diacritics: "Andrić" is found by typing "andric". */
public class BookMatcherTest {

    @Test
    public void lowercasesText() {
        assertEquals("foundation", BookMatcher.normalizeForSearch("FOUNDATION"));
    }

    @Test
    public void removesDiacritics() {
        assertEquals("andric", BookMatcher.normalizeForSearch("Andrić"));
        assertEquals("carobnjak", BookMatcher.normalizeForSearch("Čarobnjak"));
        assertEquals("sesir", BookMatcher.normalizeForSearch("Šešir"));
        assertEquals("zivot", BookMatcher.normalizeForSearch("Život"));
    }

    @Test
    public void replacesDjWithD() {
        // "đ" is a separate letter, not "d" + accent, so Normalizer alone does not remove it
        assertEquals("dorde", BookMatcher.normalizeForSearch("Đorđe"));
    }

    @Test
    public void trimsSurroundingSpaces() {
        assertEquals("selimovic", BookMatcher.normalizeForSearch("  Selimović  "));
    }

    @Test
    public void nullBecomesEmptyString() {
        assertEquals("", BookMatcher.normalizeForSearch(null));
    }
}
