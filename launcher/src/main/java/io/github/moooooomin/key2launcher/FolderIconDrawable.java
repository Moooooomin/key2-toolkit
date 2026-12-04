package io.github.moooooomin.key2launcher;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.util.List;

/** Folder icon: a frosted circle with the first four app icons inside, 2 x 2. */
final class FolderIconDrawable extends Drawable {

    private final List<Drawable> icons;
    private final Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);

    FolderIconDrawable(List<Drawable> icons, int backgroundColor) {
        this.icons = icons;
        background.setColor(backgroundColor);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(0x55FFFFFF);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        float r = Math.min(b.width(), b.height()) / 2f;
        canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), r, background);
        ring.setStrokeWidth(r * 0.04f);
        canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), r - ring.getStrokeWidth() / 2f, ring);
        float cell = r * 0.62f, gap = r * 0.08f;
        float startX = b.exactCenterX() - cell - gap / 2f, startY = b.exactCenterY() - cell - gap / 2f;
        for (int i = 0; i < Math.min(4, icons.size()); i++) {
            int x = Math.round(startX + (i % 2) * (cell + gap)), y = Math.round(startY + (i / 2) * (cell + gap));
            Drawable d = icons.get(i);
            Rect old = d.copyBounds();
            d.setBounds(x, y, x + Math.round(cell), y + Math.round(cell));
            d.draw(canvas);
            d.setBounds(old);
        }
    }

    @Override public void setAlpha(int alpha) { background.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter cf) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
