package com.personallibrary.adapters;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.personallibrary.R;
import com.personallibrary.databinding.ItemCalendarDayBinding;
import com.personallibrary.models.Book;
import com.personallibrary.utils.BookCalendar;
import com.personallibrary.utils.BookDates;
import com.personallibrary.utils.CoverLoader;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * Cells of one month in the calendar grid (GridLayoutManager with 7 columns, week from Monday):
 * first the blank cells before the 1st, then one cell per day. A day with books shows the cover
 * of its first book and "+N" for the rest.
 */
public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.ViewHolder> {

    public interface OnDayClickListener {
        /** Only for days with books. dayUtcMillis = that day as midnight UTC (like book dates). */
        void onDayClick(long dayUtcMillis, List<Book> books);
    }

    private final OnDayClickListener listener;
    private int year;
    private int month;                 // 1–12
    private int blanks;
    private int daysInMonth;
    private int today;                 // day of month, or 0 when today is not in this month
    private Map<Integer, List<Book>> byDay = Collections.emptyMap();

    public CalendarDayAdapter(OnDayClickListener listener) {
        this.listener = listener;
    }

    /** month = 1–12; today = day of month or 0. */
    public void submit(int year, int month, Map<Integer, List<Book>> byDay, int today) {
        this.year = year;
        this.month = month;
        this.blanks = BookCalendar.leadingBlanks(year, month);
        this.daysInMonth = BookCalendar.daysInMonth(year, month);
        this.byDay = byDay;
        this.today = today;
        notifyDataSetChanged();        // a whole new month: every cell changes anyway
    }

    @Override
    public int getItemCount() {
        return daysInMonth == 0 ? 0 : blanks + daysInMonth;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemCalendarDayBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ItemCalendarDayBinding b = h.binding;
        int day = position - blanks + 1;

        if (day < 1) {                                  // blank cell before the 1st: keeps its height, shows nothing
            b.cardDay.setVisibility(View.INVISIBLE);
            CoverLoader.clear(b.ivCover);
            b.cardDay.setOnClickListener(null);
            b.cardDay.setClickable(false);
            return;
        }
        b.cardDay.setVisibility(View.VISIBLE);
        b.tvDay.setText(String.valueOf(day));

        List<Book> books = byDay.get(day);
        boolean hasBooks = books != null && !books.isEmpty();
        boolean isToday = day == today;

        // day number: plain text on an empty day, a small pill over a cover; today is always teal
        if (isToday) {
            b.tvDay.setBackgroundResource(R.drawable.bg_pill);
            b.tvDay.setBackgroundTintList(colors(b, R.color.primary_container));
            b.tvDay.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), R.color.on_primary_container));
        } else if (hasBooks) {
            b.tvDay.setBackgroundResource(R.drawable.bg_pill);
            b.tvDay.setBackgroundTintList(colors(b, R.color.surface));
            b.tvDay.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), R.color.text_primary));
        } else {
            b.tvDay.setBackground(null);
            b.tvDay.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), R.color.text_secondary));
        }

        if (!hasBooks) {
            b.ivCover.setVisibility(View.GONE);
            CoverLoader.clear(b.ivCover);
            b.tvMore.setVisibility(View.GONE);
            b.cardDay.setOnClickListener(null);
            b.cardDay.setClickable(false);
            b.cardDay.setContentDescription(null);
            b.cardDay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            return;
        }

        Book first = books.get(0);
        b.ivCover.setVisibility(View.VISIBLE);
        CoverLoader.load(b.ivCover, first.getCoverImagePath(), first.getTitle());
        int more = books.size() - 1;
        b.tvMore.setVisibility(more > 0 ? View.VISIBLE : View.GONE);
        b.tvMore.setText(b.getRoot().getContext().getString(R.string.calendar_more, more));

        long dayUtc = utcMidnight(year, month, day);
        b.cardDay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        b.cardDay.setContentDescription(b.getRoot().getContext().getString(
                R.string.calendar_day_description, BookDates.format(dayUtc), titles(books)));
        b.cardDay.setOnClickListener(v -> listener.onDayClick(dayUtc, books));
    }

    private static ColorStateList colors(ItemCalendarDayBinding b, int colorRes) {
        return ColorStateList.valueOf(ContextCompat.getColor(b.getRoot().getContext(), colorRes));
    }

    private static String titles(List<Book> books) {
        StringBuilder sb = new StringBuilder();
        for (Book book : books) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(book.getTitle());
        }
        return sb.toString();
    }

    private static long utcMidnight(int year, int month, int day) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(year, month - 1, day);
        return c.getTimeInMillis();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemCalendarDayBinding binding;

        ViewHolder(ItemCalendarDayBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
