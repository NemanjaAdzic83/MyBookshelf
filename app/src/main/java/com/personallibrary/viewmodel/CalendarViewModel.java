package com.personallibrary.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.personallibrary.models.Book;
import com.personallibrary.repository.BookRepository;
import com.personallibrary.utils.BookCalendar;

import java.util.Calendar;
import java.util.List;

/**
 * State of the calendar screen: which mode (purchased / read), which month is shown, and the
 * library books grouped by BookCalendar. Books are loaded once (and again on reload());
 * changing the mode or the month needs no database call.
 * Survives rotation, like every ViewModel, so the month and mode are kept.
 */
public class CalendarViewModel extends AndroidViewModel {

    private final BookRepository repo;
    private final MutableLiveData<BookCalendar> calendar = new MutableLiveData<>();
    /** {year, month 1–12} */
    private final MutableLiveData<int[]> shownMonth = new MutableLiveData<>();

    private List<Book> books;            // null until the first load finishes
    private BookCalendar.Mode mode;      // null until start()

    public CalendarViewModel(@NonNull Application app) {
        super(app);
        repo = new BookRepository(app);
    }

    /** A new BookCalendar after every load and every mode change. */
    public LiveData<BookCalendar> getCalendar() { return calendar; }
    public LiveData<int[]> getShownMonth()      { return shownMonth; }
    public BookCalendar.Mode getMode()          { return mode; }

    /** Only the first call counts: after rotation the activity calls it again and nothing is reset. */
    public void start(BookCalendar.Mode startMode) {
        if (mode != null) return;
        mode = startMode;
        // today in the phone's time zone; book dates are that calendar day stored as midnight UTC
        Calendar now = Calendar.getInstance();
        showMonth(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1);
        reload();
    }

    public void setMode(BookCalendar.Mode newMode) {
        if (newMode == mode) return;
        mode = newMode;
        rebuild();
    }

    public void showPreviousMonth() { moveMonths(-1); }
    public void showNextMonth()     { moveMonths(1); }

    /** month = 1–12 */
    public void showMonth(int year, int month) {
        shownMonth.setValue(new int[]{year, month});
    }

    /** Loads the library books again (e.g. after a date was changed on the detail screen). */
    public void reload() {
        repo.getAllLibraryBooks(result -> {
            books = result;
            rebuild();
        });
    }

    private void rebuild() {
        if (books == null) return;          // the first load has not finished yet
        calendar.setValue(new BookCalendar(books, mode));
    }

    private void moveMonths(int delta) {
        int[] m = shownMonth.getValue();
        if (m == null) return;
        // months counted from year 0: December + 1 becomes January of the next year
        int index = m[0] * 12 + (m[1] - 1) + delta;
        showMonth(index / 12, index % 12 + 1);
    }
}
