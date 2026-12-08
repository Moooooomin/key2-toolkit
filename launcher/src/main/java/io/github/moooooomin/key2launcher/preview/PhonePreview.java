package io.github.moooooomin.key2launcher.preview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.google.android.material.R;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.Tr;

/**
 * Base for the small "how it looks" pictures in settings: a KEY2-sized phone (411 x 617 dp screen)
 * with a sample wallpaper, drawn live from the current settings. Subclasses read the launcher
 * preferences in {@link #onDraw} and settings call {@link #invalidate()} after every change.
 *
 * <p>All coordinates handed to the helpers are phone dp; {@link #x}/{@link #y} turn them into pixels
 * for the phone set up by {@link #beginPhone}.
 */
public abstract class PhonePreview extends View {

    public static final float PHONE_W = 411f, PHONE_H = 617f;

    /** Sample apps: name and icon color (the glyph is the first letter of the name). */
    protected static final String[] APP_NAMES = {Tr.t("메시지"), Tr.t("날씨"), Tr.t("캘린더"), Tr.t("지도"), Tr.t("사진"), Tr.t("음악"), Tr.t("메일"), Tr.t("메모"),
            Tr.t("시계"), Tr.t("계산기"), Tr.t("카메라"), Tr.t("설정")};
    protected static final int[] APP_COLORS = {0xFF1A73E8, 0xFF3A8DDE, 0xFF4285F4, 0xFF34A853, 0xFFEA4335, 0xFFFF6D00,
            0xFFD93025, 0xFFF9AB00, 0xFF5E35B1, 0xFF00897B, 0xFF455A64, 0xFF607D8B};

    protected final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final RectF r = new RectF();
    private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int heightDp;
    /** Pixels per phone dp, and the screen's top-left corner, for the phone being drawn. */
    protected float k = 1f, ox, oy;
    /** Icon shape for {@link #appIcon} (IconShapes code; the system shape draws as a circle). */
    protected int iconShape;

    protected PhonePreview(Context context, int heightDp) {
        super(context);
        this.heightDp = heightDp;
        text.setTextAlign(Paint.Align.CENTER);
        dash.setStyle(Paint.Style.STROKE);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), M3.dp(getContext(), heightDp));
    }

    protected int color(int attr) {
        return M3.color(getContext(), attr);
    }

    protected float x(float dp) { return ox + dp * k; }
    protected float y(float dp) { return oy + dp * k; }

    /** Phone body, then clips to its screen. Pair with {@link #endPhone}. */
    protected void beginPhone(Canvas c, float left, float top, float scale) {
        k = scale;
        ox = left;
        oy = top;
        float w = PHONE_W * k, h = PHONE_H * k, corner = 18 * k;
        p.setColor(0xFF1B1C1E);
        r.set(left - 6 * k, top - 6 * k, left + w + 6 * k, top + h + 6 * k);
        c.drawRoundRect(r, corner + 6 * k, corner + 6 * k, p);
        r.set(left, top, left + w, top + h);
        path.reset();
        path.addRoundRect(r, corner, corner, Path.Direction.CW);
        c.save();
        c.clipPath(path);
    }

    protected void endPhone(Canvas c) {
        c.restore();
    }

    /** A centred phone that fills the view's height ({@code shownDp} of the screen, cut at the bottom when less than all). */
    protected void beginCenteredPhone(Canvas c, float shownDp) {
        boolean cut = shownDp < PHONE_H;
        float scale = getHeight() / (shownDp + (cut ? 10f : 16f));
        beginPhone(c, (getWidth() - PHONE_W * scale) / 2f, (cut ? 10f : 8f) * scale, scale);
    }

    /** Sample wallpaper: a dusk sky over hills, so it never looks like the weather sky. */
    protected void wallpaper(Canvas c) {
        p.setShader(new LinearGradient(0, y(0), 0, y(PHONE_H), new int[] {0xFF2E3A78, 0xFF7A5CA8, 0xFFE89A86},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(x(0), y(0), x(PHONE_W), y(PHONE_H), p);
        p.setShader(null);
        p.setColor(0xFF5B4A8C);
        path.reset();
        path.moveTo(x(0), y(430));
        path.quadTo(x(90), y(380), x(180), y(420));
        path.quadTo(x(280), y(465), x(PHONE_W), y(395));
        path.lineTo(x(PHONE_W), y(PHONE_H));
        path.lineTo(x(0), y(PHONE_H));
        path.close();
        c.drawPath(path, p);
        p.setColor(0xFF2C2752);
        path.reset();
        path.moveTo(x(0), y(505));
        path.quadTo(x(140), y(440), x(250), y(492));
        path.quadTo(x(330), y(528), x(PHONE_W), y(470));
        path.lineTo(x(PHONE_W), y(PHONE_H));
        path.lineTo(x(0), y(PHONE_H));
        path.close();
        c.drawPath(path, p);
    }

    /** Time on the left, signal and battery on the right. */
    protected void statusBar(Canvas c, int color) {
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setTextAlign(Paint.Align.LEFT);
        text.setTextSize(12 * k);
        text.setColor(color);
        text.clearShadowLayer();
        c.drawText("10:00", x(16), y(17), text);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.DEFAULT);
        p.setColor(color);
        for (int i = 0; i < 4; i++) {
            r.set(x(352 + i * 4), y(16 - 2 - i * 2), x(354.5f + i * 4), y(16));
            c.drawRect(r, p);
        }
        r.set(x(372), y(8), x(390), y(16));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * k);
        c.drawRoundRect(r, 2 * k, 2 * k, p);
        p.setStyle(Paint.Style.FILL);
        r.set(x(373.5f), y(9.5f), x(386), y(14.5f));
        c.drawRect(r, p);
        r.set(x(390.5f), y(10.5f), x(392), y(13.5f));
        c.drawRect(r, p);
    }

    /** App icon at a centre in phone dp; {@code themed} draws it in the theme's one-colour style. */
    protected void appIcon(Canvas c, float cx, float cy, float d, int app, boolean themed) {
        appIcon(c, cx, cy, d, app, themed, APP_NAMES[app % APP_NAMES.length]);
    }

    /** Same, with the glyph taken from {@code name} (the colour still comes from {@code app}). */
    protected void appIcon(Canvas c, float cx, float cy, float d, int app, boolean themed, String name) {
        String glyph = name.substring(0, 1);
        p.setColor(themed ? color(R.attr.colorSecondaryContainer) : APP_COLORS[app % APP_COLORS.length]);
        if (iconShape == 0 || themed) {
            c.drawCircle(x(cx), y(cy), d / 2f * k, p);
        } else {
            r.set(x(cx - d / 2f), y(cy - d / 2f), x(cx + d / 2f), y(cy + d / 2f));
            c.drawPath(io.github.moooooomin.key2launcher.IconShapes.path(iconShape, r), p);
        }
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setTextSize(d * 0.42f * k);
        text.setColor(themed ? color(R.attr.colorOnSecondaryContainer) : Color.WHITE);
        text.clearShadowLayer();
        c.drawText(glyph, x(cx), y(cy) + d * 0.15f * k, text);
        text.setTypeface(Typeface.DEFAULT);
    }

    /** Centred text in phone dp; {@code shadow} for white text over the wallpaper. */
    protected void label(Canvas c, String s, float cx, float baseline, float size, int color, boolean shadow) {
        text.setTextSize(size * k);
        text.setColor(color);
        if (shadow) text.setShadowLayer(size * 0.25f * k, 0, 0.6f * k, 0xAA000000); else text.clearShadowLayer();
        c.drawText(s, x(cx), y(baseline), text);
        text.clearShadowLayer();
    }

    /** Notification badge with a number (number badges setting). */
    protected void countBadge(Canvas c, float cx, float cy, float d, int count) {
        float h = Math.max(16, d * 0.34f), w = h;
        float right = cx + d / 2f + h * 0.15f, top = cy - d / 2f - h * 0.15f;
        p.setColor(Color.WHITE);
        r.set(x(right - w - 1.5f), y(top - 1.5f), x(right + 1.5f), y(top + h + 1.5f));
        c.drawRoundRect(r, h * k, h * k, p);
        p.setColor(color(R.attr.colorPrimary));
        r.set(x(right - w), y(top), x(right), y(top + h));
        c.drawRoundRect(r, h * k, h * k, p);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label(c, String.valueOf(count), right - w / 2f, top + h * 0.73f, h * 0.66f, color(R.attr.colorOnPrimary), false);
        text.setTypeface(Typeface.DEFAULT);
    }

    /** Notification dot on an icon's top-right corner (same look as the home screen). */
    protected void dot(Canvas c, float cx, float cy, float d) {
        float rr = d * 0.11f, dx = cx + d / 2f - rr * 1.1f, dy = cy - d / 2f + rr * 1.1f;
        p.setColor(Color.WHITE);
        c.drawCircle(x(dx), y(dy), (rr + 1.5f) * k, p);
        p.setColor(color(R.attr.colorPrimary));
        c.drawCircle(x(dx), y(dy), rr * k, p);
    }

    /** Three small dots under an icon: the app has a popup widget. */
    protected void popupHint(Canvas c, float cx, float iconBottom) {
        p.setColor(0xE6FFFFFF);
        p.setShadowLayer(2 * k, 0, 0, 0x99000000);
        for (int i = -1; i <= 1; i++) c.drawCircle(x(cx + i * 5), y(iconBottom + 3), 1.6f * k, p);
        p.clearShadowLayer();
    }

    /** The home search bar in phone dp: style 0 solid, 1 translucent, 2 clear; size 0..2. */
    protected void searchPill(Canvas c, float x0, float y0, float x1, float height, int style, int size) {
        r.set(x(x0), y(y0), x(x1), y(y0 + height));
        float radius = height / 2f * k;
        int fg;
        if (style == 2) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * k);
            p.setColor(0x8CFFFFFF);
            c.drawRoundRect(r, radius, radius, p);
            p.setStyle(Paint.Style.FILL);
            fg = Color.WHITE;
        } else {
            int container = color(R.attr.colorSurfaceContainerHigh);
            p.setColor((container & 0x00FFFFFF) | (style == 1 ? 0x8C000000 : 0xF0000000));
            c.drawRoundRect(r, radius, radius, p);
            fg = style == 1 ? Color.WHITE : color(R.attr.colorOnSurfaceVariant);
        }
        float cy = y0 + height / 2f;
        searchGlyph(c, x0 + 30, cy, fg);
        float textSize = size == 0 ? 14 : size == 2 ? 18 : 16;
        text.setTextAlign(Paint.Align.LEFT);
        text.setTextSize(textSize * k);
        text.setColor(fg);
        if (style == 2) text.setShadowLayer(4 * k, 0, k, 0xCC000000); else text.clearShadowLayer();
        c.drawText(Tr.t("앱 검색 · 바로 타이핑해도 돼요"), x(x0 + 54), y(cy + textSize * 0.36f), text);
        text.clearShadowLayer();
        text.setTextAlign(Paint.Align.CENTER);
        p.setColor(style == 0 ? color(R.attr.colorOnSurface) : Color.WHITE);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                c.drawCircle(x(x1 - 30 + (j - 1) * 6), y(cy + (i - 1) * 6), 1.6f * k, p);
            }
        }
    }

    /** Magnifier icon centred at a point in phone dp. */
    protected void searchGlyph(Canvas c, float cx, float cy, int color) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f * k);
        p.setColor(color);
        c.drawCircle(x(cx), y(cy - 2), 7 * k, p);
        c.drawLine(x(cx + 5), y(cy + 3), x(cx + 10), y(cy + 8), p);
        p.setStyle(Paint.Style.FILL);
    }

    /** A vector icon from resources, tinted, centred at a point in phone dp. */
    protected void vector(Canvas c, int res, float cx, float cy, float size, int color) {
        Drawable d = getContext().getDrawable(res);
        if (d == null) return;
        d = d.mutate();
        d.setTint(color);
        int half = Math.round(size / 2f * k);
        d.setBounds(Math.round(x(cx)) - half, Math.round(y(cy)) - half, Math.round(x(cx)) + half, Math.round(y(cy)) + half);
        d.draw(c);
    }

    /** Dashed outline that points at the part a setting changes. */
    protected void focusRing(Canvas c, float x0, float y0, float x1, float y1, float radius) {
        dash.setStrokeWidth(2f * k);
        dash.setPathEffect(new DashPathEffect(new float[] {7 * k, 5 * k}, 0));
        dash.setColor(0xFFFFFFFF);
        dash.setShadowLayer(3 * k, 0, 0, 0xCC000000);
        r.set(x(x0 - 5), y(y0 - 5), x(x1 + 5), y(y1 + 5));
        c.drawRoundRect(r, (radius + 5) * k, (radius + 5) * k, dash);
        dash.clearShadowLayer();
    }
}
