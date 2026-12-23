package io.github.moooooomin.key2toolkit.glance;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Map;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2toolkit.actions.GlobalActions;
import io.github.moooooomin.key2toolkit.dots.DotsProvider;
import io.github.moooooomin.key2toolkit.keys.KeyPickers;

/**
 * The glance screen itself: a dim clock over black, the app that has something new, and the icons of
 * the others that wait. Turns the screen off again by itself; a touch leaves the lock screen instead.
 */
public class GlanceScreenActivity extends AppCompatActivity {

    static final String EXTRA_PACKAGE = "package", EXTRA_PREVIEW = "preview";
    private static final int MAX_ICONS = 6;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable over = this::sleep;
    private boolean touched;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().setDecorFitsSystemWindows(false);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 0.08f;
        getWindow().setAttributes(lp);
        show();
        if (getWindow().getInsetsController() != null) getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        show();
    }

    private void show() {
        String pkg = getIntent().getStringExtra(EXTRA_PACKAGE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.BLACK);
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTextSize(84);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clock.setIncludeFontPadding(false);
        add(box, clock, 0);
        TextClock date = new TextClock(this);
        date.setFormat12Hour(Tr.t("M월 d일 EEEE"));
        date.setFormat24Hour(Tr.t("M월 d일 EEEE"));
        date.setTextSize(17);
        add(box, date, 4);
        if (pkg != null) {
            ImageView icon = icon(pkg);
            LinearLayout.LayoutParams big = new LinearLayout.LayoutParams(M3.dp(this, 44), M3.dp(this, 44));
            big.topMargin = M3.dp(this, 36);
            box.addView(icon, big);
            TextView name = new TextView(this);
            name.setText(KeyPickers.appLabel(this, pkg) + Tr.t(" · 새 알림"));
            name.setTextSize(16);
            add(box, name, 8);
        }
        LinearLayout others = new LinearLayout(this);
        others.setGravity(Gravity.CENTER);
        for (Map.Entry<String, Integer> e : DotsProvider.counts().entrySet()) {
            if (e.getKey().equals(pkg) || others.getChildCount() >= MAX_ICONS) continue;
            LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(M3.dp(this, 22), M3.dp(this, 22));
            small.setMargins(M3.dp(this, 7), 0, M3.dp(this, 7), 0);
            ImageView icon = icon(e.getKey());
            icon.setAlpha(0.7f);
            others.addView(icon, small);
        }
        LinearLayout.LayoutParams row = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        row.topMargin = M3.dp(this, 28);   // on the row: on the icons it would push them out of it, cut off
        box.addView(others, row);
        setContentView(box);
        handler.removeCallbacks(over);
        handler.postDelayed(over, Glance.seconds(this) * 1000L);
    }

    private void add(LinearLayout box, TextView t, int top) {
        t.setTextColor(0xFFE8EAED);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = M3.dp(this, top);
        box.addView(t, lp);
    }

    private ImageView icon(String pkg) {
        ImageView v = new ImageView(this);
        try {
            v.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
        } catch (PackageManager.NameNotFoundException ignored) {
            // no icon
        }
        return v;
    }

    /** Nobody touched it: the screen goes off, as it was. */
    private void sleep() {
        if (!touched && !getIntent().getBooleanExtra(EXTRA_PREVIEW, false)) {
            GlobalActions.perform(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
        }
        finish();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) leave();
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_UP) leave();
        return true;
    }

    private void leave() {
        touched = true;
        finish();
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(over);
        if (!isChangingConfigurations()) finish();   // the power key, or another screen came over it
    }
}
