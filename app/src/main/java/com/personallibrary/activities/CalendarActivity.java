package com.personallibrary.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.personallibrary.R;
import com.personallibrary.databinding.ActivityCalendarBinding;
import com.personallibrary.utils.BookCalendar;
import com.personallibrary.viewmodel.CalendarViewModel;

import java.text.SimpleDateFormat;
import java.util.Calendar;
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
        binding.btnPrevMonth.setOnClickListener(v -> viewModel.showPreviousMonth());
        binding.btnNextMonth.setOnClickListener(v -> viewModel.showNextMonth());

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
        int undated = calendar.undatedCount();
        binding.tvUndated.setVisibility(undated > 0 ? View.VISIBLE : View.GONE);
        binding.tvUndated.setText(getResources().getQuantityString(
                calendar.getMode() == BookCalendar.Mode.READ
                        ? R.plurals.calendar_undated_read : R.plurals.calendar_undated_purchased,
                undated, undated));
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
