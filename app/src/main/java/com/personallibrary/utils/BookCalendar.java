package com.personallibrary.utils;

import com.personallibrary.models.Book;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;

/**
 * Library books grouped by purchase date or read date, for the calendar screen.
 * <p>
 * Dates of books are "midnight UTC" (see BookDates), so day, month and year are read in UTC:
 * in the phone's own time zone midnight UTC can fall on the previous day.
 * A date of 0 means "not set": such a book is counted in undatedCount() and never shown on a day.
 * Wishlist books are left out; in READ mode only books marked as read count.
 * <p>
 * Pure Java (no Android classes), so it is covered by JVM unit tests (BookCalendarTest).
 */
public final class BookCalendar {

    public enum Mode { PURCHASED, READ }

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private final Mode mode;
    /** Books with a date in this mode, in the order they were given. */
    private final List<Book> dated = new ArrayList<>();
    /** Dates of the books in {@link #dated}, same positions: {year, month 1–12, day}. */
    private final List<int[]> dates = new ArrayList<>();
    private final int undated;

    public BookCalendar(List<Book> books, Mode mode) {
        this.mode = mode;
        int noDate = 0;
        if (books != null) {
            for (Book b : books) {
                if (!counts(b)) continue;
                long millis = mode == Mode.PURCHASED ? b.getPurchaseDate() : b.getReadDate();
                if (millis <= 0) {
                    noDate++;
                    continue;
                }
                dated.add(b);
                dates.add(utcDate(millis));
            }
        }
        undated = noDate;
    }

    /** Does the book belong in this mode at all (with or without a date)? */
    private boolean counts(Book b) {
        if (b.isInWishlist()) return false;
        return mode == Mode.PURCHASED || b.isRead();
    }

    public Mode getMode() {
        return mode;
    }

    /** Day of month (1–31) → books of that day, in input order. Days without books are not in the map. month = 1–12. */
    public Map<Integer, List<Book>> booksByDay(int year, int month) {
        Map<Integer, List<Book>> byDay = new TreeMap<>();
        for (int i = 0; i < dated.size(); i++) {
            int[] d = dates.get(i);
            if (d[0] != year || d[1] != month) continue;
            List<Book> day = byDay.get(d[2]);
            if (day == null) {
                day = new ArrayList<>();
                byDay.put(d[2], day);
            }
            day.add(dated.get(i));
        }
        return byDay;
    }

    /** Number of books per month of the year; index 0 = January. Always 12 long. */
    public int[] countsByMonth(int year) {
        int[] counts = new int[12];
        for (int[] d : dates) {
            if (d[0] == year) counts[d[1] - 1]++;
        }
        return counts;
    }

    public int yearTotal(int year) {
        int total = 0;
        for (int n : countsByMonth(year)) total += n;
        return total;
    }

    /** Books that belong in this mode but have no date. Does not depend on the year. */
    public int undatedCount() {
        return undated;
    }

    /** Empty cells before the 1st of the month in a week that starts on Monday (0–6). month = 1–12. */
    public static int leadingBlanks(int year, int month) {
        Calendar c = Calendar.getInstance(UTC);
        c.clear();
        c.set(year, month - 1, 1);
        // DAY_OF_WEEK: Sunday = 1, Monday = 2 … Saturday = 7  →  Monday 0 … Sunday 6
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
    }

    /**
     * The month delta months away: {year, month 1–12}. December + 1 = January of the next year.
     * Months are counted from year 0; floorDiv/floorMod (not / and %) keep negative deltas right.
     */
    public static int[] addMonths(int year, int month, int delta) {
        int index = year * 12 + (month - 1) + delta;
        return new int[]{Math.floorDiv(index, 12), Math.floorMod(index, 12) + 1};
    }

    /** The day as it is stored for books: midnight UTC in ms. month = 1–12. */
    public static long utcMidnight(int year, int month, int day) {
        Calendar c = Calendar.getInstance(UTC);
        c.clear();
        c.set(year, month - 1, day);
        return c.getTimeInMillis();
    }

    /** {year, month 1–12, day} of a stored date, read in UTC (the opposite of utcMidnight). */
    public static int[] utcDate(long millis) {
        Calendar c = Calendar.getInstance(UTC);
        c.setTimeInMillis(millis);
        return new int[]{c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)};
    }

    /** month = 1–12 */
    public static int daysInMonth(int year, int month) {
        Calendar c = Calendar.getInstance(UTC);
        c.clear();
        c.set(year, month - 1, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }
}
