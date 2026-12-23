package io.github.moooooomin.key2toolkit.clip;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.R;
import com.google.android.material.card.MaterialCardView;

import java.util.List;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2toolkit.touchpad.KeyInjector;

/** The copied texts on a card over the app: J/K (or arrows) to choose, Enter to paste, D to forget one. */
public class ClipPickerActivity extends AppCompatActivity {

    /** Long enough for the app behind to have the focus again. */
    private static final long PASTE_AFTER_MS = 350;

    private LinearLayout list;
    private NestedScrollView scroll;
    private List<String> clips;
    private int selected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0x66000000);
        root.setFitsSystemWindows(true);
        root.setOnClickListener(v -> finish());
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(M3.dp(this, 24));
        card.setStrokeWidth(0);
        card.setClickable(true);
        card.setCardBackgroundColor(M3.color(this, R.attr.colorSurfaceContainerHigh));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = M3.dp(this, 20);
        TextView title = M3.textView(this, Tr.t("클립보드 기록"), R.attr.textAppearanceTitleMedium, R.attr.colorOnSurface);
        title.setPadding(pad, M3.dp(this, 16), pad, 0);
        box.addView(title);
        TextView keys = M3.textView(this, Tr.t("J/K로 고르고 Enter로 붙여넣기 · D로 지우기"), R.attr.textAppearanceBodySmall, R.attr.colorOnSurfaceVariant);
        keys.setPadding(pad, M3.dp(this, 2), pad, M3.dp(this, 8));
        box.addView(keys);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, M3.dp(this, 12));
        scroll = new NestedScrollView(this);
        scroll.addView(list);
        box.addView(scroll);
        card.addView(box);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(M3.dp(this, 16), M3.dp(this, 48), M3.dp(this, 16), M3.dp(this, 48));
        root.addView(card, lp);
        setContentView(root);
        show();
    }

    private void show() {
        clips = ClipStore.all();
        selected = Math.max(0, Math.min(clips.size() - 1, selected));
        list.removeAllViews();
        int pad = M3.dp(this, 20);
        for (int i = 0; i < clips.size(); i++) {
            String text = clips.get(i);
            TextView row = M3.textView(this, text.trim(), R.attr.textAppearanceBodyLarge, R.attr.colorOnSurface);
            row.setMaxLines(2);
            row.setEllipsize(TextUtils.TruncateAt.END);
            row.setPadding(pad, M3.dp(this, 10), pad, M3.dp(this, 10));
            row.setOnClickListener(v -> paste(text));
            list.addView(row);
        }
        if (clips.isEmpty()) {
            TextView none = M3.textView(this, Tr.t("아직 복사한 글이 없습니다"), R.attr.textAppearanceBodyMedium, R.attr.colorOnSurfaceVariant);
            none.setPadding(pad, M3.dp(this, 10), pad, M3.dp(this, 10));
            list.addView(none);
        } else {
            select(selected);
        }
    }

    private void select(int index) {
        if (clips.isEmpty()) return;
        selected = Math.max(0, Math.min(clips.size() - 1, index));
        for (int i = 0; i < list.getChildCount(); i++) {
            TextView row = (TextView) list.getChildAt(i);
            row.setBackgroundColor(i == selected ? M3.color(this, R.attr.colorSecondaryContainer) : 0);
            row.setTextColor(M3.color(this, i == selected ? R.attr.colorOnSecondaryContainer : R.attr.colorOnSurface));
        }
        android.view.View chosen = list.getChildAt(selected);
        scroll.post(() -> scroll.requestChildRectangleOnScreen(list, new android.graphics.Rect(0, chosen.getTop(), chosen.getWidth(), chosen.getBottom()), true));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_J: case KeyEvent.KEYCODE_DPAD_DOWN:
                if (down) select(selected + 1);
                return true;
            case KeyEvent.KEYCODE_K: case KeyEvent.KEYCODE_DPAD_UP:
                if (down) select(selected - 1);
                return true;
            case KeyEvent.KEYCODE_ENTER:
                if (!down && !clips.isEmpty()) paste(clips.get(selected));   // on key up: the app behind must not get it
                return true;
            case KeyEvent.KEYCODE_D: case KeyEvent.KEYCODE_DEL:
                if (down && e.getRepeatCount() == 0 && !clips.isEmpty()) {
                    ClipStore.remove(clips.get(selected));
                    show();
                }
                return true;
            case KeyEvent.KEYCODE_ESCAPE:
                if (!down) finish();
                return true;
            default:
                return super.dispatchKeyEvent(e);
        }
    }

    private void paste(String text) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(io.github.moooooomin.key2toolkit.touchpad.ClipReader.OWN, text));
        ClipStore.add(text, false);
        KeyInjector keys = KeyInjector.get(this);
        if (keys.ready()) {
            new Handler(Looper.getMainLooper()).postDelayed(() -> keys.tap(KeyEvent.KEYCODE_PASTE, 0), PASTE_AFTER_MS);
        } else {
            Toast.makeText(this, Tr.t("복사했습니다"), Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    /** From the key service: the picker, or the settings when the history is off. */
    public static void open(android.content.Context c) {
        c.startActivity(new Intent(c, ClipStore.enabled(c) ? ClipPickerActivity.class : ClipHistoryActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
