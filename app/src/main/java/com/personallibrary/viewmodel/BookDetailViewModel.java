package com.personallibrary.viewmodel;
import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.personallibrary.models.Book;
import com.personallibrary.models.Note;
import com.personallibrary.repository.BookRepository;
import java.util.List;
public class BookDetailViewModel extends AndroidViewModel {
    private final BookRepository repo;
    private final MutableLiveData<Book>    book      = new MutableLiveData<>();
    private final MutableLiveData<Boolean> opSuccess = new MutableLiveData<>();
    // Other library books by the same author ("More by ..." row and wishlist banner)
    private final MutableLiveData<List<Book>> moreByAuthor = new MutableLiveData<>();
    // Notes of the shown book, newest first
    private final MutableLiveData<List<Note>> notes = new MutableLiveData<>();
    public BookDetailViewModel(@NonNull Application app) { super(app); repo = new BookRepository(app); }
    public LiveData<Book>    getBook()         { return book; }
    public LiveData<Boolean> getOpSuccess()    { return opSuccess; }
    public LiveData<List<Book>> getMoreByAuthor() { return moreByAuthor; }
    public LiveData<List<Note>> getNotes()        { return notes; }

    public void loadBook(int id) {
        repo.getBookById(id, b -> {
            book.setValue(b);
            if (b != null) {
                repo.getOtherLibraryBooksByAuthor(b, moreByAuthor::setValue);
                loadNotes(b.getId());
            }
        });
    }

    private void loadNotes(int bookId) {
        repo.getNotes(bookId, notes::setValue);
    }

    /** New note (id = 0) is added, an existing one is updated; then the list is loaded again. */
    public void saveNote(Note note) {
        if (note.getId() == 0) {
            repo.addNote(note, id -> loadNotes(note.getBookId()));
        } else {
            repo.updateNote(note, ok -> loadNotes(note.getBookId()));
        }
    }

    public void deleteNote(Note note) {
        repo.deleteNote(note, ok -> loadNotes(note.getBookId()));
    }

    public void moveToLibrary()  {
        Book b = book.getValue();
        if (b==null) return;
        repo.moveToLibrary(b.getId(), ok -> opSuccess.setValue(ok));
    }

    public void moveToWishlist(){
        Book b = book.getValue();
        if (b == null) return;
        repo.moveToWishlist(b.getId(), ok -> opSuccess.setValue(ok));
    }
    public void deleteBook()     { Book b = book.getValue(); if (b==null) return; repo.deleteBook(b.getId(),
            ok -> opSuccess.setValue(ok));
    }

    public void toggleRead(){
        Book b = book.getValue();
        if (b == null) return;
        repo.setRead(b.getId(), !b.isRead(), ok -> loadBook(b.getId()));
    }

    public void setReadDate(long date){
        Book b = book.getValue();
        if (b == null) return;
        repo.setReadDate(b.getId(),date, ok -> loadBook(b.getId()));
    }
}