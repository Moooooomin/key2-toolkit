package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.google.android.material.R;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.Tr;

/**
 * A month at a glance for the productivity tab: the month with ‹ › to move between months, the days
 * with today marked, coloured dots under days that have events (the calendars' own colours), and a
 * ring on the chosen day. Tapping a day reports it; tapping it again clears the choice.
 */
final class MonthCalendarView extends View {

    interface Listener {
        /** A day was chosen ({@code day} = start of that day), or the choice cleared ({@code day} = -1). */
        void onDayChosen(long day);

        /** The shown month changed (‹ or ›); {@code firstDay} = the 1st, 00:00. */
        void onMonthChanged(long firstDay);
    }

    private static final String[] WEEKDAYS = {Tr.t("일"), Tr.t("월"), Tr.t("화"), Tr.t("수"), Tr.t("목"), Tr.t("금"), Tr.t("토")};
    private static final int SUNDAY_COLOR = 0xFFE57373, SATURDAY_COLOR = 0xFF64B5F6;

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chevron = new Path();
    private final float density;
    private final int onSurface, onVariant, primary, onPrimary, outline;
    private final int slop;
    private final Calendar month = Calendar.getInstance();
    private Map<Integer, int[]> dots = new HashMap<>();
    private int chosen = -1;
    private Listener listener;
    private float downX, downY;

    MonthCalendarView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        onSurface = M3.color(context, R.attr.colorOnSurface);
        onVariant = M3.color(context, R.attr.colorOnSurfaceVariant);
        primary = M3.color(context, R.attr.colorPrimary);
        onPrimary = M3.color(context, R.attr.colorOnPrimary);
        outline = M3.color(context, R.attr.colorOutline);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        text.setTextAlign(Paint.Align.CENTER);
        firstOfMonth(month);
        setContentDescription(Tr.t("월 달력"));
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Shows the month that contains {@code at}. */
    void setMonth(long at) {
        month.setTimeInMillis(at);
        firstOfMonth(month);
        requestLayout();
        invalidate();
    }

    long firstDay() {
        return month.getTimeInMillis();
    }

    /** Start of the 6-week grid and its end (for the events query). */
    long gridStart() {
        Calendar c = (Calendar) month.clone();
        c.add(Calendar.DAY_OF_MONTH, -(c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY));
        return c.getTimeInMillis();
    }

    /** Dots per day of this month: day of month → event colours (up to three are drawn). */
    void setDots(Map<Integer, int[]> dots) {
        this.dots = dots;
        invalidate();
    }

    void setChosen(int dayOfMonth) {
        chosen = dayOfMonth;
        invalidate();
    }

    private float dp(float v) {
        return v * density;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int cells = month.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + month.getActualMaximum(Calendar.DAY_OF_MONTH);
        int rows = (cells + 6) / 7;   // 4 to 6 weeks
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Math.round(dp(48 + 26 + rows * 44)));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), cell = w / 7f;
        // Header: "2026년 12월" with ‹ ›.
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setTextSize(dp(17));
        text.setColor(onSurface);
        c.drawText(Tr.isKorean() ? month.get(Calendar.YEAR) + Tr.t("년 ") + (month.get(Calendar.MONTH) + 1) + Tr.t("월")
                : new java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault()).format(month.getTime()), w / 2f, dp(30), text);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(dp(2));
        fill.setStrokeCap(Paint.Cap.ROUND);
        fill.setColor(onVariant);
        chevron.reset();
        chevron.moveTo(dp(28), dp(17));
        chevron.lineTo(dp(21), dp(24));
        chevron.lineTo(dp(28), dp(31));
        chevron.moveTo(w - dp(28), dp(17));
        chevron.lineTo(w - dp(21), dp(24));
        chevron.lineTo(w - dp(28), dp(31));
        c.drawPath(chevron, fill);
        fill.setStyle(Paint.Style.FILL);

        // Weekdays.
        text.setTypeface(Typeface.DEFAULT);
        text.setTextSize(dp(12));
        for (int i = 0; i < 7; i++) {
            text.setColor(i == 0 ? SUNDAY_COLOR : i == 6 ? SATURDAY_COLOR : onVariant);
            c.drawText(WEEKDAYS[i], cell * (i + 0.5f), dp(48 + 17), text);
        }

        // Days.
        Calendar today = Calendar.getInstance();
        boolean thisMonth = today.get(Calendar.YEAR) == month.get(Calendar.YEAR) && today.get(Calendar.MONTH) == month.get(Calendar.MONTH);
        int lead = month.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        int days = month.getActualMaximum(Calendar.DAY_OF_MONTH);
        text.setTextSize(dp(15));
        for (int d = 1; d <= days; d++) {
            int index = lead + d - 1, col = index % 7, row = index / 7;
            float cx = cell * (col + 0.5f), top = dp(48 + 26) + row * dp(44), cy = top + dp(18);
            boolean isToday = thisMonth && today.get(Calendar.DAY_OF_MONTH) == d;
            if (isToday) {
                fill.setColor(primary);
                c.drawCircle(cx, cy, dp(15), fill);
            }
            if (d == chosen) {
                fill.setStyle(Paint.Style.STROKE);
                fill.setStrokeWidth(dp(2));
                fill.setColor(isToday ? onSurface : primary);
                c.drawCircle(cx, cy, dp(17), fill);
                fill.setStyle(Paint.Style.FILL);
            }
            text.setColor(isToday ? onPrimary : col == 0 ? SUNDAY_COLOR : col == 6 ? SATURDAY_COLOR : onSurface);
            c.drawText(String.valueOf(d), cx, cy + dp(5), text);
            int[] colors = dots.get(d);
            if (colors != null && colors.length > 0) {
                int n = Math.min(3, colors.length);
                float start = cx - (n - 1) * dp(3.5f);
                for (int k = 0; k < n; k++) {
                    fill.setColor(colors[k] != 0 ? colors[k] | 0xFF000000 : outline);
                    c.drawCircle(start + k * dp(7), top + dp(37), dp(2.5f), fill);
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                return true;
            case MotionEvent.ACTION_UP:
                if (Math.hypot(e.getX() - downX, e.getY() - downY) > slop) return true;
                tap(e.getX(), e.getY());
                return true;
            default:
                return true;
        }
    }

    private void tap(float x, float y) {
        float w = getWidth(), cell = w / 7f;
        if (y < dp(48)) {
            if (x < dp(56)) moveMonth(-1);
            else if (x > w - dp(56)) moveMonth(1);
            return;
        }
        if (y < dp(48 + 26)) return;
        int col = (int) (x / cell), row = (int) ((y - dp(48 + 26)) / dp(44));
        int d = row * 7 + col - (month.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY) + 1;
        if (d < 1 || d > month.getActualMaximum(Calendar.DAY_OF_MONTH)) return;
        chosen = d == chosen ? -1 : d;
        invalidate();
        playSoundEffect(android.view.SoundEffectConstants.CLICK);
        if (listener != null) {
            Calendar day = (Calendar) month.clone();
            day.set(Calendar.DAY_OF_MONTH, d);
            listener.onDayChosen(chosen < 0 ? -1 : day.getTimeInMillis());
        }
    }

    private void moveMonth(int by) {
        month.add(Calendar.MONTH, by);
        chosen = -1;
        requestLayout();
        invalidate();
        if (listener != null) listener.onMonthChanged(month.getTimeInMillis());
    }

    private static void firstOfMonth(Calendar c) {
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
    }
}
