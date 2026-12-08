package io.github.moooooomin.key2launcher.preview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import com.google.android.material.R;

import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * The app drawer as the current settings draw it: frequent apps on top, ㄱ / ㄴ … sections or one
 * list, labels, the cursor in the search bar, the index on the right, and theme colours / themed icons.
 */
public class DrawerPreview extends PhonePreview {

    private static final String INDEX = Tr.t("ㄱㄴㄷㄹㅁㅂㅅㅇㅈㅊㅋㅌㅍㅎABCDEFGHIJKLMNOPQRSTUVWXYZ#");
    /** Sections of the sample list: letter, then indexes into {@link PhonePreview#APP_NAMES} (labels below). */
    private static final String[] SECTION_KEYS = {Tr.t("ㄱ"), Tr.t("ㄴ"), Tr.t("ㄷ"), Tr.t("ㅁ"), Tr.t("ㅅ")};
    private static final String[][] SECTION_APPS = {
        {Tr.t("갤러리"), Tr.t("계산기"), Tr.t("구글")}, {Tr.t("네이버"), Tr.t("넷플릭스")}, {Tr.t("당근"), Tr.t("드라이브"), Tr.t("듀오")},
        {Tr.t("메시지"), Tr.t("메모"), Tr.t("멜론"), Tr.t("메일")}, {Tr.t("사진"), Tr.t("설정"), Tr.t("시계")}};
    private static final int[] FREQUENT = {0, 10, 4, 1, 5, 7};

    public DrawerPreview(Context context) {
        this(context, 280);
    }

    protected DrawerPreview(Context context, int heightDp) {
        super(context, heightDp);
    }

    @Override
    protected void onDraw(Canvas c) {
        beginCenteredPhone(c, PHONE_H);
        drawDrawer(c);
        endPhone(c);
    }

    /** Draws the open drawer into the phone set up by {@link #beginPhone} (also used by the theme picture). */
    protected void drawDrawer(Canvas c) {
        Context ctx = getContext();
        boolean frequent = LauncherPrefs.drawerFrequent(ctx);
        boolean sections = LauncherPrefs.drawerSections(ctx);
        boolean labels = LauncherPrefs.labelsDrawer(ctx);
        boolean focus = LauncherPrefs.drawerSearchFocus(ctx);
        boolean themed = LauncherPrefs.themedIcons(ctx);
        int cols = LauncherPrefs.gridColumns(ctx);
        float iconScale = LauncherPrefs.iconScale(ctx);
        iconShape = LauncherPrefs.iconShape(ctx);

        wallpaper(c);
        p.setColor(0x66000000);
        c.drawRect(x(0), y(0), x(PHONE_W), y(PHONE_H), p);
        statusBar(c, Color.WHITE);

        // Sheet with a handle and the pill search bar.
        float sheetTop = 24 + 32;
        int surface = color(R.attr.colorSurfaceContainer);
        p.setColor((surface & 0x00FFFFFF) | 0xF5000000);
        r.set(x(0), y(sheetTop), x(PHONE_W), y(PHONE_H + 40));
        c.drawRoundRect(r, 28 * k, 28 * k, p);
        p.setColor((color(R.attr.colorOnSurfaceVariant) & 0x00FFFFFF) | 0x66000000);
        r.set(x(PHONE_W / 2f - 16), y(sheetTop + 16), x(PHONE_W / 2f + 16), y(sheetTop + 20));
        c.drawRoundRect(r, 2 * k, 2 * k, p);
        float barTop = sheetTop + 32;
        p.setColor(color(R.attr.colorSurfaceContainerHighest));
        r.set(x(12), y(barTop), x(PHONE_W - 12), y(barTop + 56));
        c.drawRoundRect(r, 28 * k, 28 * k, p);
        int onVariant = color(R.attr.colorOnSurfaceVariant);
        searchGlyph(c, 40, barTop + 28, onVariant);
        text.setTextAlign(Paint.Align.LEFT);
        label(c, focus ? Tr.t("글자를 치면 바로 찾습니다") : Tr.t("앱 검색"), 66, barTop + 34, 16, onVariant, false);
        text.setTextAlign(Paint.Align.CENTER);
        if (focus) {
            p.setColor(color(R.attr.colorPrimary));
            r.set(x(63), y(barTop + 16), x(65), y(barTop + 40));
            c.drawRect(r, p);
        }
        vector(c, io.github.moooooomin.key2.common.R.drawable.ic_m3_settings, PHONE_W - 40, barTop + 28, 22, onVariant);

        // Index on the right edge.
        float listTop = barTop + 56 + 8, indexTop = listTop + 8, indexBottom = PHONE_H - 16;
        float step = (indexBottom - indexTop) / INDEX.length();
        text.setFakeBoldText(true);
        for (int i = 0; i < INDEX.length(); i++) {
            label(c, String.valueOf(INDEX.charAt(i)), PHONE_W - 14, indexTop + step * (i + 0.8f), Math.min(step * 0.78f, 11),
                    i == 0 ? color(R.attr.colorPrimary) : onVariant, false);
        }
        text.setFakeBoldText(false);

        // List: frequent row, then sections or one grid.
        float left = 12, right = PHONE_W - 28;
        float cw = (right - left) / cols;
        float icon = 52 * iconScale * 0.88f;
        float cellH = icon + (labels ? 30 : 14);
        float yy = listTop;
        int onSurface = color(R.attr.colorOnSurface);
        int app = 0;
        if (frequent) {
            text.setTextAlign(Paint.Align.LEFT);
            label(c, Tr.t("자주 쓰는 앱"), left + 8, yy + 26, 14, onVariant, false);
            text.setTextAlign(Paint.Align.CENTER);
            yy += 34;
            for (int col = 0; col < cols; col++) {
                drawApp(c, left + cw * (col + 0.5f), yy, icon, FREQUENT[col % FREQUENT.length], APP_NAMES[FREQUENT[col % FREQUENT.length]],
                        labels, themed, onSurface);
            }
            yy += cellH;
        }
        if (sections) {
            for (int s = 0; s < SECTION_KEYS.length && yy < PHONE_H; s++) {
                text.setTextAlign(Paint.Align.LEFT);
                text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                label(c, SECTION_KEYS[s], left + 8, yy + 30, 16, color(R.attr.colorPrimary), false);
                text.setTypeface(Typeface.DEFAULT);
                text.setTextAlign(Paint.Align.CENTER);
                p.setColor(color(R.attr.colorOutlineVariant));
                r.set(x(left + 34), y(yy + 24), x(right - 8), y(yy + 25));
                c.drawRect(r, p);
                yy += 38;
                String[] names = SECTION_APPS[s];
                for (int i = 0; i < names.length && i < cols; i++) {
                    drawApp(c, left + cw * (i + 0.5f), yy, icon, app++, names[i], labels, themed, onSurface);
                }
                yy += cellH;
            }
        } else {
            text.setTextAlign(Paint.Align.LEFT);
            label(c, Tr.t("모든 앱"), left + 8, yy + 26, 14, onVariant, false);
            text.setTextAlign(Paint.Align.CENTER);
            yy += 34;
            int n = 0;
            for (int s = 0; s < SECTION_APPS.length; s++) {
                for (String name : SECTION_APPS[s]) {
                    drawApp(c, left + cw * (n % cols + 0.5f), yy + cellH * (n / cols), icon, app++, name, labels, themed, onSurface);
                    n++;
                }
            }
        }
    }

    private void drawApp(Canvas c, float cx, float rowTop, float icon, int app, String name, boolean labels, boolean themed, int labelColor) {
        float cy = rowTop + 6 + icon / 2f;
        appIcon(c, cx, cy, icon, app, themed, name);
        if (labels) label(c, name, cx, cy + icon / 2f + 15, 11.5f, labelColor, false);
    }
}
