package io.github.moooooomin.key2launcher.preview;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import com.google.android.material.R;

import java.util.Locale;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * The bottom of the KEY2 illustration: a letter key lit up and what pressing it does on the home
 * screen (long press → its shortcut; short press → its shortcut or a search), from the real
 * shortcuts when some are set.
 */
public final class KeyboardPreview extends View {

    // Geometry of key2_device (966 x 2000), the same as the onboarding illustration.
    private static final float IMG_W = 966f, IMG_H = 2000f;
    private static final RectF SCREEN = new RectF(58, 115, 906, 1377);
    private static final float[] ROW_Y = {1502, 1605, 1707, 1810};
    private static final float KEY_X0 = 30, KEY_PITCH = 90.2f, KEY_W = 87, KEY_H = 83;
    private static final float CROP_TOP = 1120, CROP_BOTTOM = 1905;
    private static final float U = 848f / 411f;   // one dp of the phone screen, in illustration units
    private static final String[] ROWS = {"qwertyuiop", "asdfghjkl", " zxcvbnm"};

    private final Bitmap device;
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Rect dst = new Rect();

    public KeyboardPreview(Context context) {
        super(context);
        device = BitmapFactory.decodeResource(getResources(), io.github.moooooomin.key2launcher.R.drawable.key2_device);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), M3.dp(getContext(), 210));
    }

    @Override
    protected void onDraw(Canvas c) {
        Context ctx = getContext();
        LetterShortcuts shortcuts = new LetterShortcuts(ctx);
        char letter = 0;
        LetterShortcuts.Shortcut longCut = null, shortCut = null;
        for (char ch = 'a'; ch <= 'z' && letter == 0; ch++) {
            LetterShortcuts.Shortcut l = shortcuts.get(ch, LetterShortcuts.Press.LONG);
            LetterShortcuts.Shortcut s = shortcuts.get(ch, LetterShortcuts.Press.SHORT);
            if (l != null || s != null) {
                letter = ch;
                longCut = l;
                shortCut = s;
            }
        }
        boolean example = letter == 0;
        if (example) letter = 'k';
        boolean shortOn = LauncherPrefs.shortPressShortcuts(ctx);
        String upper = String.valueOf(letter).toUpperCase(Locale.ROOT);
        String longLine = Tr.t("길게 → ") + (longCut != null ? longCut.label : example ? Tr.t("카카오톡 (예시)") : Tr.t("지정 안 됨"));
        String shortLine = Tr.t("짧게 → ") + (shortOn && shortCut != null ? shortCut.label : "'" + letter + Tr.t("'로 앱 검색 시작"));

        float scale = getHeight() / (CROP_BOTTOM - CROP_TOP);
        float offX = (getWidth() - IMG_W * scale) / 2f, offY = -CROP_TOP * scale;
        c.save();
        c.translate(offX, offY);
        c.scale(scale, scale);
        dst.set(0, 0, (int) IMG_W, (int) IMG_H);
        c.drawBitmap(device, null, dst, bitmapPaint);

        // Bottom of the home screen with the callout card.
        c.save();
        c.clipRect(SCREEN);
        p.setShader(new LinearGradient(0, SCREEN.top, 0, SCREEN.bottom, new int[] {0xFF2E3A78, 0xFF7A5CA8, 0xFFE89A86},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(SCREEN, p);
        p.setShader(null);
        float cardLeft = SCREEN.left + 16 * U, cardRight = SCREEN.right - 16 * U;
        float cardTop = SCREEN.bottom - 104 * U, cardBottom = SCREEN.bottom - 14 * U;
        p.setColor(M3.color(ctx, R.attr.colorSurfaceContainerHigh));
        r.set(cardLeft, cardTop, cardRight, cardBottom);
        c.drawRoundRect(r, 22 * U, 22 * U, p);
        // Keycap with the letter.
        float capX = cardLeft + 46 * U, capY = (cardTop + cardBottom) / 2f;
        p.setColor(M3.color(ctx, R.attr.colorPrimaryContainer));
        r.set(capX - 28 * U, capY - 28 * U, capX + 28 * U, capY + 28 * U);
        c.drawRoundRect(r, 12 * U, 12 * U, p);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setTextSize(30 * U);
        text.setColor(M3.color(ctx, R.attr.colorOnPrimaryContainer));
        c.drawText(upper, capX, capY + 11 * U, text);
        text.setTextAlign(Paint.Align.LEFT);
        text.setTextSize(19 * U);
        text.setColor(M3.color(ctx, R.attr.colorOnSurface));
        c.drawText(ellipsize(longLine, cardRight - capX - 56 * U), capX + 44 * U, capY - 6 * U, text);
        text.setTypeface(Typeface.DEFAULT);
        text.setTextSize(16 * U);
        text.setColor(M3.color(ctx, R.attr.colorOnSurfaceVariant));
        c.drawText(ellipsize(shortLine, cardRight - capX - 56 * U), capX + 44 * U, capY + 22 * U, text);
        c.restore();

        // The key, lit up with a ring (a long press).
        int row = -1, col = -1;
        for (int i = 0; i < ROWS.length; i++) {
            int idx = ROWS[i].indexOf(letter);
            if (idx >= 0) {
                row = i;
                col = idx;
                break;
            }
        }
        if (row >= 0) {
            float kx = KEY_X0 + col * KEY_PITCH, ky = ROW_Y[row];
            r.set(kx + 2, ky + 12, kx + KEY_W - 10, ky + KEY_H - 4);
            p.setColor(Color.argb(190, 138, 180, 255));
            c.drawRoundRect(r, 8, 8, p);
            r.inset(-10, -10);
            p.setColor(Color.argb(110, 138, 180, 255));
            c.drawRoundRect(r, 16, 16, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6);
            p.setColor(Color.WHITE);
            r.set(kx - 14, ky - 6, kx + KEY_W + 6, ky + KEY_H + 14);
            c.drawArc(r, -90, 300, false, p);
            p.setStyle(Paint.Style.FILL);
        }
        c.restore();
    }

    private String ellipsize(String s, float max) {
        if (text.measureText(s) <= max) return s;
        while (s.length() > 1 && text.measureText(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }
}
