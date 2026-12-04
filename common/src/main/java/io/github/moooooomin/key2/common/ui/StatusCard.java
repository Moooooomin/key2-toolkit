package io.github.moooooomin.key2.common.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

/**
 * Prominent status card: tertiary container when everything is ready, error container when
 * something needs the user's attention, with an optional action button and a secondary text button.
 */
public final class StatusCard {

    public final MaterialCardView card;
    private final Context context;
    private final LinearLayout box;
    private final LinearLayout iconSlot;
    private final TextView title;
    private final TextView body;
    private final MaterialButton action;
    private final MaterialButton secondary;

    public StatusCard(Context context) {
        this.context = context;
        card = new MaterialCardView(context);
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setRadius(M3.dp(context, 28));
        box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = M3.dp(context, 20);
        box.setPadding(pad, pad, pad, M3.dp(context, 12));
        LinearLayout head = new LinearLayout(context);
        head.setGravity(Gravity.CENTER_VERTICAL);
        iconSlot = new LinearLayout(context);
        head.addView(iconSlot);
        title = new TextView(context);
        M3.text(title, R.attr.textAppearanceTitleMedium);
        title.setPadding(M3.dp(context, 14), 0, 0, 0);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(head);
        body = new TextView(context);
        M3.text(body, R.attr.textAppearanceBodyMedium);
        body.setPadding(0, M3.dp(context, 10), 0, 0);
        box.addView(body);
        LinearLayout buttons = new LinearLayout(context);
        buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        secondary = new MaterialButton(context, null, R.attr.borderlessButtonStyle);
        buttons.addView(secondary);
        action = new MaterialButton(context, null, R.attr.materialButtonStyle);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMarginStart(M3.dp(context, 8));
        buttons.addView(action, alp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = M3.dp(context, 8);
        box.addView(buttons, blp);
        card.addView(box);
    }

    /** {@code ok} picks the color scheme; {@code actionLabel} null hides the button. */
    public void set(boolean ok, int icon, CharSequence titleText, CharSequence bodyText, CharSequence actionLabel, View.OnClickListener onAction) {
        set(ok, icon, titleText, bodyText, actionLabel, onAction, null, null);
    }

    /** Same, plus a secondary text button left of the main one ({@code secondLabel} null hides it). */
    public void set(boolean ok, int icon, CharSequence titleText, CharSequence bodyText, CharSequence actionLabel, View.OnClickListener onAction,
                    CharSequence secondLabel, View.OnClickListener onSecond) {
        int container = ok ? R.attr.colorTertiaryContainer : R.attr.colorErrorContainer;
        int onContainer = ok ? R.attr.colorOnTertiaryContainer : R.attr.colorOnErrorContainer;
        card.setCardBackgroundColor(M3.color(context, container));
        iconSlot.removeAllViews();
        iconSlot.addView(M3.iconBadge(context, icon, ok ? R.attr.colorTertiary : R.attr.colorError, ok ? R.attr.colorOnTertiary : R.attr.colorOnError));
        title.setText(titleText);
        title.setTextColor(M3.color(context, onContainer));
        body.setText(bodyText);
        body.setTextColor(M3.color(context, onContainer));
        action.setVisibility(actionLabel == null ? View.GONE : View.VISIBLE);
        // The button brings its own bottom spacing; without it keep the padding even on all sides.
        int pad = M3.dp(context, 20);
        box.setPadding(pad, pad, pad, actionLabel == null ? pad : M3.dp(context, 12));
        action.setText(actionLabel);
        action.setOnClickListener(onAction);
        secondary.setVisibility(secondLabel == null ? View.GONE : View.VISIBLE);
        secondary.setText(secondLabel);
        secondary.setTextColor(M3.color(context, onContainer));
        secondary.setOnClickListener(onSecond);
    }
}
