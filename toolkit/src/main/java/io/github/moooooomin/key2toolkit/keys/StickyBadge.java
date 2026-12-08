package io.github.moooooomin.key2toolkit.keys;

import android.accessibilityservice.AccessibilityService;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import io.github.moooooomin.key2.common.ui.M3;

/** A small pill at the top of the screen while Shift or Alt is stuck ("⇧", "⇧ 고정", "Alt"). */
final class StickyBadge {

    private final AccessibilityService service;
    private final WindowManager wm;
    private TextView view;

    StickyBadge(AccessibilityService service) {
        this.service = service;
        wm = service.getSystemService(WindowManager.class);
    }

    void show(String text) {
        if (text == null || text.isEmpty()) {
            hide();
            return;
        }
        if (view == null) {
            view = new TextView(service);
            view.setTextColor(0xFFFFFFFF);
            view.setTextSize(13);
            int p = M3.dp(service, 10);
            view.setPadding(p, M3.dp(service, 4), p, M3.dp(service, 4));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xCC1F2937);
            bg.setCornerRadius(M3.dp(service, 14));
            view.setBackground(bg);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            lp.y = M3.dp(service, 30);
            try {
                wm.addView(view, lp);
            } catch (RuntimeException e) {
                view = null;
                return;
            }
        }
        view.setText(text);
        view.setVisibility(View.VISIBLE);
    }

    void hide() {
        if (view == null) return;
        try {
            wm.removeView(view);
        } catch (RuntimeException ignored) {
            // already gone
        }
        view = null;
    }
}
