package com.personallibrary.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.personallibrary.models.Book;
import com.personallibrary.models.Note;
import com.personallibrary.utils.GenreConstants;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/**
 * Builds a database file as an older app version left it (plain SQL), then opens it through
 * AppDatabase.build() - the same migrations the app uses. Room checks the migrated schema against
 * the entities (Book, Note) and throws if they differ, exactly as the app would crash for a user with an old database.
 *
 * Schemas: v3 and v4 come from Git (Book.java in 8b919c7 and d97fcc6), v5 is app/schemas/.../5.json
 * (v6 = v5 + the notes table, app/schemas/.../6.json).
 * v1 and v2 are not in Git; they are rebuilt from MIGRATION_1_2 (v2 = v1 + genre + rating).
 * Only the test file is used, never the app's own personal_library.db.
 */
@RunWith(AndroidJUnit4.class)
public class MigrationTest {

    private static final String TEST_DB = "migration-test.db";

    // ----- table of each old version, as Room created it for a new install -----
    private static final String CREATE_V1 =
            "CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, "
            + "author_first_name TEXT, author_last_name TEXT, cover_image_path TEXT, "
            + "in_wishlist INTEGER NOT NULL, date_added INTEGER NOT NULL)";
    private static final String CREATE_V2 =
            "CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, "
            + "author_first_name TEXT, author_last_name TEXT, cover_image_path TEXT, "
            + "in_wishlist INTEGER NOT NULL, date_added INTEGER NOT NULL, genre TEXT, "
            + "rating REAL NOT NULL DEFAULT 0.0)";
    private static final String CREATE_V3 =
            "CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, "
            + "author_first_name TEXT, author_last_name TEXT, cover_image_path TEXT, "
            + "in_wishlist INTEGER NOT NULL, date_added INTEGER NOT NULL, genre TEXT)";
    private static final String CREATE_V4 =
            "CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, "
            + "author_first_name TEXT, author_last_name TEXT, cover_image_path TEXT, "
            + "in_wishlist INTEGER NOT NULL, date_added INTEGER NOT NULL, genre TEXT, "
            + "is_read INTEGER NOT NULL DEFAULT 0)";
    // createSql from app/schemas/.../5.json
    private static final String CREATE_V5 =
            "CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT, "
            + "author_first_name TEXT, author_last_name TEXT, cover_image_path TEXT, "
            + "in_wishlist INTEGER NOT NULL, date_added INTEGER NOT NULL, genre TEXT, "
            + "is_read INTEGER NOT NULL DEFAULT 0, publisher TEXT, series TEXT, "
            + "purchase_date INTEGER NOT NULL DEFAULT 0, read_date INTEGER NOT NULL DEFAULT 0)";
    private static final String[] INDICES = {
            "CREATE INDEX index_books_author_last_name ON books(author_last_name)",
            "CREATE INDEX index_books_in_wishlist ON books(in_wishlist)"
    };

    private Context context;
    private AppDatabase db;

    @Before
    public void deleteOldTestFile() {
        context = ApplicationProvider.getApplicationContext();
        assertNotEquals("tests must never touch the app's own database", AppDatabase.DATABASE_NAME, TEST_DB);
        context.deleteDatabase(TEST_DB);
    }

    @After
    public void closeAndDeleteTestFile() {
        if (db != null) db.close();
        context.deleteDatabase(TEST_DB);
    }

    /** Creates TEST_DB as version {@code version} would have: the table, its indices and the version number. */
    private SQLiteDatabase createOldDatabase(int version, String createTable) {
        SQLiteDatabase old = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(TEST_DB), null);
        old.execSQL(createTable);
        for (String index : INDICES) old.execSQL(index);
        old.setVersion(version);   // PRAGMA user_version: tells Room which migrations to run
        return old;
    }

    /** Opens TEST_DB with the app's migrations; the first query triggers migration and schema check. */
    private BookDao openMigrated() {
        db = AppDatabase.build(context, TEST_DB);
        BookDao dao = db.bookDao();
        dao.getAllBooks();
        assertEquals(6, db.getOpenHelper().getReadableDatabase().getVersion());
        return dao;
    }

    /** Columns added in v4 and v5 get "not set" values in migrated books. */
    private static void assertNewColumnsHaveDefaults(Book book) {
        assertNull(book.getPublisher());
        assertNull(book.getSeries());
        assertEquals(0L, book.getPurchaseDate());
        assertEquals(0L, book.getReadDate());
    }

    @Test
    public void migrate1To6_keepsBooks() {
        SQLiteDatabase old = createOldDatabase(1, CREATE_V1);
        old.execSQL("INSERT INTO books (id, title, author_first_name, author_last_name, cover_image_path, in_wishlist, date_added) "
                + "VALUES (7, 'Na Drini ćuprija', 'Ivo', 'Andrić', '/covers/7.jpg', 0, 1000)");
        old.execSQL("INSERT INTO books (id, title, author_first_name, author_last_name, in_wishlist, date_added) "
                + "VALUES (8, 'Dune', 'Frank', 'Herbert', 1, 2000)");
        old.close();

        BookDao dao = openMigrated();

        assertEquals(1, dao.getLibraryCount());
        assertEquals(1, dao.getWishlistCount());
        Book book = dao.getBookById(7);                     // ids are kept
        assertEquals("Na Drini ćuprija", book.getTitle());
        assertEquals("Ivo", book.getAuthorFirstName());
        assertEquals("Andrić", book.getAuthorLastName());
        assertEquals("/covers/7.jpg", book.getCoverImagePath());
        assertEquals(1000L, book.getDateAdded());
        assertNull(book.getGenre());                        // v1 had no genre
        assertFalse(book.isRead());
        assertNewColumnsHaveDefaults(book);
        assertTrue(dao.getBookById(8).isInWishlist());
    }

    @Test
    public void migrate2To6_dropsRatingAndKeepsBooks() {
        SQLiteDatabase old = createOldDatabase(2, CREATE_V2);
        old.execSQL("INSERT INTO books (id, title, author_first_name, author_last_name, in_wishlist, date_added, genre, rating) "
                + "VALUES (3, 'The Hobbit', 'J. R. R.', 'Tolkien', 0, 1000, 'Fantasy', 4.5)");
        old.close();

        BookDao dao = openMigrated();

        Book book = dao.getBookById(3);
        assertEquals("The Hobbit", book.getTitle());
        assertEquals("Tolkien", book.getAuthorLastName());
        assertEquals("Fantasy", book.getGenre());
        assertFalse(book.isInWishlist());
        assertNewColumnsHaveDefaults(book);
        // "rating" is gone: Room's schema check after the migration would fail if the column were still there
    }

    @Test
    public void migrate3To6_keepsBooksAndAddsUnreadStatus() {
        SQLiteDatabase old = createOldDatabase(3, CREATE_V3);
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre) "
                + "VALUES (1, 'Sapiens', 'Harari', 0, 1000, 'History')");
        old.close();

        BookDao dao = openMigrated();

        Book book = dao.getBookById(1);
        assertEquals("Sapiens", book.getTitle());
        assertEquals("History", book.getGenre());
        assertFalse(book.isRead());                         // added in v4 with DEFAULT 0
        assertNewColumnsHaveDefaults(book);
    }

    @Test
    public void migrate4To6_keepsReadStatus() {
        SQLiteDatabase old = createOldDatabase(4, CREATE_V4);
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre, is_read) "
                + "VALUES (1, 'Read book', 'Author', 0, 1000, 'Novel', 1)");
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre, is_read) "
                + "VALUES (2, 'Unread book', 'Author', 0, 2000, 'Novel', 0)");
        old.close();

        BookDao dao = openMigrated();

        assertTrue(dao.getBookById(1).isRead());
        assertFalse(dao.getBookById(2).isRead());
        assertEquals(1, dao.getReadCount());
        assertNewColumnsHaveDefaults(dao.getBookById(1));
    }

    @Test
    public void migrate5To6_keepsBooksAndAddsEmptyNotesTable() {
        SQLiteDatabase old = createOldDatabase(5, CREATE_V5);
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, is_read, "
                + "publisher, purchase_date) VALUES (1, 'Dune', 'Herbert', 0, 1000, 1, 'Ace', 3000)");
        old.close();

        BookDao dao = openMigrated();

        Book book = dao.getBookById(1);
        assertEquals("Dune", book.getTitle());
        assertEquals("Herbert", book.getAuthorLastName());
        assertTrue(book.isRead());
        assertEquals("Ace", book.getPublisher());
        assertEquals(3000L, book.getPurchaseDate());

        NoteDao notes = db.noteDao();
        assertTrue(notes.getNotesForBook(1).isEmpty());

        Note note = new Note();
        note.setBookId(1);
        note.setText("First");
        note.setCreatedAt(10);
        notes.insert(note);
        assertEquals(1, notes.getNotesForBook(1).size());
    }

    @Test
    public void migratedDatabase_acceptsNewBooks() {
        // after the migration the AUTOINCREMENT counter continues, so a new book gets a new id
        SQLiteDatabase old = createOldDatabase(3, CREATE_V3);
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added) "
                + "VALUES (5, 'Old', 'Author', 0, 1000)");
        old.close();
        BookDao dao = openMigrated();

        Book book = new Book();
        book.setTitle("New");
        book.setAuthorLastName("Author");
        long id = dao.insertBook(book);

        assertTrue(id > 5);
        List<Book> all = dao.getAllBooks();
        assertEquals(2, all.size());
    }

    // ---------- 6.3.4: old Serbian genre names -> GenreConstants.ALL_GENRES ----------

    // Written out here on purpose: the test states the expected mapping instead of reusing AppDatabase's arrays
    private static final String[] OLD_LATIN = {
            "Roman", "Naučna fantastika", "Fantazija", "Misterija / Triler",
            "Historija", "Biografija", "Naučna literatura", "Tehnika / IT",
            "Filozofija", "Poezija", "Putopis", "Dječija književnost"
    };
    private static final String[] OLD_CYRILLIC = {
            "Роман", "Научна фантастика", "Фантазија", "Мистерија / Трилер",
            "Хисторија", "Биографија", "Научна литература", "Техника / ИТ",
            "Филозофија", "Поезија", "Путопис", "Дјечија књижевност"
    };

    @Test
    public void openingOldDatabase_convertsEveryOldGenreName() {
        SQLiteDatabase old = createOldDatabase(3, CREATE_V3);
        for (int i = 0; i < OLD_LATIN.length; i++) {
            old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre) "
                    + "VALUES (?, 'Latin', 'A', 0, 1, ?)", new Object[]{100 + i, OLD_LATIN[i]});
            old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre) "
                    + "VALUES (?, 'Cyrillic', 'A', 0, 1, ?)", new Object[]{200 + i, OLD_CYRILLIC[i]});
        }
        old.close();

        BookDao dao = openMigrated();

        List<String> expected = GenreConstants.ALL_GENRES;
        assertEquals("one old name per current genre", expected.size(), OLD_LATIN.length);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(OLD_LATIN[i], expected.get(i), dao.getBookById(100 + i).getGenre());
            assertEquals(OLD_CYRILLIC[i], expected.get(i), dao.getBookById(200 + i).getGenre());
        }
    }

    @Test
    public void openingOldDatabase_leavesCurrentUnknownAndMissingGenresAlone() {
        SQLiteDatabase old = createOldDatabase(3, CREATE_V3);
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre) "
                + "VALUES (1, 'Current', 'A', 0, 1, 'History')");
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre) "
                + "VALUES (2, 'Unknown', 'A', 0, 1, 'Horror')");
        old.execSQL("INSERT INTO books (id, title, author_last_name, in_wishlist, date_added, genre) "
                + "VALUES (3, 'Missing', 'A', 0, 1, NULL)");
        old.close();

        BookDao dao = openMigrated();

        assertEquals("History", dao.getBookById(1).getGenre());
        assertEquals("Horror", dao.getBookById(2).getGenre());
        assertNull(dao.getBookById(3).getGenre());
    }

    @Test
    public void openingCurrentDatabase_alsoConvertsOldGenreNames() {
        // the conversion runs on every open, not only during a migration: a v5 database can still get
        // an old name, e.g. from importing an old backup
        db = AppDatabase.build(context, TEST_DB);
        Book book = new Book();
        book.setTitle("Imported");
        book.setAuthorLastName("A");
        book.setGenre("Poezija");
        int id = (int) db.bookDao().insertBook(book);
        db.close();

        db = AppDatabase.build(context, TEST_DB);

        assertEquals("Poetry", db.bookDao().getBookById(id).getGenre());
    }
}
