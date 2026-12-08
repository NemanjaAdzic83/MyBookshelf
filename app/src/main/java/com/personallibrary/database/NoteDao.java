package com.personallibrary.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.personallibrary.models.Note;
import java.util.List;

/** Queries for the "notes" table. Called only from BookRepository, on its background thread. */
@Dao
public interface NoteDao {

    @Insert
    long insert(Note note);

    @Update
    void update(Note note);

    @Delete
    void delete(Note note);

    /** Notes of one book, newest first; notes created at the same moment: the later one (higher id) first. */
    @Query("SELECT * FROM notes WHERE book_id = :bookId ORDER BY created_at DESC, id DESC")
    List<Note> getNotesForBook(int bookId);
}
