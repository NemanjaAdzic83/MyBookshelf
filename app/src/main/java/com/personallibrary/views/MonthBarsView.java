package com.personallibrary.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.personallibrary.R;

import java.text.DateFormatSymbols;
import java.util.Locale;

/**
 * Twelve bars, one per month of a year (January on the left). The bar height is relative to the
 * busiest month; the number of books is written above each bar that is not 0 and the first letter
 * of the month below it. Tapping a column reports that month (1–12).
 *
 * Only a view: it knows nothing about books. CalendarActivity gives it the counts
 * (BookCalendar.countsByMonth) and the bar color of the current mode.
 *
 * Why a custom view: twelve rectangles do not need a chart library, and drawing them on a Canvas
 * is less code than twelve nested layouts.
 */
public class MonthBarsView extends View {

    public interface OnMonthClickListener { void onMonthClick(int month); }   // 1–12

    private static final int MONTHS = 12;
    private static final int HEIGHT_DP = 140;
    private static final int MAX_BAR_WIDTH_DP = 24;
    private static final int MIN_BAR_HEIGHT_DP = 3;   // a month with 1 book next to one with 50 stays visible

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    // Reused in onDraw (called often), so no objects are created while drawing.
    private final Path barPath = new Path();
    private final RectF barRect = new RectF();
    private final float[] topCornerRadii;

    private final String[] monthLetters = new String[MONTHS];
    private final String[] monthNames;
    private int[] counts = new int[MONTHS];
    private CharSequence title = "";
    private OnMonthClickListener listener;
    private int downColumn = -1;        // column where the finger went down, -1 = none

    public MonthBarsView(Context context) { this(context, null); }

    public MonthBarsView(Context context, @Nullable AttributeSet attrs) { this(context, attrs, 0); }

    public MonthBarsView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        // Colors from the theme's tokens, so they follow light / dark mode.
        linePaint.setColor(ContextCompat.getColor(context, R.color.outline));
        linePaint.setStrokeWidth(dp(1));
        textPaint.setColor(ContextCompat.getColor(context, R.color.text_secondary));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
        barPaint.setColor(ContextCompat.getColor(context, R.color.primary));

        float r = dp(4);
        // top-left, top-right, bottom-right, bottom-left (x, y each): only the top is rounded
        topCornerRadii = new float[]{r, r, r, r, 0, 0, 0, 0};

        Locale locale = Locale.getDefault();
        DateFormatSymbols symbols = new DateFormatSymbols(locale);
        String[] shortMonths = symbols.getShortMonths();
        for (int i = 0; i < MONTHS; i++) {
            monthLetters[i] = shortMonths[i].isEmpty() ? "" : shortMonths[i].substring(0, 1).toUpperCase(locale);
        }
        monthNames = symbols.getMonths();
        updateDescription();
    }

    /**
     * counts: books per month, index 0 = January (BookCalendar.countsByMonth).
     * title: what the numbers are, e.g. "2026 · 9 books read"; TalkBack reads it before the months.
     */
    public void setData(@NonNull int[] counts, @ColorInt int barColor, @NonNull CharSequence title) {
        this.counts = counts.clone();
        this.title = title;
        barPaint.setColor(barColor);
        updateDescription();
        invalidate();                   // draw again with the new numbers
    }

    /**
     * Not setClickable(true): the view would then tell TalkBack "double-tap to activate", but a
     * TalkBack double tap has no position, so no month could be chosen. Touches still arrive in
     * onTouchEvent; TalkBack users change the month with the arrows.
     */
    public void setOnMonthClickListener(@Nullable OnMonthClickListener l) {
        listener = l;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // the whole width the parent gives; HEIGHT_DP tall unless the layout says otherwise
        int width = getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec);
        int height = resolveSize((int) dp(HEIGHT_DP), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float left = getPaddingLeft();
        float width = getWidth() - getPaddingLeft() - getPaddingRight();
        float columnWidth = width / MONTHS;
        float barWidth = Math.min(columnWidth * 0.6f, dp(MAX_BAR_WIDTH_DP));

        // Text rows: the count above the tallest bar, the month letter below the line.
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textHeight = fm.descent - fm.ascent;
        float gap = dp(4);
        float barTop = getPaddingTop() + textHeight + gap;          // where the tallest bar ends
        float baseline = getHeight() - getPaddingBottom() - textHeight - gap;
        float maxBarHeight = baseline - barTop;

        int max = 0;
        for (int n : counts) max = Math.max(max, n);

        for (int i = 0; i < MONTHS; i++) {
            float centerX = left + columnWidth * i + columnWidth / 2f;

            // A year without books (max == 0) draws only the line: no bars, no division by zero.
            if (max > 0 && counts[i] > 0) {
                float h = Math.max(maxBarHeight * counts[i] / max, dp(MIN_BAR_HEIGHT_DP));
                barRect.set(centerX - barWidth / 2f, baseline - h, centerX + barWidth / 2f, baseline);
                barPath.reset();
                barPath.addRoundRect(barRect, topCornerRadii, Path.Direction.CW);
                canvas.drawPath(barPath, barPaint);
                // drawText's y is the text baseline, so the descent is the space under the letters
                canvas.drawText(String.valueOf(counts[i]), centerX, baseline - h - gap - fm.descent, textPaint);
            }
            canvas.drawText(monthLetters[i], centerX, baseline + gap - fm.ascent, textPaint);
        }
        canvas.drawLine(left, baseline, left + width, baseline, linePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (listener == null) return super.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downColumn = columnAt(event.getX());
                return true;            // "I want this touch", otherwise ACTION_UP never comes
            case MotionEvent.ACTION_UP:
                performClick();         // for accessibility services; we have no OnClickListener
                // only when the finger is lifted in the column where it went down:
                // a small slide onto the next bar must not open the wrong month
                int column = columnAt(event.getX());
                if (column != -1 && column == downColumn) listener.onMonthClick(column + 1);
                downColumn = -1;
                return true;
            case MotionEvent.ACTION_CANCEL:
                downColumn = -1;        // the scroll view took over the gesture (the user scrolls)
                return true;
            default:
                return true;            // ACTION_MOVE: nothing to do until the finger is lifted
        }
    }

    /** Column 0–11 under x, or -1 outside the bars (in the padding). */
    private int columnAt(float x) {
        float width = getWidth() - getPaddingLeft() - getPaddingRight();
        if (width <= 0) return -1;
        float pos = x - getPaddingLeft();
        if (pos < 0 || pos >= width) return -1;
        return (int) (pos / (width / MONTHS));
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** TalkBack reads the title and all months: "2026 · 9 books read: January 2, February 0, …". */
    private void updateDescription() {
        StringBuilder sb = new StringBuilder();
        if (title.length() > 0) sb.append(title).append(": ");
        for (int i = 0; i < MONTHS; i++) {
            if (i > 0) sb.append(", ");
            sb.append(monthNames[i]).append(' ').append(counts[i]);
        }
        setContentDescription(sb);
    }

    private float dp(int value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
