package com.personallibrary.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Guard tests for the genre list. The genre migration in AppDatabase maps old genres by POSITION,
 * so existing genres must never be reordered or removed (new ones go at the end).
 */
public class GenreConstantsTest {

    @Test
    public void existingGenres_keepTheirPositions() {
        List<String> genres = GenreConstants.ALL_GENRES;

        assertEquals("Novel", genres.get(0));
        assertEquals("Science fiction", genres.get(1));
        assertEquals("Fantasy", genres.get(2));
        assertEquals("Mystery / Thriller", genres.get(3));
        assertEquals("History", genres.get(4));
        assertEquals("Biography", genres.get(5));
        assertEquals("Non-fiction", genres.get(6));
        assertEquals("Technology / IT", genres.get(7));
        assertEquals("Philosophy", genres.get(8));
        assertEquals("Poetry", genres.get(9));
        assertEquals("Travel", genres.get(10));
        assertEquals("Children's", genres.get(11));
    }

    @Test
    public void genres_haveNoDuplicates() {
        Set<String> unique = new HashSet<>(GenreConstants.ALL_GENRES);

        assertEquals(GenreConstants.ALL_GENRES.size(), unique.size());
    }

    @Test
    public void genres_areNotBlank() {
        for (String genre : GenreConstants.ALL_GENRES) {
            assertFalse("Blank genre in the list", genre.trim().isEmpty());
            assertTrue("Genre has extra spaces: '" + genre + "'", genre.equals(genre.trim()));
        }
    }

    // ---------- normalize(): the one rule for "which genre may be stored" ----------

    @Test
    public void normalize_currentName_returnsIt() {
        assertEquals("Fantasy", GenreConstants.normalize("Fantasy"));
        assertEquals("Children's", GenreConstants.normalize("Children's"));
    }

    @Test
    public void normalize_ignoresCaseAndSurroundingSpaces() {
        assertEquals("Fantasy", GenreConstants.normalize("  fantasy "));
        assertEquals("Science fiction", GenreConstants.normalize("SCIENCE FICTION"));
    }

    @Test
    public void normalize_oldSerbianLatinName_returnsCurrentName() {
        assertEquals("Novel", GenreConstants.normalize("Roman"));
        assertEquals("Children's", GenreConstants.normalize("Dječija književnost"));
        assertEquals("Mystery / Thriller", GenreConstants.normalize("misterija / triler"));
    }

    @Test
    public void normalize_oldSerbianCyrillicName_returnsCurrentName() {
        assertEquals("Poetry", GenreConstants.normalize("Поезија"));
        assertEquals("Technology / IT", GenreConstants.normalize("Техника / ИТ"));
    }

    @Test
    public void normalize_unknownName_returnsNull() {
        assertNull(GenreConstants.normalize("Horror"));
        assertNull(GenreConstants.normalize("Novels"));
    }

    @Test
    public void normalize_missingOrBlank_returnsNull() {
        assertNull(GenreConstants.normalize(null));
        assertNull(GenreConstants.normalize(""));
        assertNull(GenreConstants.normalize("   "));
    }

    @Test
    public void oldNameLists_haveOneNamePerCurrentGenre() {
        // old names are matched to ALL_GENRES by position
        assertEquals(GenreConstants.ALL_GENRES.size(), GenreConstants.OLD_LATIN_GENRES.size());
        assertEquals(GenreConstants.ALL_GENRES.size(), GenreConstants.OLD_CYRILLIC_GENRES.size());
    }
}
