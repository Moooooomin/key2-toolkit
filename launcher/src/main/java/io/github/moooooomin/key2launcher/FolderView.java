package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import io.github.moooooomin.key2.common.ui.M3;

import java.util.List;
import io.github.moooooomin.key2.common.Tr;

/** An open folder: a card over a dimmed home screen with the folder's name and its apps. */
final class FolderView extends FrameLayout {

    interface Listener {
        void onLaunch(AppRepository.App app, View source);
        void onDragOut(AppRepository.App app, AppCell cell);
        void onRename(String name);
        void onClosed();
    }

    interface Icons {
        Drawable iconFor(AppRepository.App app);
        boolean hasDot(AppRepository.App app);
    }

    private final Listener listener;
    private final MaterialCardView card;

    FolderView(Context context, String name, List<AppRepository.App> apps, Icons icons, Listener listener) {
        super(context);
        this.listener = listener;
        setBackgroundColor(0x66000000);
        setClickable(true);
        setOnClickListener(v -> close());

        card = new MaterialCardView(context);
        card.setCardElevation(M3.dp(context, 3));
        card.setStrokeWidth(0);
        card.setRadius(M3.dp(context, 28));
        card.setCardBackgroundColor(M3.color(context, R.attr.colorSurfaceContainerHigh));
        card.setClickable(true);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(M3.dp(context, 16), M3.dp(context, 16), M3.dp(context, 16), M3.dp(context, 16));
        TextView title = M3.textView(context, name.isEmpty() ? Tr.t("폴더") : name, R.attr.textAppearanceTitleLarge, R.attr.colorOnSurface);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, M3.dp(context, 4), 0, M3.dp(context, 12));
        title.setOnClickListener(v -> rename(title));
        box.addView(title);

        LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        int columns = 4, iconPx = M3.dp(context, 52);
        LinearLayout row = null;
        for (int i = 0; i < apps.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(context);
                grid.addView(row);
            }
            AppRepository.App app = apps.get(i);
            AppCell cell = new AppCell(context, iconPx, false);
            cell.bind(app, icons.iconFor(app), true);
            cell.setDot(icons.hasDot(app));
            cell.setOnClickListener(v -> listener.onLaunch(app, v));
            cell.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                listener.onDragOut(app, cell);
                return true;
            });
            row.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        if (row != null) {
            for (int i = apps.size() % columns; i > 0 && i < columns; i++) {
                row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }
        ScrollView scroll = new ScrollView(context);
        scroll.addView(grid);
        box.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(box);
        LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        lp.setMargins(M3.dp(context, 20), M3.dp(context, 80), M3.dp(context, 20), M3.dp(context, 80));
        addView(card, lp);

        setAlpha(0f);
        card.setScaleX(0.9f);
        card.setScaleY(0.9f);
        animate().alpha(1f).setDuration(160).start();
        card.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
    }

    private void rename(TextView title) {
        EditText input = new EditText(getContext());
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(title.getText());
        input.setSelectAllOnFocus(true);
        FrameLayout box = new FrameLayout(getContext());
        int pad = M3.dp(getContext(), 24);
        box.setPadding(pad, M3.dp(getContext(), 8), pad, 0);
        box.addView(input);
        new MaterialAlertDialogBuilder(getContext())
                .setTitle(Tr.t("폴더 이름"))
                .setView(box)
                .setPositiveButton(Tr.t("확인"), (d, w) -> {
                    String name = input.getText().toString().trim();
                    title.setText(name.isEmpty() ? Tr.t("폴더") : name);
                    listener.onRename(name);
                })
                .setNegativeButton(Tr.t("취소"), null)
                .show();
        input.requestFocus();
    }

    /** Closes with a short fade. */
    void close() {
        animate().alpha(0f).setDuration(140).withEndAction(() -> {
            if (getParent() != null) ((ViewGroup) getParent()).removeView(this);
            listener.onClosed();
        }).start();
    }

    /** Closes at once (when an app is dragged out). */
    void closeNow() {
        if (getParent() != null) ((ViewGroup) getParent()).removeView(this);
        listener.onClosed();
    }
}
