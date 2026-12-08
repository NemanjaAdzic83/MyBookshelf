package com.personallibrary.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.personallibrary.models.Book;
import com.personallibrary.models.Note;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Runs NoteDao on the device against an empty in-memory database (never personal_library.db),
 * and checks how the notes table reacts to changes of the book it belongs to (foreign key, CASCADE).
 */
@RunWith(AndroidJUnit4.class)
public class NoteDaoTest {

    private AppDatabase db;
    private BookDao books;
    private NoteDao notes;

    @Before
    public void createDatabase() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()   // only in tests
                .build();
        books = db.bookDao();
        notes = db.noteDao();
    }

    @After
    public void closeDatabase() {
        db.close();
    }

    private int insertBook(String title) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthorLastName("Author");
        return (int) books.insertBook(book);
    }

    private int insertNote(int bookId, String text, long createdAt) {
        Note note = new Note();
        note.setBookId(bookId);
        note.setText(text);
        note.setCreatedAt(createdAt);
        return (int) notes.insert(note);
    }

    private List<String> texts(int bookId) {
        List<String> out = new ArrayList<>();
        for (Note n : notes.getNotesForBook(bookId)) out.add(n.getText());
        return out;
    }

    @Test
    public void insertThenGetNotesForBook_returnsSameFields() {
        int bookId = insertBook("Dune");
        Note note = new Note();
        note.setBookId(bookId);
        note.setText("Fear is the mind-killer.\nSecond line");
        note.setPage(45);
        note.setQuote(true);
        note.setCreatedAt(1000L);

        long id = notes.insert(note);
        List<Note> saved = notes.getNotesForBook(bookId);

        assertTrue("insert returns the new row id", id > 0);
        assertEquals(1, saved.size());
        Note n = saved.get(0);
        assertEquals(id, n.getId());
        assertEquals(bookId, n.getBookId());
        assertEquals("Fear is the mind-killer.\nSecond line", n.getText());
        assertEquals(45, n.getPage());
        assertTrue(n.isQuote());
        assertEquals(1000L, n.getCreatedAt());
    }

    @Test
    public void newNote_withoutPageAndQuote_hasNotSetValues() {
        int bookId = insertBook("Dune");
        insertNote(bookId, "Plain", 1);

        Note n = notes.getNotesForBook(bookId).get(0);

        assertEquals(0, n.getPage());
        assertFalse(n.isQuote());
    }

    @Test
    public void getNotesForBook_newestFirst_thenHigherIdFirst() {
        int bookId = insertBook("Dune");
        insertNote(bookId, "oldest", 100);
        insertNote(bookId, "same time, written first", 300);
        insertNote(bookId, "same time, written second", 300);

        assertEquals(Arrays.asList("same time, written second", "same time, written first", "oldest"),
                texts(bookId));
    }

    @Test
    public void getNotesForBook_returnsOnlyThatBooksNotes() {
        int dune = insertBook("Dune");
        int hobbit = insertBook("The Hobbit");
        insertNote(dune, "about Dune", 1);
        insertNote(hobbit, "about The Hobbit", 2);

        assertEquals(Arrays.asList("about Dune"), texts(dune));
        assertEquals(Arrays.asList("about The Hobbit"), texts(hobbit));
        assertTrue(notes.getNotesForBook(999).isEmpty());
    }

    @Test
    public void update_changesTextPageAndQuote_keepsCreatedAt() {
        int bookId = insertBook("Dune");
        insertNote(bookId, "draft", 1000);
        Note note = notes.getNotesForBook(bookId).get(0);

        note.setText("final");
        note.setPage(12);
        note.setQuote(true);
        notes.update(note);

        Note saved = notes.getNotesForBook(bookId).get(0);
        assertEquals("final", saved.getText());
        assertEquals(12, saved.getPage());
        assertTrue(saved.isQuote());
        assertEquals(1000L, saved.getCreatedAt());
    }

    @Test
    public void delete_removesOnlyThatNote() {
        int bookId = insertBook("Dune");
        insertNote(bookId, "keep", 1);
        insertNote(bookId, "remove", 2);
        Note remove = notes.getNotesForBook(bookId).get(0);   // newest = "remove"

        notes.delete(remove);

        assertEquals(Arrays.asList("keep"), texts(bookId));
    }

    @Test
    public void deleteBook_deletesItsNotes() {
        int dune = insertBook("Dune");
        int hobbit = insertBook("The Hobbit");
        insertNote(dune, "about Dune", 1);
        insertNote(dune, "more about Dune", 2);
        insertNote(hobbit, "about The Hobbit", 3);

        books.deleteBook(books.getBookById(dune));

        assertTrue("ON DELETE CASCADE removes the deleted book's notes", notes.getNotesForBook(dune).isEmpty());
        assertEquals(Arrays.asList("about The Hobbit"), texts(hobbit));
    }

    @Test
    public void insertNoteForMissingBook_throws() {
        // the foreign key refuses a note for a book that does not exist (e.g. deleted on another screen);
        // BookRepository.addNote must catch this, otherwise the background thread crashes the app
        int bookId = insertBook("Dune");
        books.deleteBook(books.getBookById(bookId));

        try {
            insertNote(bookId, "orphan", 1);
            fail("a note for a deleted book must be refused");
        } catch (SQLiteConstraintException expected) {
            // ok
        }
        assertTrue(notes.getNotesForBook(bookId).isEmpty());
    }

    @Test
    public void moveBookToWishlistAndBack_keepsNotes() {
        int bookId = insertBook("Dune");
        insertNote(bookId, "keep me", 1);

        books.moveToWishlist(bookId, 10);
        books.moveToLibrary(bookId, 20);

        assertEquals(Arrays.asList("keep me"), texts(bookId));
    }

    @Test
    public void updateBook_keepsNotes() {
        // editing a book in AddBookActivity goes through updateBook (an UPDATE, not delete + insert)
        int bookId = insertBook("Dune");
        insertNote(bookId, "keep me", 1);
        Book book = books.getBookById(bookId);

        book.setTitle("Dune Messiah");
        books.updateBook(book);

        assertEquals(Arrays.asList("keep me"), texts(bookId));
    }

    @Test
    public void insertBookWithExistingId_failsAndKeepsNotes() {
        // With OnConflictStrategy.REPLACE SQLite would delete the old row and insert a new one, and
        // ON DELETE CASCADE would silently delete the book's notes. insertBook must refuse an existing id.
        int bookId = insertBook("Dune");
        insertNote(bookId, "keep me", 1);
        Book book = books.getBookById(bookId);
        book.setTitle("Dune (replaced)");

        try {
            books.insertBook(book);
            fail("insertBook with an existing id must throw");
        } catch (SQLiteConstraintException expected) {
            // ok: the book is not replaced
        }

        assertEquals("Dune", books.getBookById(bookId).getTitle());
        assertEquals(Arrays.asList("keep me"), texts(bookId));
    }
}
