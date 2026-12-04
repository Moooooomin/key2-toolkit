package io.github.moooooomin.key2.common.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.widget.TextViewCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.util.function.IntConsumer;

/** Small helpers for building Material 3 views in code (colors from the theme, type scale, shapes). */
public final class M3 {

    private M3() {
    }

    public static int color(Context context, int attr) {
        return MaterialColors.getColor(context, attr, Color.MAGENTA);
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Applies a theme text appearance attribute such as {@code R.attr.textAppearanceBodyLarge}. */
    public static void text(TextView view, int textAppearanceAttr) {
        TypedValue tv = new TypedValue();
        if (view.getContext().getTheme().resolveAttribute(textAppearanceAttr, tv, true)) {
            TextViewCompat.setTextAppearance(view, tv.resourceId);
        }
    }

    public static TextView textView(Context context, CharSequence text, int textAppearanceAttr, int colorAttr) {
        TextView t = new TextView(context);
        t.setText(text);
        text(t, textAppearanceAttr);
        if (colorAttr != 0) {
            t.setTextColor(color(context, colorAttr));
        }
        return t;
    }

    /** 40dp tonal circle with a 24dp icon, used at the start of list rows. */
    public static View iconBadge(Context context, int iconRes, int containerAttr, int onContainerAttr) {
        FrameLayout box = new FrameLayout(context);
        int size = dp(context, 40);
        box.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        MaterialCardView circle = new MaterialCardView(context);
        circle.setRadius(size / 2f);
        circle.setCardElevation(0);
        circle.setStrokeWidth(0);
        circle.setCardBackgroundColor(color(context, containerAttr));
        box.addView(circle, new FrameLayout.LayoutParams(size, size));
        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(color(context, onContainerAttr)));
        int iconSize = dp(context, 24);
        box.addView(icon, new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER));
        return box;
    }

    /** Material 3 segmented button (single selection). */
    public static MaterialButtonToggleGroup segmented(Context context, String[] labels, int checked, IntConsumer onSelect) {
        MaterialButtonToggleGroup group = new MaterialButtonToggleGroup(context);
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        int[] ids = new int[labels.length];
        for (int i = 0; i < labels.length; i++) {
            MaterialButton b = new MaterialButton(context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText(labels[i]);
            if (labels.length >= 4) {
                // Many segments: less side padding so short labels ("자동", "없음") aren't cut to "…".
                b.setPaddingRelative(dp(context, 4), b.getPaddingTop(), dp(context, 4), b.getPaddingBottom());
                b.setMinWidth(0);
                b.setMinimumWidth(0);
                b.setSingleLine(true);
            }
            ids[i] = View.generateViewId();
            b.setId(ids[i]);
            group.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        if (checked >= 0 && checked < ids.length) {
            group.check(ids[checked]);
        }
        group.addOnButtonCheckedListener((g, id, isChecked) -> {
            if (isChecked) {
                for (int i = 0; i < ids.length; i++) {
                    if (ids[i] == id) onSelect.accept(i);
                }
            }
        });
        return group;
    }

    /** Round letter badge (tertiary container), e.g. for letter shortcuts. */
    public static TextView letterBadge(Context context, String letter) {
        TextView t = textView(context, letter, com.google.android.material.R.attr.textAppearanceTitleMedium,
                com.google.android.material.R.attr.colorOnTertiaryContainer);
        t.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bg.setColor(color(context, com.google.android.material.R.attr.colorTertiaryContainer));
        t.setBackground(bg);
        int size = dp(context, 40);
        t.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        return t;
    }
}
