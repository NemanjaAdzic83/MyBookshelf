package com.personallibrary.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.personallibrary.models.Book;
import com.personallibrary.models.BookInfo;
import com.personallibrary.repository.BookRepository;
import com.personallibrary.utils.GoogleBooksApiClient;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * [ISPRAVKA K3] NOVA KLASA.
 *
 * BarcodeScannerActivity je ranije sama pozivala DAO, držala vlastiti ExecutorService i u
 * callback-ima API-ja direktno koristila "binding". Ako bi korisnik napustio ekran dok je
 * zahtjev u toku, binding je već bio null (onDestroy) i aplikacija bi pala sa NullPointerException.
 * Sada se sva logika nalazi ovdje, a Activity samo posmatra LiveData, koji je vezan za životni
 * ciklus i nikad ne isporučuje podatke uništenom ekranu.
 */
public class ScannerViewModel extends AndroidViewModel {

    public enum Type { LOADING, FOUND, NOT_FOUND, ERROR }

    /** 13 digits, or 9 digits + check digit/X; not part of a longer number. */
    private static final Pattern ISBN_PATTERN =
            Pattern.compile("(?<![0-9])([0-9]{13}|[0-9]{9}[0-9Xx])(?![0-9])");

    public static final class ScanState {
        public final Type type;
        public final BookInfo info;     // FOUND
        public final Book existing;     // FOUND (null ako knjiga još nije u kolekciji)
        public final String isbn;       // NOT_FOUND
        public final String message;    // ERROR

        ScanState(Type type, BookInfo info, Book existing, String isbn, String message) {
            this.type = type; this.info = info; this.existing = existing;
            this.isbn = isbn; this.message = message;
        }
    }

    private final BookRepository repo;
    private final GoogleBooksApiClient api = new GoogleBooksApiClient();
    private final MutableLiveData<ScanState> state = new MutableLiveData<>();
    private boolean busy = false;

    public ScannerViewModel(@NonNull Application app) {
        super(app);
        repo = new BookRepository(app);
    }

    public LiveData<ScanState> getState() { return state; }
    public boolean isBusy()               { return busy; }

    /** Poziva se nakon što je dijalog zatvoren - skener smije ponovo čitati kodove. */
    public void scanFinished()  { busy = false; }

    /** Sprječava ponovni prikaz istog dijaloga ako se Activity ponovo kreira. */
    public void consumeState()  { state.setValue(null); }

    public void onCodeScanned(String rawCode) {
        if (busy || rawCode == null) return;
        busy = true;

        final String isbn = extractIsbn(rawCode.trim());
        if (isbn.isEmpty()) {
            state.setValue(new ScanState(Type.NOT_FOUND, null, null, rawCode, null));
            return;
        }

        state.setValue(new ScanState(Type.LOADING, null, null, null, null));
        api.fetchBookByIsbn(isbn, new GoogleBooksApiClient.BookInfoCallback() {
            @Override public void onSuccess(BookInfo info) { lookupExisting(info); }
            @Override public void onError(String msg) {
                state.setValue(new ScanState(Type.ERROR, null, null, null, msg));
            }
            @Override public void onNotFound() {
                state.setValue(new ScanState(Type.NOT_FOUND, null, null, isbn, null));
            }
        });
    }

    private void lookupExisting(BookInfo info) {
        String title = info.getTitle() != null ? info.getTitle() : "";
        String last = info.getAuthorLastName() != null ? info.getAuthorLastName() : "";
        repo.findByTitleAndAuthor(title, last, existing ->
                state.setValue(new ScanState(Type.FOUND, info, existing, null, null)));
    }

    public void saveBook(BookInfo info, boolean wishlist, BookRepository.Callback<Boolean> cb) {
        repo.addBook(info.toBook(wishlist), id -> cb.onResult(id != null && id > 0));
    }

    /**
     * Returns the first ISBN-13 or ISBN-10 found in a barcode, QR code, URL or "ISBN: ..." text,
     * or "" if there is none. Digit groups split by hyphens or spaces are joined first.
     */
    static String extractIsbn(String raw) {
        String joined = raw.replaceAll("(?<=[0-9])[\\s-]+(?=[0-9Xx])", "");
        Matcher matcher = ISBN_PATTERN.matcher(joined);
        return matcher.find() ? matcher.group(1).toUpperCase(Locale.ROOT) : "";
    }

    @Override
    protected void onCleared() { api.shutdown(); }
}
