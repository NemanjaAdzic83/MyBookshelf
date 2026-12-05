package com.personallibrary.utils;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Rules for when book text "matches" (search). Plain Java with no Android dependencies,
 * so it can be tested with local unit tests.
 */
public final class BookMatcher {

    private BookMatcher() {
    }

    /**
     * "Čarobnjak" -> "carobnjak", "Andrić" -> "andric", "Đorđe" -> "dorde" (search without diacritics).
     */
    public static String normalizeForSearch(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        t = t.replaceAll("\\p{M}+", "");
        return t.replace('đ', 'd');
    }
}
