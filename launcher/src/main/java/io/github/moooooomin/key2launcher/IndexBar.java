package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import com.google.android.material.R;

import io.github.moooooomin.key2.common.ui.M3;

import java.util.ArrayList;
import java.util.List;

/** Fast scroller for the drawer: ㄱ..ㅎ then A..Z (only letters that have apps). Tap or slide along it. */
public final class IndexBar extends View {

    public interface Listener {
        void onIndex(String key, float y);
        void onRelease();
    }

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint active = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private List<String> keys = new ArrayList<>();
    private int current = -1;
    private boolean touching;
    private Listener listener;

    public IndexBar(Context context) {
        super(context);
        text.setTextAlign(Paint.Align.CENTER);
        text.setColor(M3.color(context, R.attr.colorOnSurfaceVariant));
        text.setFakeBoldText(true);
        active.setColor(M3.color(context, R.attr.colorPrimary));
        track.setColor((M3.color(context, R.attr.colorSurfaceContainerHighest) & 0x00FFFFFF) | 0xCC000000);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setKeys(List<String> keys) {
        this.keys = keys;
        current = -1;
        invalidate();
    }

    private float step() {
        return keys.isEmpty() ? 0 : (getHeight() - getPaddingTop() - getPaddingBottom()) / (float) keys.size();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (keys.isEmpty()) {
            return;
        }
        float step = step();
        if (touching) {
            rect.set(0, getPaddingTop() - M3.dp(getContext(), 4), getWidth(), getHeight() - getPaddingBottom() + M3.dp(getContext(), 4));
            canvas.drawRoundRect(rect, getWidth() / 2f, getWidth() / 2f, track);
        }
        float size = Math.min(step * 0.78f, M3.dp(getContext(), 12));
        text.setTextSize(size);
        for (int i = 0; i < keys.size(); i++) {
            float cy = getPaddingTop() + step * (i + 0.5f);
            if (i == current && touching) {
                canvas.drawCircle(getWidth() / 2f, cy, Math.max(size * 0.8f, step * 0.48f), active);
                text.setColor(M3.color(getContext(), R.attr.colorOnPrimary));
            } else {
                text.setColor(M3.color(getContext(), R.attr.colorOnSurfaceVariant));
            }
            canvas.drawText(keys.get(i), getWidth() / 2f, cy + size * 0.36f, text);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (keys.isEmpty()) {
            return false;
        }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                touching = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                int i = (int) Math.floor((e.getY() - getPaddingTop()) / step());
                i = Math.max(0, Math.min(keys.size() - 1, i));
                if (i != current) {
                    current = i;
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                    if (listener != null) listener.onIndex(keys.get(i), getPaddingTop() + step() * (i + 0.5f));
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                touching = false;
                current = -1;
                invalidate();
                if (listener != null) listener.onRelease();
                return true;
            default:
                return true;
        }
    }
}
