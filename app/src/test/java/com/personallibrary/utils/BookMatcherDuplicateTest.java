package com.personallibrary.utils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.personallibrary.models.Book;

import org.junit.Test;

/**
 * Duplicate rule: same title + same author last name. Same author: same first + last name.
 * Both ignore case, surrounding spaces and diacritics (same as search).
 */
public class BookMatcherDuplicateTest {

    private static Book book(String title, String firstName, String lastName) {
        Book b = new Book();
        b.setTitle(title);
        b.setAuthorFirstName(firstName);
        b.setAuthorLastName(lastName);
        return b;
    }

    @Test
    public void isSameBook_sameTitleAndLastName_returnsTrue() {
        assertTrue(BookMatcher.isSameBook(book("The Hobbit", "J. R. R.", "Tolkien"), "The Hobbit", "Tolkien"));
    }

    @Test
    public void isSameBook_ignoresCase() {
        assertTrue(BookMatcher.isSameBook(book("The Hobbit", "J. R. R.", "Tolkien"), "THE HOBBIT", "tolkien"));
    }

    @Test
    public void isSameBook_ignoresSurroundingSpaces() {
        assertTrue(BookMatcher.isSameBook(book("The Hobbit", "J. R. R.", "Tolkien"), "  The Hobbit ", " Tolkien  "));
    }

    @Test
    public void isSameBook_ignoresDiacritics() {
        // typed on a keyboard without local letters: "Andric" is the same author as "Andrić"
        assertTrue(BookMatcher.isSameBook(book("The Bridge on the Drina", "Ivo", "Andrić"),
                "The Bridge on the Drina", "Andric"));
        assertTrue(BookMatcher.isSameBook(book("Čarobnjak", "", "Đurić"), "carobnjak", "Duric"));
    }

    @Test
    public void isSameBook_ignoresFirstName() {
        // only the last name is compared, so "John Tolkien" counts as the same author
        assertTrue(BookMatcher.isSameBook(book("The Hobbit", "John", "Tolkien"), "The Hobbit", "Tolkien"));
    }

    @Test
    public void isSameBook_differentTitle_returnsFalse() {
        assertFalse(BookMatcher.isSameBook(book("The Hobbit", "J. R. R.", "Tolkien"), "The Silmarillion", "Tolkien"));
    }

    @Test
    public void isSameBook_differentLastName_returnsFalse() {
        assertFalse(BookMatcher.isSameBook(book("Foundation", "Isaac", "Asimov"), "Foundation", "Tolkien"));
    }

    @Test
    public void isSameAuthor_sameFirstAndLastNameIgnoringCase_returnsTrue() {
        assertTrue(BookMatcher.isSameAuthor(book("The Hobbit", "J. R. R.", "Tolkien"),
                book("The Silmarillion", "j. r. r. ", "TOLKIEN")));
    }

    @Test
    public void isSameAuthor_ignoresDiacritics() {
        assertTrue(BookMatcher.isSameAuthor(book("Na Drini ćuprija", "Ivo", "Andrić"),
                book("The Bridge on the Drina", "Ivo", "Andric")));
    }

    @Test
    public void isSameAuthor_differentFirstName_returnsFalse() {
        // "more by this author" needs the full name: Christopher Tolkien is a different author
        assertFalse(BookMatcher.isSameAuthor(book("The Hobbit", "J. R. R.", "Tolkien"),
                book("The History of Middle-earth", "Christopher", "Tolkien")));
    }

    @Test
    public void isSameBook_nullIsTreatedAsEmptyText() {
        assertTrue(BookMatcher.isSameBook(book(null, null, null), "", ""));
        assertFalse(BookMatcher.isSameBook(book(null, null, "Tolkien"), "The Hobbit", "Tolkien"));
    }
}
