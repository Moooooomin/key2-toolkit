package io.github.moooooomin.key2launcher.preview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.format.DateFormat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * The home screen as the current settings draw it: columns, icon size, labels, notification dots,
 * popup-widget hints, the clock block and the search bar. {@link #FOCUS_SEARCH} rings the search bar;
 * {@link #FOCUS_CLOCK} shows only the top of the screen, larger, for the clock settings.
 */
public final class HomePreview extends PhonePreview {

    public static final int FOCUS_NONE = 0, FOCUS_SEARCH = 1, FOCUS_CLOCK = 2;
    private static final int[] DOCK_APPS = {0, 10, 4, 6};   // 메시지, 카메라, 사진, 메일

    private final int focus;

    public HomePreview(Context context, int focus) {
        super(context, focus == FOCUS_CLOCK ? 190 : 260);
        this.focus = focus;
    }

    @Override
    protected void onDraw(Canvas c) {
        Context ctx = getContext();
        int cols = LauncherPrefs.gridColumns(ctx);
        float iconScale = LauncherPrefs.iconScale(ctx);
        boolean labels = LauncherPrefs.labelsHome(ctx);
        int searchPos = LauncherPrefs.searchPosition(ctx);
        int searchSize = LauncherPrefs.searchSize(ctx);
        int searchStyle = LauncherPrefs.searchStyle(ctx);
        boolean dots = LauncherPrefs.notificationDots(ctx);
        boolean numbers = LauncherPrefs.dotNumbers(ctx);
        boolean popup = LauncherPrefs.popupWidgets(ctx);
        int dockCount = LauncherPrefs.dockCount(ctx);
        int fixedRows = LauncherPrefs.gridRows(ctx);
        float labelSp = LauncherPrefs.labelSp(ctx);
        iconShape = LauncherPrefs.iconShape(ctx);

        beginCenteredPhone(c, focus == FOCUS_CLOCK ? 300 : PHONE_H);
        wallpaper(c);
        statusBar(c, Color.WHITE);

        // Top to bottom as on the real home screen.
        float top = 24;
        float pillH = searchSize == 0 ? 44 : searchSize == 2 ? 64 : 56;
        float pillTop = -1;
        if (searchPos == 1) {
            pillTop = top + 8;
            top += 8 + pillH + 4;
        }
        float bottom = PHONE_H;
        if (searchPos == 0) {
            pillTop = bottom - 14 - pillH;
            bottom = pillTop;
        }
        float dockTop = bottom - (dockCount > 0 ? 78 : 0);
        float gridTop = top + 4, gridBottom = dockTop - 14 - 4;
        float icon = 52 * iconScale;
        float cellH = icon + (labels ? 12 + 20 * labelSp / 12f : 12);
        int rows = Math.max(3, (int) ((gridBottom - gridTop) / cellH));
        if (fixedRows > 0) {
            rows = fixedRows;
            cellH = (gridBottom - gridTop) / rows;
        }
        float cw = (PHONE_W - 16) / cols;

        // Clock block on the top two rows.
        float clockTop = gridBottom - rows * cellH;
        float clockBottom = clockTop + 2 * cellH;
        drawClock(c, clockTop, clockBottom);

        // Two rows of apps just above the dock.
        int app = 0;
        for (int row = Math.min(1, rows - 3); row >= 0; row--) {
            float cellBottom = gridBottom - row * cellH;
            float cy = cellBottom - cellH + 6 + icon / 2f;
            for (int col = 0; col < cols; col++, app++) {
                float cx = 8 + cw * (col + 0.5f);
                appIcon(c, cx, cy, icon * 0.92f, app, false);
                if (dots && (app == 0 || app == 6)) {
                    if (numbers) countBadge(c, cx, cy, icon * 0.92f, app == 0 ? 3 : 12); else dot(c, cx, cy, icon * 0.92f);
                }
                if (popup && (app == 1 || app == 2)) popupHint(c, cx, cy + icon * 0.46f);
                if (labels) label(c, APP_NAMES[app % APP_NAMES.length], cx, cy + icon / 2f + 4 + labelSp, labelSp - 0.5f, Color.WHITE, true);
            }
        }

        // Page indicator (two pages) and dock.
        float iy = dockTop - 7;
        p.setColor(Color.WHITE);
        r.set(x(PHONE_W / 2f - 15), y(iy - 3), x(PHONE_W / 2f + 3), y(iy + 3));
        c.drawRoundRect(r, 3 * k, 3 * k, p);
        p.setColor(0x80FFFFFF);
        c.drawCircle(x(PHONE_W / 2f + 12), y(iy), 3 * k, p);
        float dw = (PHONE_W - 32) / Math.max(1, dockCount), dockIcon = Math.min(56 * iconScale * 0.9f, dw * 0.8f);
        for (int i = 0; i < dockCount; i++) {
            float cx = 16 + dw * (i + 0.5f), cy = dockTop + 4 + 32;
            appIcon(c, cx, cy, dockIcon, DOCK_APPS[i % DOCK_APPS.length] + (i >= DOCK_APPS.length ? 2 : 0), false);
            if (dots && i == 0) {
                if (numbers) countBadge(c, cx, cy, dockIcon, 2); else dot(c, cx, cy, dockIcon);
            }
        }

        if (pillTop >= 0) {
            searchPill(c, 16, pillTop, PHONE_W - 16, pillH, searchStyle, searchSize);
            if (focus == FOCUS_SEARCH) focusRing(c, 16, pillTop, PHONE_W - 16, pillTop + pillH, pillH / 2f);
        } else if (focus == FOCUS_SEARCH) {
            String hint = Tr.t("숨김 · 글자를 치거나 위로 쓸면 검색");
            text.setTextSize(13 * k);
            float tw = text.measureText(hint) / k + 28;
            float hy = clockBottom + 10;
            p.setColor(0x99000000);
            r.set(x(PHONE_W / 2f - tw / 2f), y(hy), x(PHONE_W / 2f + tw / 2f), y(hy + 28));
            c.drawRoundRect(r, 14 * k, 14 * k, p);
            label(c, hint, PHONE_W / 2f, hy + 18.5f, 13, Color.WHITE, false);
        }
        endPhone(c);
    }

    /** Clock, date and weather line, centred in the block, at the chosen size. */
    private void drawClock(Canvas c, float blockTop, float blockBottom) {
        Context ctx = getContext();
        int size = LauncherPrefs.clockSize(ctx);
        boolean date = LauncherPrefs.clockDate(ctx);
        boolean weather = LauncherPrefs.clockWeather(ctx) && LauncherPrefs.weatherEnabled(ctx);
        boolean alarm = LauncherPrefs.clockAlarm(ctx);
        float clock = size == 0 ? 60 : size == 2 ? 88 : 76;
        float height = clock * 0.78f + (date ? 26 : 0) + (weather ? 28 : 0) + (alarm ? 24 : 0);
        float y = (blockTop + blockBottom) / 2f - height / 2f;

        Date now = new Date();
        String time = new SimpleDateFormat(DateFormat.is24HourFormat(ctx) ? "H:mm" : "h:mm", Locale.KOREAN).format(now);
        text.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        y += clock * 0.78f;
        label(c, time, PHONE_W / 2f, y, clock, Color.WHITE, true);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (date) {
            y += 26;
            label(c, new SimpleDateFormat(Tr.t("M월 d일 EEEE"), Locale.getDefault()).format(now), PHONE_W / 2f, y - 4, 16, Color.WHITE, true);
        }
        text.setTypeface(Typeface.DEFAULT);
        if (weather) {
            y += 28;
            String line = LauncherPrefs.cityName(ctx) + Tr.t(" 8° 맑음 · 11° / 2°");
            text.setTextSize(15 * k);
            float tw = text.measureText(line) / k;
            float startX = PHONE_W / 2f - (tw + 26) / 2f;
            vector(c, io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny, startX + 10, y - 9, 20, Color.WHITE);
            text.setTextAlign(Paint.Align.LEFT);
            label(c, line, startX + 26, y - 4, 15, Color.WHITE, true);
            text.setTextAlign(Paint.Align.CENTER);
        }
        if (alarm) {
            y += 24;
            String line = Tr.t("내일 07:00");
            text.setTextSize(14 * k);
            float tw = text.measureText(line) / k;
            float startX = PHONE_W / 2f - (tw + 22) / 2f;
            vector(c, io.github.moooooomin.key2.common.R.drawable.ic_m3_alarm, startX + 8, y - 8, 16, Color.WHITE);
            text.setTextAlign(Paint.Align.LEFT);
            label(c, line, startX + 22, y - 3, 14, Color.WHITE, true);
            text.setTextAlign(Paint.Align.CENTER);
        }
    }
}
