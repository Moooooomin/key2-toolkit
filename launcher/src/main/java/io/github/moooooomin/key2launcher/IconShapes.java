package io.github.moooooomin.key2launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import io.github.moooooomin.key2.common.Tr;

/**
 * Icon shapes (like Pixel's "앱 아이콘 모양" or Lawnchair): adaptive icons are cut to the shape; old
 * square icons sit on a white shape, smaller, so every icon matches.
 */
public final class IconShapes {

    public static final int SYSTEM = 0, CIRCLE = 1, SQUIRCLE = 2, ROUNDED = 3, TEARDROP = 4;
    public static final String[] NAMES = {Tr.t("기본"), Tr.t("원"), Tr.t("스퀘어클"), Tr.t("둥근 사각형"), Tr.t("물방울")};

    private IconShapes() {
    }

    /** The shape as a path filling {@code r}. */
    public static Path path(int shape, RectF r) {
        Path p = new Path();
        float w = r.width(), h = r.height();
        switch (shape) {
            case CIRCLE:
                p.addOval(r, Path.Direction.CW);
                break;
            case SQUIRCLE: {
                // Superellipse |x|^4 + |y|^4 = 1 sampled around.
                int n = 72;
                for (int i = 0; i < n; i++) {
                    double t = 2 * Math.PI * i / n;
                    double c = Math.cos(t), s = Math.sin(t);
                    float x = (float) (Math.signum(c) * Math.pow(Math.abs(c), 0.5));
                    float y = (float) (Math.signum(s) * Math.pow(Math.abs(s), 0.5));
                    float px = r.centerX() + x * w / 2f, py = r.centerY() + y * h / 2f;
                    if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
                }
                p.close();
                break;
            }
            case ROUNDED:
                p.addRoundRect(r, w * 0.22f, h * 0.22f, Path.Direction.CW);
                break;
            case TEARDROP: {
                float big = w / 2f, small = w * 0.12f;
                p.addRoundRect(r, new float[] {big, big, big, big, small, small, big, big}, Path.Direction.CW);
                break;
            }
            default:
                p.addRect(r, Path.Direction.CW);
        }
        return p;
    }

    /** The icon in the chosen shape; {@link #SYSTEM} leaves it as the app made it. */
    public static Drawable apply(Drawable icon, int shape) {
        if (shape == SYSTEM || icon == null) return icon;
        return new Shaped(icon, shape);
    }

    private static final class Shaped extends Drawable {
        private final Drawable icon;
        private final int shape;
        private final Paint plate = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();
        private final Rect layer = new Rect();

        Shaped(Drawable icon, int shape) {
            this.icon = icon;
            this.shape = shape;
            plate.setColor(0xFFF8F8F8);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            rf.set(b);
            Path clip = path(shape, rf);
            canvas.save();
            canvas.clipPath(clip);
            if (icon instanceof AdaptiveIconDrawable) {
                // Adaptive layers are 108 dp with the icon's 72 dp in the middle: draw them 1.5x.
                AdaptiveIconDrawable a = (AdaptiveIconDrawable) icon;
                int extra = Math.round(b.width() * 0.25f);
                layer.set(b.left - extra, b.top - extra, b.right + extra, b.bottom + extra);
                Drawable bg = a.getBackground(), fg = a.getForeground();
                if (bg != null) {
                    bg.setBounds(layer);
                    bg.draw(canvas);
                } else {
                    canvas.drawPath(clip, plate);
                }
                if (fg != null) {
                    fg.setBounds(layer);
                    fg.draw(canvas);
                }
            } else {
                canvas.drawPath(clip, plate);
                int inset = Math.round(b.width() * 0.16f);
                icon.setBounds(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
                icon.draw(canvas);
            }
            canvas.restore();
        }

        @Override public void setAlpha(int alpha) { icon.setAlpha(alpha); plate.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter filter) { icon.setColorFilter(filter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public int getIntrinsicWidth() { return icon.getIntrinsicWidth(); }
        @Override public int getIntrinsicHeight() { return icon.getIntrinsicHeight(); }
    }
}
