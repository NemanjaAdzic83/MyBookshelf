package com.personallibrary.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.personallibrary.models.Book;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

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
}
