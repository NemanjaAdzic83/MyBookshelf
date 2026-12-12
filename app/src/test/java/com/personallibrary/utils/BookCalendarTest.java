package com.personallibrary.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.personallibrary.models.Book;
import com.personallibrary.utils.BookCalendar.Mode;

import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/** Grouping books by purchase / read date for the calendar screen. Dates are "midnight UTC". */
public class BookCalendarTest {

    private final TimeZone originalZone = TimeZone.getDefault();

    @After
    public void restoreTimeZone() {
        TimeZone.setDefault(originalZone);
    }

    /** Midnight UTC of the given date, the way BookDates stores it. month = 1–12. */
    private static long utc(int year, int month, int day) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(year, month - 1, day);
        return c.getTimeInMillis();
    }

    private static Book book(String title, boolean wishlist, boolean read, long purchaseDate, long readDate) {
        Book b = new Book();
        b.setTitle(title);
        b.setInWishlist(wishlist);
        b.setRead(read);
        b.setPurchaseDate(purchaseDate);
        b.setReadDate(readDate);
        return b;
    }

    private static Book bought(String title, long purchaseDate) {
        return book(title, false, false, purchaseDate, 0);
    }

    @Test
    public void purchased_groupsByDayOfPurchaseDate() {
        Book a = bought("A", utc(2026, 3, 3));
        Book b = bought("B", utc(2026, 3, 3));
        Book c = bought("C", utc(2026, 3, 10));
        BookCalendar cal = new BookCalendar(Arrays.asList(a, b, c), Mode.PURCHASED);

        Map<Integer, List<Book>> byDay = cal.booksByDay(2026, 3);

        assertEquals(2, byDay.size());
        assertEquals(Arrays.asList(a, b), byDay.get(3));   // same order as the input list
        assertEquals(Arrays.asList(c), byDay.get(10));
        assertTrue(cal.booksByDay(2026, 4).isEmpty());
    }

    @Test
    public void purchased_ignoresWishlistBooks() {
        Book wished = book("Wished", true, false, utc(2026, 3, 3), 0);
        Book wishedNoDate = book("Wished, no date", true, false, 0, 0);
        BookCalendar cal = new BookCalendar(Arrays.asList(wished, wishedNoDate), Mode.PURCHASED);

        assertTrue(cal.booksByDay(2026, 3).isEmpty());
        assertEquals(0, cal.yearTotal(2026));
        assertEquals(0, cal.undatedCount());
    }

    @Test
    public void purchased_zeroDate_countsAsUndated() {
        BookCalendar cal = new BookCalendar(Arrays.asList(bought("No date", 0)), Mode.PURCHASED);

        assertTrue(cal.booksByDay(1970, 1).isEmpty());     // 0 is not 1 January 1970
        assertEquals(0, cal.yearTotal(1970));
        assertEquals(1, cal.undatedCount());
    }

    @Test
    public void read_onlyReadBooks() {
        Book readWithDate = book("Read", false, true, 0, utc(2026, 5, 20));
        Book readNoDate = book("Read, no date", false, true, 0, 0);
        Book unreadWithDate = book("Unread", false, false, 0, utc(2026, 5, 21)); // should not exist, ignored
        Book unreadNoDate = book("Unread, no date", false, false, 0, 0);
        BookCalendar cal = new BookCalendar(
                Arrays.asList(readWithDate, readNoDate, unreadWithDate, unreadNoDate), Mode.READ);

        Map<Integer, List<Book>> byDay = cal.booksByDay(2026, 5);
        assertEquals(1, byDay.size());
        assertEquals(Arrays.asList(readWithDate), byDay.get(20));
        assertEquals(1, cal.undatedCount());
        assertEquals(Mode.READ, cal.getMode());
    }

    @Test
    public void read_usesReadDateNotPurchaseDate() {
        Book b = book("Both dates", false, true, utc(2025, 1, 5), utc(2026, 2, 7));

        assertEquals(1, new BookCalendar(Arrays.asList(b), Mode.PURCHASED).countsByMonth(2025)[0]);
        assertEquals(1, new BookCalendar(Arrays.asList(b), Mode.READ).countsByMonth(2026)[1]);
        assertEquals(0, new BookCalendar(Arrays.asList(b), Mode.READ).yearTotal(2025));
    }

    @Test
    public void dateAtMidnightUtc_staysOnSameDay() {
        // a phone west of UTC: in local time midnight UTC of 1 March is still 28 February
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
        Book b = bought("1 March", utc(2026, 3, 1));
        BookCalendar cal = new BookCalendar(Arrays.asList(b), Mode.PURCHASED);

        assertEquals(Arrays.asList(b), cal.booksByDay(2026, 3).get(1));
        assertTrue(cal.booksByDay(2026, 2).isEmpty());

        // and east of UTC
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
        assertEquals(1, new BookCalendar(Arrays.asList(b), Mode.PURCHASED).countsByMonth(2026)[2]);
    }

    @Test
    public void countsByMonth_yearBoundaries() {
        BookCalendar cal = new BookCalendar(Arrays.asList(
                bought("New Year's Eve", utc(2025, 12, 31)),
                bought("New Year's Day", utc(2026, 1, 1))), Mode.PURCHASED);

        int[] y2025 = cal.countsByMonth(2025);
        int[] y2026 = cal.countsByMonth(2026);
        assertEquals(12, y2025.length);
        assertEquals(1, y2025[11]);
        assertEquals(1, y2026[0]);
        assertEquals(1, cal.yearTotal(2025));
        assertEquals(1, cal.yearTotal(2026));
    }

    @Test
    public void countsByMonth_countsEveryBookOfTheMonth() {
        BookCalendar cal = new BookCalendar(Arrays.asList(
                bought("A", utc(2026, 3, 3)),
                bought("B", utc(2026, 3, 3)),
                bought("C", utc(2026, 3, 31)),
                bought("D", utc(2026, 11, 15))), Mode.PURCHASED);

        int[] counts = cal.countsByMonth(2026);
        assertEquals(3, counts[2]);
        assertEquals(1, counts[10]);
        assertEquals(4, cal.yearTotal(2026));
    }

    @Test
    public void leapDay() {
        Book b = bought("Leap day", utc(2024, 2, 29));
        BookCalendar cal = new BookCalendar(Arrays.asList(b), Mode.PURCHASED);

        assertEquals(Arrays.asList(b), cal.booksByDay(2024, 2).get(29));
        assertEquals(29, BookCalendar.daysInMonth(2024, 2));
        assertEquals(28, BookCalendar.daysInMonth(2025, 2));
        assertEquals(31, BookCalendar.daysInMonth(2026, 12));
        assertEquals(30, BookCalendar.daysInMonth(2026, 4));
    }

    @Test
    public void leadingBlanks_mondayFirst() {
        assertEquals(6, BookCalendar.leadingBlanks(2026, 3));   // 1 March 2026 is a Sunday
        assertEquals(0, BookCalendar.leadingBlanks(2026, 6));   // 1 June 2026 is a Monday
        assertEquals(3, BookCalendar.leadingBlanks(2026, 1));   // 1 January 2026 is a Thursday
    }

    @Test
    public void leadingBlanks_doNotDependOnPhoneSettings() {
        TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Honolulu"));
        assertEquals(6, BookCalendar.leadingBlanks(2026, 3));
    }

    @Test
    public void nullOrEmptyList_isEmpty() {
        for (List<Book> books : Arrays.<List<Book>>asList(null, new ArrayList<>())) {
            BookCalendar cal = new BookCalendar(books, Mode.PURCHASED);
            assertTrue(cal.booksByDay(2026, 3).isEmpty());
            assertEquals(12, cal.countsByMonth(2026).length);
            assertEquals(0, cal.yearTotal(2026));
            assertEquals(0, cal.undatedCount());
        }
    }

    @Test
    public void resultCanBeChangedWithoutChangingTheCalendar() {
        BookCalendar cal = new BookCalendar(Arrays.asList(bought("A", utc(2026, 3, 3))), Mode.PURCHASED);

        cal.booksByDay(2026, 3).clear();
        cal.countsByMonth(2026)[2] = 99;

        assertFalse(cal.booksByDay(2026, 3).isEmpty());
        assertEquals(1, cal.countsByMonth(2026)[2]);
    }

    // --- month navigation and UTC day conversion (shared by the ViewModel, the grid and the day sheet) ---

    @Test
    public void addMonths_withinTheYear() {
        assertArrayEquals(new int[]{2026, 4}, BookCalendar.addMonths(2026, 3, 1));
        assertArrayEquals(new int[]{2026, 2}, BookCalendar.addMonths(2026, 3, -1));
        assertArrayEquals(new int[]{2026, 3}, BookCalendar.addMonths(2026, 3, 0));
    }

    @Test
    public void addMonths_decemberToJanuary_changesTheYear() {
        assertArrayEquals(new int[]{2027, 1}, BookCalendar.addMonths(2026, 12, 1));
        assertArrayEquals(new int[]{2025, 12}, BookCalendar.addMonths(2026, 1, -1));
    }

    @Test
    public void addMonths_moreThanAYear() {
        assertArrayEquals(new int[]{2028, 1}, BookCalendar.addMonths(2026, 5, 20));
        assertArrayEquals(new int[]{2024, 12}, BookCalendar.addMonths(2026, 5, -17));
    }

    @Test
    public void utcMidnight_isTheStoredDateOfThatDay_inAnyPhoneZone() {
        for (String zone : new String[]{"America/New_York", "Asia/Tokyo"}) {
            TimeZone.setDefault(TimeZone.getTimeZone(zone));
            assertEquals(utc(2026, 3, 1), BookCalendar.utcMidnight(2026, 3, 1));
            assertEquals(utc(2024, 2, 29), BookCalendar.utcMidnight(2024, 2, 29));
        }
    }

    @Test
    public void utcDate_readsYearMonthDayInUtc_inAnyPhoneZone() {
        for (String zone : new String[]{"America/New_York", "Asia/Tokyo"}) {
            TimeZone.setDefault(TimeZone.getTimeZone(zone));
            assertArrayEquals(new int[]{2026, 3, 1}, BookCalendar.utcDate(utc(2026, 3, 1)));
            assertArrayEquals(new int[]{2026, 12, 31}, BookCalendar.utcDate(utc(2026, 12, 31)));
        }
    }
}
