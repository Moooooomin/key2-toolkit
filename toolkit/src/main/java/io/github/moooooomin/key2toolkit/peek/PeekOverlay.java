package io.github.moooooomin.key2toolkit.peek;

import android.accessibilityservice.AccessibilityService;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;

/**
 * Peek (like BlackBerry 10): while a key is held, a card at the top of the screen shows the newest
 * notifications; letting go hides it. Drawn as an accessibility overlay, so it never takes focus or
 * touches.
 */
public final class PeekOverlay {

    /** One line of the card. */
    public static final class Row {
        public final String pkg, app, title, text;
        final long when;

        public Row(String pkg, String app, String title, String text, long when) {
            this.pkg = pkg;
            this.app = app;
            this.title = title;
            this.text = text;
            this.when = when;
        }
    }

    private final AccessibilityService service;
    private final WindowManager wm;
    private View card;

    public PeekOverlay(AccessibilityService service) {
        this.service = service;
        wm = service.getSystemService(WindowManager.class);
    }

    public boolean shown() {
        return card != null;
    }

    /** Shows up to five rows, or {@code empty} as a single line when there are none. */
    public void show(List<Row> rows, String empty) {
        hide();
        LinearLayout box = new LinearLayout(service);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = M3.dp(service, 14);
        box.setPadding(pad, M3.dp(service, 10), pad, M3.dp(service, 10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF0202327);
        bg.setCornerRadius(M3.dp(service, 18));
        box.setBackground(bg);
        TextView head = text(Tr.t("최근 알림"), 12, 0xFF9AA4B2, false);
        box.addView(head);
        if (rows.isEmpty()) {
            box.addView(text(empty, 14, 0xFFE6E8EB, false));
        }
        PackageManager pm = service.getPackageManager();
        for (int i = 0; i < Math.min(5, rows.size()); i++) {
            Row r = rows.get(i);
            LinearLayout line = new LinearLayout(service);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(0, M3.dp(service, 6), 0, 0);
            ImageView icon = new ImageView(service);
            try {
                Drawable d = pm.getApplicationIcon(r.pkg);
                icon.setImageDrawable(d);
            } catch (PackageManager.NameNotFoundException ignored) {
                // no icon
            }
            int s = M3.dp(service, 22);
            line.addView(icon, new LinearLayout.LayoutParams(s, s));
            LinearLayout words = new LinearLayout(service);
            words.setOrientation(LinearLayout.VERTICAL);
            words.setPadding(M3.dp(service, 10), 0, 0, 0);
            String meta = r.app + " · " + DateUtils.getRelativeTimeSpanString(r.when, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
            words.addView(text(meta, 11, 0xFF9AA4B2, false));
            if (!TextUtils.isEmpty(r.title)) words.addView(text(r.title, 14, 0xFFFFFFFF, true));
            if (!TextUtils.isEmpty(r.text)) words.addView(text(r.text, 13, 0xFFD5D9DE, false));
            line.addView(words, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(line);
        }
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP;
        int margin = M3.dp(service, 10);
        lp.y = M3.dp(service, 34);
        box.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout frame = new LinearLayout(service);
        frame.setPadding(margin, 0, margin, 0);
        frame.addView(box);
        try {
            wm.addView(frame, lp);
            card = frame;
        } catch (RuntimeException ignored) {
            card = null;
        }
    }

    public void hide() {
        if (card == null) return;
        try {
            wm.removeView(card);
        } catch (RuntimeException ignored) {
            // already gone
        }
        card = null;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(service);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
}
