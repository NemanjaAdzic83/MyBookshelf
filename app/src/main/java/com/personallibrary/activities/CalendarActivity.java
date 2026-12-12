package com.personallibrary.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.personallibrary.R;
import com.personallibrary.adapters.CalendarDayAdapter;
import com.personallibrary.databinding.ActivityCalendarBinding;
import com.personallibrary.fragments.DayBooksSheet;
import com.personallibrary.models.Book;
import com.personallibrary.utils.BookCalendar;
import com.personallibrary.viewmodel.CalendarViewModel;

import java.text.DateFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Calendar of purchased or read library books, opened from the Home card
 * ("Library" → Purchased, "Read" → Read). All state lives in CalendarViewModel.
 */
public class CalendarActivity extends AppCompatActivity {

    /** Value: BookCalendar.Mode.name() */
    public static final String EXTRA_MODE = "calendar_mode";

    private ActivityCalendarBinding binding;
    private CalendarViewModel viewModel;
    private CalendarDayAdapter dayAdapter;

    public static Intent intent(Context ctx, BookCalendar.Mode mode) {
        return new Intent(ctx, CalendarActivity.class).putExtra(EXTRA_MODE, mode.name());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCalendarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(CalendarViewModel.class);
        viewModel.start(modeFromIntent());

        binding.btnBack.setOnClickListener(v -> finish());

        addWeekdayNames();
        dayAdapter = new CalendarDayAdapter(this::openDay);
        binding.rvCalendar.setLayoutManager(new GridLayoutManager(this, 7));
        binding.rvCalendar.setAdapter(dayAdapter);
        binding.btnPrevMonth.setOnClickListener(v -> viewModel.showPreviousMonth());
        binding.btnNextMonth.setOnClickListener(v -> viewModel.showNextMonth());
        // the bars show the year of the shown month, so a bar opens that month in the same year
        binding.monthBars.setOnMonthClickListener(m -> {
            int[] shown = viewModel.getShownMonth().getValue();
            if (shown != null) viewModel.showMonth(shown[0], m);
        });

        // check the current mode first, then listen, so the first check is not a "change"
        binding.toggleMode.check(viewModel.getMode() == BookCalendar.Mode.READ
                ? R.id.btn_mode_read : R.id.btn_mode_purchased);
        binding.toggleMode.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;              // the other button's "unchecked" event
            viewModel.setMode(id == R.id.btn_mode_read ? BookCalendar.Mode.READ : BookCalendar.Mode.PURCHASED);
        });

        viewModel.getShownMonth().observe(this, m -> render());
        viewModel.getCalendar().observe(this, c -> render());
    }

    /**
     * Back from another screen (e.g. book detail, where a date was changed or the book deleted):
     * load the books again. Not called on the first start or on rotation, so no double loading.
     */
    @Override
    protected void onRestart() {
        super.onRestart();
        viewModel.reload();
    }

    private BookCalendar.Mode modeFromIntent() {
        String name = getIntent().getStringExtra(EXTRA_MODE);
        return BookCalendar.Mode.READ.name().equals(name) ? BookCalendar.Mode.READ : BookCalendar.Mode.PURCHASED;
    }

    /** Draws everything from the current ViewModel state; called when the month or the books change. */
    private void render() {
        int[] month = viewModel.getShownMonth().getValue();
        if (month == null) return;
        binding.tvMonth.setText(monthTitle(month[0], month[1]));

        BookCalendar calendar = viewModel.getCalendar().getValue();
        if (calendar == null) return;          // books not loaded yet
        dayAdapter.submit(month[0], month[1], calendar.booksByDay(month[0], month[1]), todayIn(month[0], month[1]));

        boolean read = calendar.getMode() == BookCalendar.Mode.READ;
        int year = month[0];
        int total = calendar.yearTotal(year);
        String yearTotal = getResources().getQuantityString(
                read ? R.plurals.calendar_year_read : R.plurals.calendar_year_purchased, total, year, total);
        binding.tvYearTotal.setText(yearTotal);
        // Purchased = dark ink, Read = teal (same as the numbers on the Home card);
        // the year total also tells TalkBack what the bars count
        binding.monthBars.setData(calendar.countsByMonth(year),
                ContextCompat.getColor(this, read ? R.color.primary : R.color.text_primary), yearTotal);

        int undated = calendar.undatedCount();
        binding.tvUndated.setVisibility(undated > 0 ? View.VISIBLE : View.GONE);
        binding.tvUndated.setText(getResources().getQuantityString(
                calendar.getMode() == BookCalendar.Mode.READ
                        ? R.plurals.calendar_undated_read : R.plurals.calendar_undated_purchased,
                undated, undated));
    }

    /** One book → its detail screen; several books → the list of that day. */
    private void openDay(long dayUtc, List<Book> books) {
        if (books.size() > 1) {
            DayBooksSheet.show(getSupportFragmentManager(), dayUtc);
            return;
        }
        startActivity(new Intent(this, BookDetailActivity.class)
                .putExtra(BookDetailActivity.EXTRA_BOOK_ID, books.get(0).getId()));
    }

    /** Short day names, Monday first, in the phone's language (getShortWeekdays: 1 = Sunday … 7 = Saturday). */
    private void addWeekdayNames() {
        String[] names = new DateFormatSymbols(Locale.getDefault()).getShortWeekdays();
        int[] mondayFirst = {Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
                Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY};
        for (int d : mondayFirst) {
            TextView tv = new TextView(this);
            tv.setText(names[d]);
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(1);
            TextViewCompat.setTextAppearance(tv, R.style.TextAppearance_App_Label);
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            binding.rowWeekdays.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    /** Today's day of month if today (phone's time zone) is in the given month, otherwise 0. */
    private static int todayIn(int year, int month) {
        Calendar now = Calendar.getInstance();
        return now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) + 1 == month
                ? now.get(Calendar.DAY_OF_MONTH) : 0;
    }

    /** "March 2026" in the phone's language. LLLL = month name on its own (not inside a date). */
    private static String monthTitle(int year, int month) {
        TimeZone utc = TimeZone.getTimeZone("UTC");
        Calendar c = Calendar.getInstance(utc);
        c.clear();
        c.set(year, month - 1, 1);
        SimpleDateFormat f = new SimpleDateFormat("LLLL yyyy", Locale.getDefault());
        f.setTimeZone(utc);
        return f.format(c.getTime());
    }
}
