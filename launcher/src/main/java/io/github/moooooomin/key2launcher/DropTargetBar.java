package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.R;
import com.google.android.material.card.MaterialCardView;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2.common.Tr;

/** Targets that appear at the top while an icon is dragged: remove, app info, letter shortcut, edit (name and icon). */
public final class DropTargetBar extends LinearLayout {

    public static final int NONE = -1, REMOVE = 0, APP_INFO = 1, SHORTCUT = 2, EDIT = 3;
    private final MaterialCardView[] targets = new MaterialCardView[4];
    private final Rect hit = new Rect();
    private int hover = NONE;

    public DropTargetBar(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        int pad = M3.dp(context, 8);
        setPadding(pad, M3.dp(context, 12), pad, M3.dp(context, 12));
        targets[REMOVE] = target(io.github.moooooomin.key2.common.R.drawable.ic_m3_delete, Tr.t("제거"));
        targets[APP_INFO] = target(io.github.moooooomin.key2.common.R.drawable.ic_m3_info, Tr.t("앱 정보"));
        targets[SHORTCUT] = target(io.github.moooooomin.key2.common.R.drawable.ic_m3_keyboard, Tr.t("단축키"));
        targets[EDIT] = target(io.github.moooooomin.key2.common.R.drawable.ic_m3_edit, Tr.t("편집"));
        setVisibility(GONE);
    }

    private MaterialCardView target(int icon, String text) {
        Context c = getContext();
        MaterialCardView card = new MaterialCardView(c);
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setRadius(M3.dp(c, 24));
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER);
        row.setPadding(M3.dp(c, 8), 0, M3.dp(c, 8), 0);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(M3.color(c, R.attr.colorOnSecondaryContainer)));
        row.addView(iv, new LayoutParams(M3.dp(c, 18), M3.dp(c, 18)));
        TextView tv = M3.textView(c, text, R.attr.textAppearanceLabelLarge, R.attr.colorOnSecondaryContainer);
        tv.setPadding(M3.dp(c, 6), 0, 0, 0);
        tv.setSingleLine(true);
        row.addView(tv);
        card.addView(row);
        LayoutParams lp = new LayoutParams(0, M3.dp(c, 48), 1f);   // the targets share the width
        lp.setMargins(M3.dp(c, 3), 0, M3.dp(c, 3), 0);
        addView(card, lp);
        return card;
    }

    /** Shows the bar; "remove" only makes sense for icons already on the home screen or dock. */
    public void show(boolean withRemove, boolean appTargets) {
        targets[REMOVE].setVisibility(withRemove ? VISIBLE : GONE);
        targets[APP_INFO].setVisibility(appTargets ? VISIBLE : GONE);
        targets[SHORTCUT].setVisibility(appTargets ? VISIBLE : GONE);
        targets[EDIT].setVisibility(appTargets ? VISIBLE : GONE);
        setHover(NONE);
        setVisibility(VISIBLE);
        setAlpha(0f);
        setTranslationY(-M3.dp(getContext(), 16));
        animate().alpha(1f).translationY(0).setDuration(160).start();
    }

    public void hide() {
        animate().alpha(0f).setDuration(120).withEndAction(() -> setVisibility(GONE)).start();
    }

    /** Target under a point in this view's parent coordinates. */
    public int targetAt(float x, float y) {
        if (getVisibility() != VISIBLE) {
            return NONE;
        }
        for (int i = 0; i < targets.length; i++) {
            View t = targets[i];
            if (t.getVisibility() != VISIBLE) {
                continue;
            }
            t.getHitRect(hit);
            hit.offset(getLeft(), getTop());
            hit.inset(-M3.dp(getContext(), 8), -M3.dp(getContext(), 14));
            if (hit.contains((int) x, (int) y)) {
                return i;
            }
        }
        return NONE;
    }

    public void setHover(int id) {
        hover = id;
        Context c = getContext();
        for (int i = 0; i < targets.length; i++) {
            boolean on = i == id;
            int bg = on ? (i == REMOVE ? M3.color(c, R.attr.colorErrorContainer) : M3.color(c, R.attr.colorPrimaryContainer))
                    : M3.color(c, R.attr.colorSecondaryContainer);
            targets[i].setCardBackgroundColor(bg);
            targets[i].setScaleX(on ? 1.06f : 1f);
            targets[i].setScaleY(on ? 1.06f : 1f);
        }
    }

    public int hover() {
        return hover;
    }
}
