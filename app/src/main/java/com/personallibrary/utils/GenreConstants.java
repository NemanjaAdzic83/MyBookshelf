package com.personallibrary.utils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The genres a book may have, and the one rule for turning any genre text into one of them.
 * Plain Java with no Android dependencies, so it is tested with local unit tests.
 */
public final class GenreConstants {

    private GenreConstants() {
    }

    // New genres must be appended at the END of the list (old names below are matched by position).
    public static final List<String> ALL_GENRES = Collections.unmodifiableList(Arrays.asList(
        "Novel", "Science fiction", "Fantasy", "Mystery / Thriller",
        "History", "Biography", "Non-fiction", "Technology / IT",
        "Philosophy", "Poetry", "Travel", "Children's"
    ));

    // Earlier app versions stored genre names in Serbian. Same order as ALL_GENRES.
    public static final List<String> OLD_LATIN_GENRES = Collections.unmodifiableList(Arrays.asList(
        "Roman", "Naučna fantastika", "Fantazija", "Misterija / Triler",
        "Historija", "Biografija", "Naučna literatura", "Tehnika / IT",
        "Filozofija", "Poezija", "Putopis", "Dječija književnost"
    ));
    public static final List<String> OLD_CYRILLIC_GENRES = Collections.unmodifiableList(Arrays.asList(
        "Роман", "Научна фантастика", "Фантазија", "Мистерија / Трилер",
        "Хисторија", "Биографија", "Научна литература", "Техника / ИТ",
        "Филозофија", "Поезија", "Путопис", "Дјечија књижевност"
    ));

    /**
     * Returns the genre from ALL_GENRES that {@code genre} means - a current or an old Serbian name,
     * ignoring case and surrounding spaces - or null if it is missing, blank or unknown.
     * "fantasy " -> "Fantasy", "Поезија" -> "Poetry", "Horror" -> null.
     */
    public static String normalize(String genre) {
        if (genre == null) return null;
        String g = genre.trim();
        if (g.isEmpty()) return null;
        for (int i = 0; i < ALL_GENRES.size(); i++) {
            if (g.equalsIgnoreCase(ALL_GENRES.get(i))
                    || g.equalsIgnoreCase(OLD_LATIN_GENRES.get(i))
                    || g.equalsIgnoreCase(OLD_CYRILLIC_GENRES.get(i))) {
                return ALL_GENRES.get(i);
            }
        }
        return null;
    }
}
