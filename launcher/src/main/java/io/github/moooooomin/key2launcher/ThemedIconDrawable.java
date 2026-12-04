package io.github.moooooomin.key2launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Themed icon (Android 13 style): the app's monochrome layer, tinted, on a circle in the theme colors. */
final class ThemedIconDrawable extends Drawable {

    private final Drawable mono;
    private final Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();

    ThemedIconDrawable(Drawable mono, int backgroundColor, int foregroundColor) {
        this.mono = mono.mutate();
        this.mono.setTint(foregroundColor);
        background.setColor(backgroundColor);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        float r = Math.min(b.width(), b.height()) / 2f;
        canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), r, background);
        // Adaptive icon layers are 108 units with the visible 72 in the middle: draw them 1.5x larger.
        int pad = Math.round(b.width() * 0.25f);
        mono.setBounds(b.left - pad, b.top - pad, b.right + pad, b.bottom + pad);
        clip.reset();
        clip.addCircle(b.exactCenterX(), b.exactCenterY(), r, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        mono.draw(canvas);
        canvas.restore();
    }

    @Override public void setAlpha(int alpha) { background.setAlpha(alpha); mono.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter cf) { mono.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
