package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import io.github.moooooomin.key2.common.ui.M3;

/** Icon + label, used on the home grid, in the dock and in the drawer. */
public final class AppCell extends LinearLayout {

    public final ImageView icon;
    public final TextView label;
    private AppRepository.App app;
    private boolean dot;
    private int count;
    private boolean popupHint;
    private int folder = -1;
    /** Label size (sp) and badge style, from settings (set before the cells are made). */
    private static float labelSp = 12f;
    private static boolean numbers;
    private final android.graphics.Paint badgeText = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF badgeRect = new android.graphics.RectF();

    public static void setStyle(float labelSizeSp, boolean numberBadges) {
        labelSp = labelSizeSp;
        numbers = numberBadges;
    }
    private final android.graphics.Paint dotPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

    /** {@code onWallpaper}: white label with a shadow (home); otherwise theme colors (drawer). */
    public AppCell(Context context, int iconPx, boolean onWallpaper) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = M3.dp(context, 6);
        setPadding(0, pad, 0, pad);
        icon = new ImageView(context);
        addView(icon, new LayoutParams(iconPx, iconPx));
        label = new TextView(context);
        label.setTextColor(onWallpaper ? Color.WHITE : M3.color(context, com.google.android.material.R.attr.colorOnSurface));
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, labelSp);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setMaxLines(1);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER);
        if (onWallpaper) {
            label.setShadowLayer(M3.dp(context, 4), 0, M3.dp(context, 1), 0xCC000000);
        }
        label.setPadding(M3.dp(context, 2), M3.dp(context, 4), M3.dp(context, 2), 0);
        addView(label, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** A folder (or anything that isn't an app): just an icon and a label. */
    public void bindCustom(Drawable drawable, String text, boolean showLabel) {
        this.app = null;
        icon.setImageDrawable(drawable);
        label.setText(text);
        label.setVisibility(showLabel ? VISIBLE : GONE);
        setContentDescription(text);
    }

    /** Three small dots under the icon: this app has a widget that pops up when you swipe up on it (BlackBerry style). */
    public void setPopupHint(boolean hint) {
        if (hint != popupHint) {
            popupHint = hint;
            invalidate();
        }
    }

    public void bind(AppRepository.App app, Drawable drawable, boolean showLabel) {
        this.app = app;
        icon.setImageDrawable(drawable);
        label.setText(app.label);
        label.setVisibility(showLabel ? VISIBLE : GONE);
        setContentDescription(app.label);
    }

    public AppRepository.App app() {
        return app;
    }

    /** The folder this cell stands for (its badge is the sum of its apps'), or -1. */
    void setFolder(int id) {
        folder = id;
    }

    int folder() {
        return folder;
    }

    /** Notification dot on the icon's top-right corner. */
    public void setDot(boolean dot) {
        setBadge(dot ? Math.max(1, count) : 0);
    }

    /** Notifications for this app: a dot, or the number when number badges are on (One UI style). */
    public void setBadge(int count) {
        boolean dot = count > 0;
        if (dot != this.dot || count != this.count) {
            this.dot = dot;
            this.count = count;
            invalidate();
        }
    }

    @Override
    protected void dispatchDraw(android.graphics.Canvas canvas) {
        super.dispatchDraw(canvas);
        if (popupHint && icon.getWidth() > 0) {
            float r = M3.dp(getContext(), 1.6f), gap = M3.dp(getContext(), 5);
            float cy = icon.getBottom() + M3.dp(getContext(), 3), cx = icon.getLeft() + icon.getWidth() / 2f;
            dotPaint.setColor(0xE6FFFFFF);
            dotPaint.setShadowLayer(M3.dp(getContext(), 2), 0, 0, 0x99000000);
            for (int i = -1; i <= 1; i++) canvas.drawCircle(cx + i * gap, cy, r, dotPaint);
            dotPaint.clearShadowLayer();
        }
        if (dot && icon.getWidth() > 0 && numbers) {
            String text = count > 99 ? "99+" : String.valueOf(count);
            float h = Math.max(M3.dp(getContext(), 16), icon.getWidth() * 0.34f);
            badgeText.setTextSize(h * 0.66f);
            badgeText.setTextAlign(android.graphics.Paint.Align.CENTER);
            badgeText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            badgeText.setColor(M3.color(getContext(), com.google.android.material.R.attr.colorOnPrimary));
            float w = Math.max(h, badgeText.measureText(text) + h * 0.5f);
            float right = icon.getRight() + h * 0.15f, top = icon.getTop() - h * 0.15f;
            badgeRect.set(right - w, top, right, top + h);
            dotPaint.setColor(0xFFFFFFFF);
            float ring = M3.dp(getContext(), 1.5f);
            badgeRect.inset(-ring, -ring);
            canvas.drawRoundRect(badgeRect, h, h, dotPaint);
            badgeRect.inset(ring, ring);
            dotPaint.setColor(M3.color(getContext(), com.google.android.material.R.attr.colorPrimary));
            canvas.drawRoundRect(badgeRect, h, h, dotPaint);
            canvas.drawText(text, badgeRect.centerX(), badgeRect.centerY() + h * 0.23f, badgeText);
        } else if (dot && icon.getWidth() > 0) {
            float r = icon.getWidth() * 0.11f;
            float cx = icon.getRight() - r * 1.1f, cy = icon.getTop() + r * 1.1f;
            dotPaint.setColor(0xFFFFFFFF);
            canvas.drawCircle(cx, cy, r + M3.dp(getContext(), 1.5f), dotPaint);
            dotPaint.setColor(M3.color(getContext(), com.google.android.material.R.attr.colorPrimary));
            canvas.drawCircle(cx, cy, r, dotPaint);
        }
    }

    /** Height of one cell for an icon size (with or without the label). */
    public static int cellHeight(Context context, int iconPx, boolean showLabel) {
        return iconPx + M3.dp(context, showLabel ? 12 + 20 * labelSp / 12f : 12);
    }
}
