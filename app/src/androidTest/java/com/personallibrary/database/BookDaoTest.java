package com.personallibrary.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.personallibrary.models.Book;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Runs the real SQL queries of BookDao on the device, against an empty in-memory database
 * (the app's own personal_library.db is never touched). Every test gets a fresh database.
 */
@RunWith(AndroidJUnit4.class)
public class BookDaoTest {

    private AppDatabase db;
    private BookDao dao;

    @Before
    public void createDatabase() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()   // only in tests: the test waits for the result anyway
                .build();
        dao = db.bookDao();
    }

    @After
    public void closeDatabase() {
        db.close();
    }

    /** Inserts a minimal book and returns its id. dateAdded decides the "newest first" order. */
    private int insert(String title, boolean inWishlist, long dateAdded) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthorLastName("Author");
        book.setInWishlist(inWishlist);
        book.setDateAdded(dateAdded);
        return (int) dao.insertBook(book);
    }

    private static List<String> titles(List<Book> books) {
        List<String> out = new ArrayList<>();
        for (Book b : books) out.add(b.getTitle());
        return out;
    }

    @Test
    public void insertBook_thenGetBookById_returnsSameData() {
        Book book = new Book();
        book.setTitle("The Bridge on the Drina");
        book.setAuthorFirstName("Ivo");
        book.setAuthorLastName("Andrić");
        book.setGenre("Novel");
        book.setInWishlist(false);
        book.setDateAdded(1_000L);

        long id = dao.insertBook(book);
        Book saved = dao.getBookById((int) id);

        assertTrue("insert returns the new row id", id > 0);
        assertNotNull(saved);
        assertEquals("The Bridge on the Drina", saved.getTitle());
        assertEquals("Ivo", saved.getAuthorFirstName());
        assertEquals("Andrić", saved.getAuthorLastName());
        assertEquals("Novel", saved.getGenre());
        assertFalse(saved.isInWishlist());
        assertEquals(1_000L, saved.getDateAdded());
    }

    // ---------- 6.2.2: library and wishlist ----------

    @Test
    public void getRecentLibraryBooks_returnsOnlyLibraryBooksNewestFirst() {
        insert("Old library book", false, 100L);
        insert("Wished book", true, 300L);
        insert("New library book", false, 200L);

        assertEquals(Arrays.asList("New library book", "Old library book"),
                titles(dao.getRecentLibraryBooks()));
    }

    @Test
    public void getRecentLibraryBooks_returnsAtMostTwelveNewest() {
        for (int i = 1; i <= 13; i++) insert("Book " + i, false, i);   // "Book 13" is the newest

        List<Book> recent = dao.getRecentLibraryBooks();

        assertEquals(12, recent.size());
        assertEquals("Book 13", recent.get(0).getTitle());
        assertEquals("Book 2", recent.get(11).getTitle());          // "Book 1", the oldest, is left out
    }

    @Test
    public void getWishlistBooks_returnsOnlyWishlistBooksNewestFirst() {
        insert("Old wish", true, 100L);
        insert("Library book", false, 300L);
        insert("New wish", true, 200L);

        assertEquals(Arrays.asList("New wish", "Old wish"), titles(dao.getWishlistBooks()));
    }

    @Test
    public void counts_countLibraryAndWishlistSeparately() {
        insert("Library 1", false, 1L);
        insert("Library 2", false, 2L);
        insert("Wish 1", true, 3L);

        assertEquals(2, dao.getLibraryCount());
        assertEquals(1, dao.getWishlistCount());
    }

    @Test
    public void emptyDatabase_returnsEmptyListsAndZeroCounts() {
        assertTrue(dao.getRecentLibraryBooks().isEmpty());
        assertTrue(dao.getWishlistBooks().isEmpty());
        assertEquals(0, dao.getLibraryCount());
        assertEquals(0, dao.getWishlistCount());
    }

    // ---------- 6.2.3: moving between wishlist and library ----------

    @Test
    public void moveToLibrary_movesBookAndRefreshesDateAdded() {
        int id = insert("Bought at last", true, 100L);

        dao.moveToLibrary(id, 900L);

        Book moved = dao.getBookById(id);
        assertFalse(moved.isInWishlist());
        assertEquals(900L, moved.getDateAdded());
        // the newest date puts it at the top of the library on the Home screen
        insert("Older library book", false, 500L);
        assertEquals("Bought at last", dao.getRecentLibraryBooks().get(0).getTitle());
    }

    @Test
    public void moveToWishlist_clearsReadStatusAndReadDate() {
        // rule: a wishlist book can never be read (is_read = 0, read_date = 0)
        int id = insert("Added by mistake", false, 100L);
        dao.setRead(id, true, 500L);

        dao.moveToWishlist(id, 900L);

        Book moved = dao.getBookById(id);
        assertTrue(moved.isInWishlist());
        assertFalse(moved.isRead());
        assertEquals(0L, moved.getReadDate());
        assertEquals(900L, moved.getDateAdded());
    }

    @Test
    public void moveToLibraryAndBack_changesOnlyThatBook() {
        int moved = insert("Moved", true, 100L);
        int other = insert("Other wish", true, 200L);

        dao.moveToLibrary(moved, 900L);
        assertEquals(1, dao.getLibraryCount());
        assertEquals(1, dao.getWishlistCount());

        dao.moveToWishlist(moved, 950L);
        assertEquals(0, dao.getLibraryCount());
        assertEquals(2, dao.getWishlistCount());
        assertEquals(200L, dao.getBookById(other).getDateAdded());   // the other book is untouched
    }

    // ---------- 6.2.4: genres ----------

    private void insertWithGenre(String title, String lastName, String genre, boolean inWishlist) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthorLastName(lastName);
        book.setGenre(genre);
        book.setInWishlist(inWishlist);
        dao.insertBook(book);
    }

    @Test
    public void getAllGenres_ignoresGenresThatOnlyWishlistBooksHave() {
        insertWithGenre("Dune", "Herbert", "Science fiction", false);
        insertWithGenre("Wished", "Someone", "Poetry", true);

        // otherwise a "Poetry" chip would open an empty library
        assertEquals(Arrays.asList("Science fiction"), dao.getAllGenres());
    }

    @Test
    public void getAllGenres_ignoresMissingGenre() {
        insertWithGenre("Dune", "Herbert", "Science fiction", false);
        insertWithGenre("No genre (null)", "A", null, false);
        insertWithGenre("No genre (empty)", "B", "", false);   // manual entry saves "" when no chip is chosen

        assertEquals(Arrays.asList("Science fiction"), dao.getAllGenres());
    }

    @Test
    public void getAllGenres_returnsEachGenreOnceSortedAlphabetically() {
        insertWithGenre("The Hobbit", "Tolkien", "Fantasy", false);
        insertWithGenre("Dune", "Herbert", "Science fiction", false);
        insertWithGenre("Sapiens", "Harari", "History", false);
        insertWithGenre("Earthsea", "Le Guin", "Fantasy", false);

        assertEquals(Arrays.asList("Fantasy", "History", "Science fiction"), dao.getAllGenres());
    }

    @Test
    public void getLibraryBooksByGenre_returnsOnlyLibraryBooksOfThatGenreSortedByLastName() {
        insertWithGenre("The Hobbit", "Tolkien", "Fantasy", false);
        insertWithGenre("Earthsea", "Le Guin", "Fantasy", false);
        insertWithGenre("Mistborn", "Sanderson", "Fantasy", true);        // wishlist
        insertWithGenre("Dune", "Herbert", "Science fiction", false);     // other genre

        assertEquals(Arrays.asList("Earthsea", "The Hobbit"),
                titles(dao.getLibraryBooksByGenre("Fantasy")));
    }

    @Test
    public void getLibraryBooksByGenre_unknownGenre_returnsEmptyList() {
        insertWithGenre("The Hobbit", "Tolkien", "Fantasy", false);

        assertTrue(dao.getLibraryBooksByGenre("Poetry").isEmpty());
    }

    // ---------- 6.2.5: read status, update, delete, replace, sorting ----------

    @Test
    public void setRead_marksAndUnmarksBookAsRead() {
        int id = insert("Read me", false, 100L);

        dao.setRead(id, true, 500L);
        assertTrue(dao.getBookById(id).isRead());
        assertEquals(500L, dao.getBookById(id).getReadDate());

        dao.setRead(id, false, 0L);
        assertFalse(dao.getBookById(id).isRead());
        assertEquals(0L, dao.getBookById(id).getReadDate());
    }

    @Test
    public void getReadCount_countsOnlyReadLibraryBooks() {
        int read = insert("Read", false, 1L);
        insert("Unread", false, 2L);
        int wish = insert("Wish", true, 3L);
        dao.setRead(read, true, 10L);
        dao.setRead(wish, true, 10L);   // breaks the wishlist rule on purpose: the query must still ignore it

        assertEquals(1, dao.getReadCount());
    }

    @Test
    public void setReadDate_changesOnlyTheDate() {
        int id = insert("Read me", false, 100L);
        dao.setRead(id, true, 500L);

        dao.setReadDate(id, 700L);

        Book book = dao.getBookById(id);
        assertTrue(book.isRead());
        assertEquals(700L, book.getReadDate());
    }

    @Test
    public void updateBook_savesChangedFields() {
        int id = insert("Typo titel", false, 100L);
        Book book = dao.getBookById(id);
        book.setTitle("Fixed title");
        book.setPublisher("Laguna");
        book.setSeries("Saga");

        dao.updateBook(book);

        Book saved = dao.getBookById(id);
        assertEquals("Fixed title", saved.getTitle());
        assertEquals("Laguna", saved.getPublisher());
        assertEquals("Saga", saved.getSeries());
        assertEquals(100L, saved.getDateAdded());   // fields that were not changed stay the same
    }

    @Test
    public void deleteBook_removesOnlyThatBook() {
        int deleted = insert("Delete me", false, 1L);
        int kept = insert("Keep me", false, 2L);

        dao.deleteBook(dao.getBookById(deleted));

        assertNull(dao.getBookById(deleted));
        assertNotNull(dao.getBookById(kept));
        assertEquals(1, dao.getLibraryCount());
    }

    @Test
    public void insertBook_withExistingId_throwsAndKeepsRow() {
        // insertBook is only for new books: an existing id must not overwrite the row (see BookDao)
        int id = insert("Original", false, 100L);
        Book replacement = dao.getBookById(id);
        replacement.setTitle("Replacement");

        try {
            dao.insertBook(replacement);
            fail("insertBook with an existing id must throw");
        } catch (SQLiteConstraintException expected) {
            // ok
        }

        assertEquals("Original", dao.getBookById(id).getTitle());
        assertEquals(1, dao.getLibraryCount());
    }

    /**
     * SQL sorts only roughly (binary order, so "Č" would come after "Z"); BookRepository sorts the
     * result again with a Serbian Collator. Here only ASCII names are used to check the SQL part.
     */
    @Test
    public void getAllLibraryBooksSortedByAuthor_sortsByLastThenFirstNameWithoutWishlist() {
        insertWithAuthor("Foundation", "Isaac", "Asimov", false);
        insertWithAuthor("Children of Hurin", "J. R. R.", "Tolkien", false);
        insertWithAuthor("Unfinished Tales", "Christopher", "Tolkien", false);
        insertWithAuthor("Dune", "Frank", "Herbert", true);   // wishlist

        assertEquals(Arrays.asList("Foundation", "Unfinished Tales", "Children of Hurin"),
                titles(dao.getAllLibraryBooksSortedByAuthor()));
    }

    @Test
    public void getAllBooks_returnsLibraryAndWishlistSortedByLastNameThenTitle() {
        insertWithAuthor("The Silmarillion", "J. R. R.", "Tolkien", false);
        insertWithAuthor("Dune", "Frank", "Herbert", true);
        insertWithAuthor("The Hobbit", "J. R. R.", "Tolkien", true);

        assertEquals(Arrays.asList("Dune", "The Hobbit", "The Silmarillion"),
                titles(dao.getAllBooks()));
    }

    private void insertWithAuthor(String title, String firstName, String lastName, boolean inWishlist) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthorFirstName(firstName);
        book.setAuthorLastName(lastName);
        book.setInWishlist(inWishlist);
        dao.insertBook(book);
    }
}
