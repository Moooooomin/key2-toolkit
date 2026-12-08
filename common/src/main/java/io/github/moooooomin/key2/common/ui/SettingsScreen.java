package io.github.moooooomin.key2.common.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.R;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.shape.ShapeAppearanceModel;

import java.util.ArrayList;
import java.util.List;
import io.github.moooooomin.key2.common.Tr;

/**
 * A Material 3 settings page built in code: large collapsing title, then groups of rows.
 *
 * <p>Groups follow the Android 16 / Material 3 Expressive look: each row is its own container
 * with a small gap between rows, large corners on the outside of the group and small corners inside.
 */
public final class SettingsScreen {

    public final CoordinatorLayout root;
    public final MaterialToolbar toolbar;
    public final LinearLayout content;
    private final Context context;

    public SettingsScreen(AppCompatActivity activity, CharSequence title, boolean showBack) {
        context = activity;
        root = new CoordinatorLayout(activity);
        root.setBackgroundColor(M3.color(activity, R.attr.colorSurface));

        AppBarLayout appBar = new AppBarLayout(activity);
        appBar.setBackgroundColor(M3.color(activity, R.attr.colorSurface));
        appBar.setLiftOnScroll(true);
        CollapsingToolbarLayout collapsing = new CollapsingToolbarLayout(activity, null, R.attr.collapsingToolbarLayoutLargeStyle);
        collapsing.setTitle(title);
        collapsing.setContentScrimColor(M3.color(activity, R.attr.colorSurfaceContainer));
        AppBarLayout.LayoutParams clp = new AppBarLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(activity, 152));
        clp.setScrollFlags(AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL
                | AppBarLayout.LayoutParams.SCROLL_FLAG_EXIT_UNTIL_COLLAPSED
                | AppBarLayout.LayoutParams.SCROLL_FLAG_SNAP);
        appBar.addView(collapsing, clp);
        // The collapsed bar turns surfaceContainer; tint the status-bar strip above it the same way
        // so the two never show as separate bands.
        int surface = M3.color(activity, R.attr.colorSurface);
        int container = M3.color(activity, R.attr.colorSurfaceContainer);
        appBar.addOnOffsetChangedListener((bar, offset) -> {
            int range = bar.getTotalScrollRange();
            float f = range == 0 ? 0f : Math.min(1f, Math.max(0f, (-offset / (float) range - 0.6f) / 0.4f));
            bar.setBackgroundColor(androidx.core.graphics.ColorUtils.blendARGB(surface, container, f));
        });

        toolbar = new MaterialToolbar(activity);
        if (showBack) {
            toolbar.setNavigationIcon(io.github.moooooomin.key2.common.R.drawable.ic_m3_arrow_back);
            toolbar.setNavigationContentDescription(Tr.t("뒤로"));
            toolbar.setNavigationOnClickListener(v -> activity.getOnBackPressedDispatcher().onBackPressed());
        }
        CollapsingToolbarLayout.LayoutParams tlp = new CollapsingToolbarLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(activity, 64));
        tlp.setCollapseMode(CollapsingToolbarLayout.LayoutParams.COLLAPSE_MODE_PIN);
        collapsing.addView(toolbar, tlp);
        root.addView(appBar, new CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        NestedScrollView scroll = new NestedScrollView(activity);
        content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        int side = M3.dp(activity, 16);
        content.setPadding(side, 0, side, M3.dp(activity, 40));
        scroll.addView(content);
        CoordinatorLayout.LayoutParams slp = new CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        slp.setBehavior(new AppBarLayout.ScrollingViewBehavior());
        root.addView(scroll, slp);

        // Android 15 draws apps edge to edge: keep the toolbar below the status bar and the
        // last row above the navigation bar, while the surface color still fills behind both bars.
        int bottomPad = M3.dp(activity, 40);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                            | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            appBar.setPadding(bars.left, bars.top, bars.right, 0);
            scroll.setPadding(bars.left, 0, bars.right, 0);
            content.setPadding(side, 0, side, bottomPad + bars.bottom);
            return androidx.core.view.WindowInsetsCompat.CONSUMED;
        });
    }

    /** Section label + a new group of rows. */
    public Group group(CharSequence header) {
        if (header != null) {
            TextView label = M3.textView(context, header, R.attr.textAppearanceLabelLarge, R.attr.colorPrimary);
            label.setPadding(M3.dp(context, 16), M3.dp(context, 20), 0, M3.dp(context, 10));
            content.addView(label);
        }
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list);
        return new Group(context, list);
    }

    /** Supporting text under a group. */
    public TextView note(CharSequence text) {
        TextView t = M3.textView(context, text, R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant);
        t.setPadding(M3.dp(context, 16), M3.dp(context, 8), M3.dp(context, 16), 0);
        content.addView(t);
        return t;
    }

    /** One list of rows sharing an outline. */
    public static final class Group {
        private final Context context;
        private final LinearLayout list;
        private final List<MaterialCardView> cards = new ArrayList<>();

        Group(Context context, LinearLayout list) {
            this.context = context;
            this.list = list;
        }

        public MaterialSwitch switchRow(int icon, CharSequence title, CharSequence summary, boolean checked,
                                        android.widget.CompoundButton.OnCheckedChangeListener listener) {
            MaterialSwitch sw = new MaterialSwitch(context);
            sw.setChecked(checked);
            sw.setOnCheckedChangeListener(listener);
            MaterialCardView card = row(icon, title, summary, sw);
            card.setOnClickListener(v -> sw.toggle());
            return sw;
        }

        /** Tappable row with a chevron. Returns the summary view so callers can update it. */
        public TextView actionRow(int icon, CharSequence title, CharSequence summary, View.OnClickListener listener) {
            android.widget.ImageView chevron = new android.widget.ImageView(context);
            chevron.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_chevron_right);
            chevron.setImageTintList(android.content.res.ColorStateList.valueOf(M3.color(context, R.attr.colorOnSurfaceVariant)));
            MaterialCardView card = row(icon, title, summary, chevron);
            card.setOnClickListener(listener);
            return (TextView) card.getTag();
        }

        /** Row with any trailing view (or none). The card's tag holds the summary TextView. */
        public MaterialCardView row(int icon, CharSequence title, CharSequence summary, View trailing) {
            View leading = icon == 0 ? null
                    : M3.iconBadge(context, icon, R.attr.colorSecondaryContainer, R.attr.colorOnSecondaryContainer);
            return row(leading, title, summary, trailing);
        }

        /** Row with any leading view (e.g. a letter badge) in place of the icon. */
        public MaterialCardView row(View leading, CharSequence title, CharSequence summary, View trailing) {
            LinearLayout line = new LinearLayout(context);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setMinimumHeight(M3.dp(context, 72));
            int pad = M3.dp(context, 16);
            line.setPadding(pad, M3.dp(context, 12), pad, M3.dp(context, 12));
            if (leading != null) {
                line.addView(leading);
            }
            LinearLayout texts = new LinearLayout(context);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(leading != null ? pad : 0, 0, pad, 0);
            texts.addView(M3.textView(context, title, R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface));
            TextView sub = M3.textView(context, summary == null ? "" : summary, R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
            sub.setVisibility(summary == null ? View.GONE : View.VISIBLE);
            texts.addView(sub);
            line.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (trailing != null) {
                line.addView(trailing);
            }
            MaterialCardView card = wrap(line);
            card.setTag(sub);
            return card;
        }

        /** Puts any view into the group as its own container (e.g. a segmented button or text field). */
        public MaterialCardView custom(View view) {
            LinearLayout box = new LinearLayout(context);
            int pad = M3.dp(context, 16);
            box.setPadding(pad, pad, pad, pad);
            box.addView(view, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return wrap(box);
        }

        public void clear() {
            list.removeAllViews();
            cards.clear();
        }

        private MaterialCardView wrap(View child) {
            MaterialCardView card = new MaterialCardView(context);
            card.setCardElevation(0);
            card.setStrokeWidth(0);
            card.setCardBackgroundColor(M3.color(context, R.attr.colorSurfaceContainer));
            card.addView(child);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = cards.isEmpty() ? 0 : M3.dp(context, 2);
            list.addView(card, lp);
            cards.add(card);
            reshape();
            return card;
        }

        private void reshape() {
            float big = M3.dp(context, 20), small = M3.dp(context, 4);
            for (int i = 0; i < cards.size(); i++) {
                float top = i == 0 ? big : small;
                float bottom = i == cards.size() - 1 ? big : small;
                cards.get(i).setShapeAppearanceModel(ShapeAppearanceModel.builder()
                        .setTopLeftCornerSize(top).setTopRightCornerSize(top)
                        .setBottomLeftCornerSize(bottom).setBottomRightCornerSize(bottom).build());
            }
        }
    }
}
