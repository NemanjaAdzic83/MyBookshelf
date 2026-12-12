package com.personallibrary.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.personallibrary.models.Book;
import com.personallibrary.repository.BookRepository;
import com.personallibrary.utils.BookCalendar;

import java.util.Calendar;
import java.util.List;

/**
 * State of the calendar screen: which mode (purchased / read), which month is shown, and the
 * library books grouped by BookCalendar. Books are loaded once (and again on reload());
 * changing the mode or the month needs no database call.
 * Survives rotation, like every ViewModel. The month and mode are also kept in a SavedStateHandle,
 * so they survive process death too (Android kills the app in the background and later recreates
 * the screen with a new ViewModel); the books are simply loaded again.
 */
public class CalendarViewModel extends AndroidViewModel {

    // keys in the SavedStateHandle; only small values (ints, a String) go there, never the books
    private static final String KEY_YEAR = "year";
    private static final String KEY_MONTH = "month";
    private static final String KEY_MODE = "mode";

    private final BookRepository repo;
    private final SavedStateHandle state;
    private final MutableLiveData<BookCalendar> calendar = new MutableLiveData<>();
    /** {year, month 1–12} */
    private final MutableLiveData<int[]> shownMonth = new MutableLiveData<>();

    private List<Book> books;            // null until the first load finishes
    private BookCalendar.Mode mode;      // null until start() (or restored from the SavedStateHandle)
    private boolean started;             // not saved: false in every new ViewModel, true after rotation

    /** Called by the default ViewModel factory, which passes the saved state of this screen. */
    public CalendarViewModel(@NonNull Application app, @NonNull SavedStateHandle state) {
        super(app);
        repo = new BookRepository(app);
        this.state = state;
        // after process death the handle still has the values from before; on a fresh start it is empty
        String savedMode = state.get(KEY_MODE);
        Integer year = state.get(KEY_YEAR);
        Integer month = state.get(KEY_MONTH);
        if (savedMode != null) mode = BookCalendar.Mode.valueOf(savedMode);
        if (year != null && month != null) shownMonth.setValue(new int[]{year, month});
    }

    /** A new BookCalendar after every load and every mode change. */
    public LiveData<BookCalendar> getCalendar() { return calendar; }
    public LiveData<int[]> getShownMonth()      { return shownMonth; }
    public BookCalendar.Mode getMode()          { return mode; }

    /**
     * Only the first call on this ViewModel counts: after rotation the activity calls it again and
     * nothing is reset. After process death mode and month come from the SavedStateHandle
     * (startMode and today are ignored) and only the books are loaded again.
     */
    public void start(BookCalendar.Mode startMode) {
        if (started) return;
        started = true;
        if (mode == null) setModeValue(startMode);
        if (shownMonth.getValue() == null) {
            // today in the phone's time zone; book dates are that calendar day stored as midnight UTC
            Calendar now = Calendar.getInstance();
            showMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);
        }
        reload();
    }

    public void setMode(BookCalendar.Mode newMode) {
        if (newMode == mode) return;
        setModeValue(newMode);
        rebuild();
    }

    public void showPreviousMonth() { moveMonths(-1); }
    public void showNextMonth()     { moveMonths(1); }

    /** month = 1–12 */
    public void showMonth(int year, int month) {
        state.set(KEY_YEAR, year);
        state.set(KEY_MONTH, month);
        shownMonth.setValue(new int[]{year, month});
    }

    /** Loads the library books again (e.g. after a date was changed on the detail screen). */
    public void reload() {
        repo.getAllLibraryBooks(result -> {
            books = result;
            rebuild();
        });
    }

    private void setModeValue(BookCalendar.Mode newMode) {
        mode = newMode;
        state.set(KEY_MODE, newMode.name());   // an enum is stored by its name
    }

    private void rebuild() {
        if (books == null) return;          // the first load has not finished yet
        calendar.setValue(new BookCalendar(books, mode));
    }

    private void moveMonths(int delta) {
        int[] m = shownMonth.getValue();
        if (m == null) return;
        int[] next = BookCalendar.addMonths(m[0], m[1], delta);   // December + 1 = January of the next year
        showMonth(next[0], next[1]);
    }
}
