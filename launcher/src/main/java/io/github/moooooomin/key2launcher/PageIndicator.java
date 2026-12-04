package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import io.github.moooooomin.key2.common.ui.M3;

/** Page dots above the dock (hidden when there is only one page). */
public final class PageIndicator extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private int count = 1, current;

    public PageIndicator(Context context) {
        super(context);
    }

    public void set(int count, int current) {
        this.count = count;
        this.current = current;
        setVisibility(count > 1 ? VISIBLE : INVISIBLE);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), M3.dp(getContext(), 14));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = M3.dp(getContext(), 6), gap = M3.dp(getContext(), 6), active = M3.dp(getContext(), 18);
        float total = (count - 1) * (d + gap) + active;
        float x = (getWidth() - total) / 2f, cy = getHeight() / 2f;
        for (int i = 0; i < count; i++) {
            float w = i == current ? active : d;
            p.setColor(i == current ? 0xFFFFFFFF : 0x80FFFFFF);
            p.setShadowLayer(M3.dp(getContext(), 2), 0, 0, 0x66000000);
            r.set(x, cy - d / 2f, x + w, cy + d / 2f);
            canvas.drawRoundRect(r, d / 2f, d / 2f, p);
            x += w + gap;
        }
    }
}
