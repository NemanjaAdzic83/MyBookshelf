package com.personallibrary.utils;

import com.personallibrary.models.Book;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Rules for when book text "matches" (search, duplicate check). Plain Java with no Android dependencies,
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

    /**
     * Duplicate rule used by manual entry, editing and backup import: same title and same author
     * last name, ignoring case, surrounding spaces and diacritics. The first name is not compared.
     */
    public static boolean isSameBook(Book book, String title, String lastName) {
        return sameText(book.getTitle(), title) && sameText(book.getAuthorLastName(), lastName);
    }

    /** "More by this author": same first and last name, ignoring case, surrounding spaces and diacritics. */
    public static boolean isSameAuthor(Book a, Book b) {
        return sameText(a.getAuthorLastName(), b.getAuthorLastName())
                && sameText(a.getAuthorFirstName(), b.getAuthorFirstName());
    }

    /** Same rule as search: case, surrounding spaces and diacritics are ignored ("Andrić" = "andric"). */
    private static boolean sameText(String a, String b) {
        return normalizeForSearch(a).equals(normalizeForSearch(b));
    }
}
