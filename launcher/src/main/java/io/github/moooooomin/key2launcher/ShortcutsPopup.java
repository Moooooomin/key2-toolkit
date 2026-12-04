package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.pm.ShortcutInfo;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.R;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

import io.github.moooooomin.key2.common.ui.M3;

/**
 * The app's shortcuts in a small card next to its icon, shown on a long press when the app has
 * some (moving the finger instead drags the icon, as before). Tap a shortcut to open it; long-press
 * it to drag it to the home screen.
 */
final class ShortcutsPopup extends FrameLayout {

    interface Listener {
        void onLaunch(ShortcutInfo shortcut, View row);
        void onDrag(ShortcutInfo shortcut, View row, View icon);
        void onClosed();
    }

    private final MaterialCardView card;
    private final View anchor;
    private final Listener listener;
    private boolean closing, closed;

    ShortcutsPopup(Context context, List<ShortcutInfo> shortcuts, DeepShortcuts deep, View anchor, Listener listener) {
        super(context);
        this.anchor = anchor;
        this.listener = listener;
        setClickable(true);
        setOnClickListener(v -> close());

        card = new MaterialCardView(context);
        card.setRadius(M3.dp(context, 20));
        card.setCardElevation(M3.dp(context, 6));
        card.setStrokeWidth(0);
        card.setCardBackgroundColor(M3.color(context, R.attr.colorSurfaceContainer));
        card.setClickable(true);
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, M3.dp(context, 6), 0, M3.dp(context, 6));
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        for (ShortcutInfo s : shortcuts) {
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(M3.dp(context, 16), 0, M3.dp(context, 20), 0);
            row.setBackgroundResource(ripple.resourceId);
            ImageView icon = new ImageView(context);
            icon.setImageDrawable(deep.icon(s));
            row.addView(icon, new LinearLayout.LayoutParams(M3.dp(context, 28), M3.dp(context, 28)));
            CharSequence label = s.getShortLabel() != null ? s.getShortLabel() : s.getLongLabel();
            TextView text = M3.textView(context, label == null ? "" : label, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface);
            text.setPadding(M3.dp(context, 14), 0, 0, 0);
            text.setSingleLine(true);
            text.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.setOnClickListener(v -> {
                listener.onLaunch(s, v);
                close();
            });
            row.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                listener.onDrag(s, v, icon);
                closeNow();
                return true;
            });
            list.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(context, 52)));
        }
        card.addView(list);
        addView(card, new LayoutParams(M3.dp(context, 248), ViewGroup.LayoutParams.WRAP_CONTENT));
        card.setAlpha(0f);
        card.setScaleX(0.92f);
        card.setScaleY(0.92f);
        post(() -> card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(150).start());
    }

    /** Places the card above the icon, or below it when there is no room above. */
    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        int[] me = new int[2], a = new int[2];
        getLocationInWindow(me);
        anchor.getLocationInWindow(a);
        int ax = a[0] - me[0], ay = a[1] - me[1];
        int cw = card.getMeasuredWidth(), ch = card.getMeasuredHeight();
        int margin = M3.dp(getContext(), 12), gap = M3.dp(getContext(), 6);
        int x = Math.max(margin, Math.min(getWidth() - margin - cw, ax + anchor.getWidth() / 2 - cw / 2));
        int y = ay - ch - gap;
        if (y < getRootWindowInsets().getStableInsetTop() + margin) y = ay + anchor.getHeight() + gap;
        y = Math.max(margin, Math.min(getHeight() - ch - margin, y));
        card.layout(x, y, x + cw, y + ch);
        card.setPivotX(Math.max(0, Math.min(cw, ax + anchor.getWidth() / 2f - x)));
        card.setPivotY(y < ay ? ch : 0);
    }

    void close() {
        if (closing) return;
        closing = true;
        card.animate().alpha(0f).scaleX(0.95f).scaleY(0.95f).setDuration(110).withEndAction(this::closeNow).start();
    }

    void closeNow() {
        if (closed) return;
        closed = true;
        if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
        listener.onClosed();
    }
}
