package io.github.moooooomin.key2launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;

import java.util.List;

import io.github.moooooomin.key2.common.ui.M3;

/**
 * Several widgets in one spot (One UI's widget stack): swipe up or down to change widget; dots on
 * the right edge show which one is up.
 */
final class WidgetStackView extends FrameLayout {

    private final List<View> widgets;
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int touchSlop;
    private int current;
    private float downX, downY, lastY;
    private boolean dragging;
    private ValueAnimator settle;

    WidgetStackView(Context context, List<View> widgets, int start) {
        super(context);
        this.widgets = widgets;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setWillNotDraw(false);
        setClipChildren(true);
        current = Math.max(0, Math.min(widgets.size() - 1, start));
        for (int i = 0; i < widgets.size(); i++) {
            View w = widgets.get(i);
            addView(w, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            w.setVisibility(i == current ? VISIBLE : INVISIBLE);
        }
    }

    int current() {
        return current;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = lastY = e.getY();
                dragging = false;
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX, dy = e.getY() - downY;
                if (widgets.size() > 1 && Math.abs(dy) > touchSlop && Math.abs(dy) > Math.abs(dx) * 1.3f) {
                    dragging = true;
                    lastY = e.getY();
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                break;
            default:
                break;
        }
        return dragging;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!dragging) return super.onTouchEvent(e);
        View w = widgets.get(current);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
                w.setTranslationY(e.getY() - downY);
                w.setAlpha(1f - Math.min(0.6f, Math.abs(e.getY() - downY) / Math.max(1f, getHeight())));
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                float dy = e.getY() - downY;
                dragging = false;
                int dir = Math.abs(dy) > getHeight() * 0.18f ? (dy < 0 ? 1 : -1) : 0;
                show(dir == 0 ? current : Math.floorMod(current + dir, widgets.size()), dir);
                return true;
            }
            default:
                return true;
        }
    }

    /** Moves to widget {@code index}; {@code dir} 1 = it comes up from below, -1 = from above, 0 = snap back. */
    private void show(int index, int dir) {
        if (settle != null) settle.cancel();
        View out = widgets.get(current);
        View in = widgets.get(index);
        float h = getHeight();
        float outStart = out.getTranslationY();
        if (index != current) {
            in.setVisibility(VISIBLE);
            in.setTranslationY(dir * h);
            in.setAlpha(1f);
        }
        int previous = current;
        current = index;
        settle = ValueAnimator.ofFloat(0f, 1f);
        settle.setDuration(220);
        settle.setInterpolator(new DecelerateInterpolator(1.5f));
        settle.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            if (previous == index) {
                out.setTranslationY(outStart * (1f - t));
                out.setAlpha(1f);
            } else {
                out.setTranslationY(outStart + (-dir * h - outStart) * t);
                in.setTranslationY(dir * h * (1f - t));
            }
            invalidate();
        });
        settle.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                for (int i = 0; i < widgets.size(); i++) {
                    View w = widgets.get(i);
                    w.setVisibility(i == current ? VISIBLE : INVISIBLE);
                    w.setTranslationY(0);
                    w.setAlpha(1f);
                }
            }
        });
        settle.start();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (widgets.size() < 2) return;
        float r = M3.dp(getContext(), 2.5f), gap = M3.dp(getContext(), 9);
        float x = getWidth() - M3.dp(getContext(), 6), y0 = getHeight() / 2f - gap * (widgets.size() - 1) / 2f;
        for (int i = 0; i < widgets.size(); i++) {
            dot.setColor(i == current ? 0xFFFFFFFF : 0x80FFFFFF);
            dot.setShadowLayer(M3.dp(getContext(), 2), 0, 0, 0x88000000);
            canvas.drawCircle(x, y0 + i * gap, i == current ? r * 1.3f : r, dot);
        }
    }
}
