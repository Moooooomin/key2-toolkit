package io.github.moooooomin.key2toolkit.glance;

import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService.Ranking;
import android.service.notification.NotificationListenerService.RankingMap;
import android.service.notification.StatusBarNotification;

import java.util.Calendar;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.actions.GlobalActions;

/**
 * The glance screen (opt-in): when a notification comes in while the screen is off, a dark clock
 * with the app's icon shows for a few seconds. Not in a pocket or face down (something near the
 * proximity sensor), not while Do Not Disturb holds the notification back, and not at night unless
 * wanted. It never shows what the notification says.
 */
public final class Glance {

    static final String ENABLED = "glance", NIGHT = "glance_night", SECONDS = "glance_seconds";
    private static final long AT_MOST_EVERY_MS = 8000, SENSOR_MS = 700;
    private static long lastMs;

    private Glance() {
    }

    public static boolean enabled(Context c) {
        return ToolkitPrefs.get(c).getBoolean(ENABLED, false);
    }

    static boolean atNight(Context c) {
        return ToolkitPrefs.get(c).getBoolean(NIGHT, false);
    }

    static int seconds(Context c) {
        return ToolkitPrefs.get(c).getInt(SECONDS, 6);
    }

    /** A notification came in (main thread). */
    public static void posted(Context c, StatusBarNotification sbn, RankingMap ranking) {
        if (!enabled(c) || sbn == null || c.getPackageName().equals(sbn.getPackageName())) return;
        PowerManager power = c.getSystemService(PowerManager.class);
        if (power.isInteractive()) return;
        Ranking r = new Ranking();
        if (ranking == null || !ranking.getRanking(sbn.getKey(), r)) return;
        boolean alerts = r.matchesInterruptionFilter() && r.getImportance() >= NotificationManager.IMPORTANCE_DEFAULT && !r.isSuspended();
        if (!worth(sbn.isClearable(), sbn.getNotification().flags, alerts)) return;
        if (!atNight(c) && night(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))) return;
        long now = android.os.SystemClock.elapsedRealtime();
        if (lastMs != 0 && now - lastMs < AT_MOST_EVERY_MS) return;
        lastMs = now;
        // The phone may go back to sleep before the sensor has answered.
        PowerManager.WakeLock awake = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "key2toolkit:glance");
        awake.acquire(3000);
        String pkg = sbn.getPackageName();
        ifUncovered(c, () -> show(pkg));
    }

    /** One that would make a sound: not a running service's, nor the heading of a group. */
    static boolean worth(boolean clearable, int flags, boolean alerts) {
        return alerts && clearable && (flags & (Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_FOREGROUND_SERVICE
                | Notification.FLAG_ONGOING_EVENT)) == 0;
    }

    static boolean night(int hour) {
        return hour >= 23 || hour < 7;
    }

    /** Runs {@code then} unless something is right in front of the screen (a sensor that says nothing counts as free). */
    private static void ifUncovered(Context c, Runnable then) {
        SensorManager sensors = c.getSystemService(SensorManager.class);
        Sensor near = sensors.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        Handler main = new Handler(Looper.getMainLooper());
        if (near == null) {
            then.run();
            return;
        }
        boolean[] over = {false};
        SensorEventListener[] listener = new SensorEventListener[1];
        Runnable silent = () -> {
            if (over[0]) return;
            over[0] = true;
            sensors.unregisterListener(listener[0]);
            then.run();
        };
        listener[0] = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent e) {
                if (over[0]) return;
                over[0] = true;
                main.removeCallbacks(silent);
                sensors.unregisterListener(this);
                if (e.values[0] >= Math.min(near.getMaximumRange(), 5f)) then.run();
            }

            @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }
        };
        sensors.registerListener(listener[0], near, SensorManager.SENSOR_DELAY_FASTEST);
        main.postDelayed(silent, SENSOR_MS);
    }

    /** Only an app with an accessibility service running may open a screen from the background. */
    private static void show(String pkg) {
        AccessibilityService host = GlobalActions.host();
        if (host == null) return;
        host.startActivity(new Intent(host, GlanceScreenActivity.class).putExtra(GlanceScreenActivity.EXTRA_PACKAGE, pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }
}
