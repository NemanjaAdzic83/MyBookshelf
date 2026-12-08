package com.personallibrary.models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Room entity - table "notes": one observation or quote written about a book.
 * Every note belongs to one book (book_id). When the book is deleted, SQLite deletes its notes
 * (ON DELETE CASCADE), so no orphan notes are left behind.
 */
@Entity(tableName = "notes",
        foreignKeys = @ForeignKey(entity = Book.class,
                parentColumns = "id",
                childColumns = "book_id",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("book_id"))
public class Note {

    @PrimaryKey(autoGenerate = true)
    private int id;

    @ColumnInfo(name = "book_id")
    private int bookId;

    @NonNull
    @ColumnInfo(name = "text")
    private String text = "";

    // 0 = page not entered
    @ColumnInfo(name = "page", defaultValue = "0")
    private int page;

    @ColumnInfo(name = "is_quote", defaultValue = "0")
    private boolean quote;

    // moment the note was created (ms); editing a note does not change it
    @ColumnInfo(name = "created_at")
    private long createdAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    @NonNull
    public String getText() { return text; }
    public void setText(@NonNull String text) { this.text = text; }

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public boolean isQuote() { return quote; }
    public void setQuote(boolean quote) { this.quote = quote; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
