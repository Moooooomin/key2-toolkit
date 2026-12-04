package io.github.moooooomin.key2toolkit.touchpad;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * The mouse pointer of the cursor mode: an arrow in a full-screen accessibility overlay that never
 * takes touches (taps go to the app under it). The arrow moves by translation inside the overlay,
 * which only redraws on the next frame; moving a small window instead meant a window-manager
 * relayout for every touch pad event and a jerky pointer. It fades out when the pad is left alone.
 */
final class PointerOverlay {

    private static final long HIDE_AFTER_MS = 4000;

    private final AccessibilityService service;
    private final WindowManager windowManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final android.widget.FrameLayout view;
    private final Arrow arrow;
    private final WindowManager.LayoutParams params;
    private final Runnable hide = this::hide;
    private final int size;
    private boolean added;
    private float x = -1, y = -1;

    PointerOverlay(AccessibilityService service) {
        this.service = service;
        windowManager = service.getSystemService(WindowManager.class);
        float density = service.getResources().getDisplayMetrics().density;
        size = Math.round(26 * density);
        arrow = new Arrow(service, density);
        view = new android.widget.FrameLayout(service);
        view.addView(arrow, new android.widget.FrameLayout.LayoutParams(size, size));
        params = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        params.setTitle("KEY2 pointer");
    }

    Rect screen() {
        return windowManager.getCurrentWindowMetrics().getBounds();
    }

    float x() {
        ensurePosition();
        return x;
    }

    float y() {
        ensurePosition();
        return y;
    }

    boolean isShown() {
        return added && view.getAlpha() > 0f;
    }

    void moveBy(float dx, float dy) {
        ensurePosition();
        Rect b = screen();
        x = Math.max(0, Math.min(b.width() - 1, x + dx));
        y = Math.max(0, Math.min(b.height() - 1, y + dy));
        show();
    }

    /** Shows the pointer where it is (in the middle of the screen the first time). */
    void show() {
        ensurePosition();
        arrow.setTranslationX(x);
        arrow.setTranslationY(y);
        if (!added) {
            try {
                windowManager.addView(view, params);
                added = true;
            } catch (RuntimeException e) {
                added = false;
                return;
            }
        }
        view.animate().cancel();
        view.setAlpha(1f);
        handler.removeCallbacks(hide);
        handler.postDelayed(hide, HIDE_AFTER_MS);
    }

    /** Briefly shrinks the arrow: a click happened here. */
    void pulse() {
        if (!added) {
            return;
        }
        arrow.animate().cancel();
        arrow.setScaleX(0.8f);
        arrow.setScaleY(0.8f);
        arrow.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
    }

    void hide() {
        handler.removeCallbacks(hide);
        if (added) {
            view.animate().alpha(0f).setDuration(250).withEndAction(this::remove).start();
        }
    }

    void remove() {
        handler.removeCallbacks(hide);
        if (added) {
            try {
                windowManager.removeView(view);
            } catch (RuntimeException ignored) {
                // already gone
            }
            added = false;
        }
    }

    private void ensurePosition() {
        if (x < 0 || y < 0) {
            Rect b = screen();
            x = b.width() / 2f;
            y = b.height() * 0.45f;
        }
    }

    /** An arrow pointer with its tip at the view's top-left corner: white with a dark edge, like a desktop pointer. */
    private static final class Arrow extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        Arrow(Context context, float density) {
            super(context);
            fill.setColor(0xFFFFFFFF);
            edge.setColor(0xE6000000);
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(1.6f * density);
            edge.setStrokeJoin(Paint.Join.ROUND);
            float d = density;
            path.moveTo(1.5f * d, 1.5f * d);
            path.lineTo(1.5f * d, 19f * d);
            path.lineTo(6f * d, 14.8f * d);
            path.lineTo(9.2f * d, 22f * d);
            path.lineTo(12.4f * d, 20.6f * d);
            path.lineTo(9.3f * d, 13.6f * d);
            path.lineTo(15f * d, 13.6f * d);
            path.close();
            setPivotX(0f);
            setPivotY(0f);
            setLayerType(LAYER_TYPE_HARDWARE, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            canvas.drawPath(path, fill);
            canvas.drawPath(path, edge);
        }
    }
}
