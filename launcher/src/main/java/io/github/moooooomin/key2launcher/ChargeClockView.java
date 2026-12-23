package io.github.moooooomin.key2launcher;

import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Locale;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.weather.WeatherController;
import io.github.moooooomin.key2launcher.weather.WeatherSceneView;
import io.github.moooooomin.key2launcher.weather.WeatherState;

/**
 * The charging clock: a large clock over the live weather with the battery, the next alarm and how
 * many notifications wait (never what they say: it also shows while the phone is locked). The
 * weather plays when it appears and again every ten minutes, and is a still picture in between, so
 * the phone stays cool while it charges.
 */
@SuppressLint("ViewConstructor")
final class ChargeClockView extends FrameLayout {

    private static final long PLAY_MS = 45_000, PLAY_AGAIN_MS = 10 * 60_000, REFRESH_MS = 60_000;

    private final WeatherSceneView scene;
    private final View dim;
    private final LinearLayout block;
    private final TextView weatherLine, battery, alarm, event, notifications;
    private final WeatherController weather;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int minute;
    private final NotificationDots.Listener dots = this::showNotifications;
    private final BroadcastReceiver power = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            showBattery(intent);
        }
    };
    private final Runnable rest;
    private final Runnable play = new Runnable() {
        @Override
        public void run() {
            scene.setAnimate(true);
            scene.playIntro();
            handler.removeCallbacks(rest);
            handler.postDelayed(rest, PLAY_MS);
            handler.postDelayed(this, PLAY_AGAIN_MS);
        }
    };
    private final Runnable everyMinute = new Runnable() {
        @Override
        public void run() {
            refresh();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    ChargeClockView(Context context) {
        super(context);
        setBackgroundColor(Color.BLACK);
        scene = new WeatherSceneView(context);
        rest = () -> scene.setAnimate(false);
        scene.setMode(WeatherSceneView.MODE_SKY);
        scene.setCompileWithoutFocus(true);
        scene.setQuality(LauncherPrefs.weatherQualityScale(context));
        scene.setWiper(LauncherPrefs.weatherWiper(context));
        scene.setBreath(LauncherPrefs.weatherBreath(context));
        scene.setPetals(LauncherPrefs.weatherPetals(context));
        addView(scene, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dim = new View(context);
        dim.setBackgroundColor(Color.BLACK);
        addView(dim, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        block = new LinearLayout(context);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setGravity(Gravity.CENTER_HORIZONTAL);
        TextClock clock = new TextClock(context);
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("HH:mm");
        style(clock, 112);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clock.setLetterSpacing(-0.03f);
        clock.setIncludeFontPadding(false);
        block.addView(clock);
        TextClock date = new TextClock(context);
        date.setFormat12Hour(Tr.t("M월 d일 EEEE"));
        date.setFormat24Hour(Tr.t("M월 d일 EEEE"));
        style(date, 20);
        date.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        date.setPadding(0, M3.dp(context, 6), 0, 0);
        block.addView(date);
        weatherLine = line(0, 17);
        battery = line(io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt, 16);
        alarm = line(io.github.moooooomin.key2.common.R.drawable.ic_m3_alarm, 16);
        event = line(io.github.moooooomin.key2.common.R.drawable.ic_m3_event, 16);
        notifications = line(io.github.moooooomin.key2.common.R.drawable.ic_m3_notifications, 16);
        addView(block, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        weather = new WeatherController(context);
        refresh();
    }

    private TextView line(int icon, int sp) {
        TextView t = new TextView(getContext());
        style(t, sp);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(M3.dp(getContext(), 24), M3.dp(getContext(), 8), M3.dp(getContext(), 24), 0);
        if (icon != 0) {
            Drawable d = getContext().getDrawable(icon);
            if (d != null) {
                int size = M3.dp(getContext(), 18);
                d.setBounds(0, 0, size, size);
                t.setCompoundDrawablesRelative(d, null, null, null);
                t.setCompoundDrawablePadding(M3.dp(getContext(), 6));
                t.setCompoundDrawableTintList(ColorStateList.valueOf(Color.WHITE));
            }
        }
        t.setVisibility(GONE);
        block.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private static void style(TextView t, int sp) {
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setShadowLayer(12f, 0f, 2f, 0x99000000);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        weather.setListener(state -> showWeather());
        NotificationDots.addListener(getContext(), dots);
        showBattery(getContext().registerReceiver(power, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)));
        play.run();
        everyMinute.run();
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null);
        getContext().unregisterReceiver(power);
        NotificationDots.removeListener(dots);
        weather.setListener(null);
        super.onDetachedFromWindow();
    }

    /** Late evening to early morning: darker, so it doesn't light up a bedroom. */
    static boolean nightHour(int hour) {
        return hour >= 22 || hour < 7;
    }

    static boolean dimNow(Context c) {
        return LauncherPrefs.chargeDim(c) && nightHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY));
    }

    private void refresh() {
        weather.refreshIfStale();
        showWeather();
        dim.setAlpha(dimNow(getContext()) ? 0.72f : 0.12f);
        show(alarm, AtAGlance.nextAlarm(getContext()));
        if (LauncherPrefs.chargeEvent(getContext())) {
            Context app = getContext().getApplicationContext();
            new Thread(() -> {
                AtAGlance.Item item = AtAGlance.nextEvent(app);
                handler.post(() -> show(event, item));
            }, "charge-clock-event").start();
        } else {
            event.setVisibility(GONE);
        }
        showNotifications();
        // The same place all night would leave a faint image on the panel: wander a little.
        minute++;
        block.setTranslationX(M3.dp(getContext(), 10) * (float) Math.sin(minute * 0.7));
        block.setTranslationY(M3.dp(getContext(), 18) * (float) Math.sin(minute * 0.43));
    }

    private void show(TextView view, AtAGlance.Item item) {
        view.setVisibility(item == null ? GONE : VISIBLE);
        if (item != null) view.setText(item.text);
    }

    private void showWeather() {
        WeatherState state = LauncherPrefs.weatherEnabled(getContext()) ? weather.cached() : null;
        weatherLine.setVisibility(state == null ? GONE : VISIBLE);
        scene.setVisibility(state == null ? GONE : VISIBLE);
        if (state == null) return;
        boolean air = LauncherPrefs.weatherAir(getContext());
        weatherLine.setText(state.glance(air));
        scene.setWeather(state.scene(), !state.isDay);
        scene.setSunTimes(state.sunrise, state.sunset);
        scene.setRainEnded(state.rainEndedAt());
        scene.setAir(air ? state.haze() : 0f, air ? state.hazeTint() : 0f);
    }

    private void showNotifications() {
        int count = NotificationDots.total();
        notifications.setVisibility(count == 0 ? GONE : VISIBLE);
        if (count > 0) notifications.setText(String.format(Locale.KOREA, Tr.t("알림 %d개"), count));
    }

    private void showBattery(Intent status) {
        if (status == null) return;
        int level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (level < 0 || scale <= 0) return;
        int state = status.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        BatteryManager manager = getContext().getSystemService(BatteryManager.class);
        long left = state == BatteryManager.BATTERY_STATUS_CHARGING && manager != null ? manager.computeChargeTimeRemaining() : -1;
        battery.setVisibility(VISIBLE);
        battery.setText(batteryText(level * 100 / scale, state, left, System.currentTimeMillis(), DateFormat.is24HourFormat(getContext())));
    }

    /** "86% · 충전 중 · 오전 3:10쯤 완료", "100% · 충전 완료" or just "86%". */
    static String batteryText(int percent, int status, long leftMs, long now, boolean hours24) {
        String text = percent + "%";
        if (status == BatteryManager.BATTERY_STATUS_FULL || (status == BatteryManager.BATTERY_STATUS_CHARGING && percent >= 100)) {
            return text + " · " + Tr.t("충전 완료");
        }
        if (status != BatteryManager.BATTERY_STATUS_CHARGING) return text;
        text += " · " + Tr.t("충전 중");
        if (leftMs <= 0) return text;
        String at = new java.text.SimpleDateFormat(hours24 ? "HH:mm" : Tr.isKorean() ? "a h:mm" : "h:mm a", Locale.getDefault())
                .format(new java.util.Date(now + leftMs));
        return text + " · " + String.format(Locale.KOREA, Tr.t("%s쯤 완료"), at);
    }
}
