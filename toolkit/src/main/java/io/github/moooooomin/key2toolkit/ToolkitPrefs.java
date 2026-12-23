package io.github.moooooomin.key2toolkit;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.view.KeyEvent;

/** Toolkit settings and small helpers shared by its screens and services. */
public final class ToolkitPrefs {

    private static final String PREFS = "toolkit";
    /** Key code of the Speed key (on this LineageOS build it acts as Ctrl). */
    public static final String SPEED_KEY = "speed_key";

    private ToolkitPrefs() {
    }

    public static SharedPreferences get(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int speedKey(Context c) {
        return get(c).getInt(SPEED_KEY, KeyEvent.KEYCODE_CTRL_LEFT);
    }

    public static String keyName(int keyCode) {
        String name = KeyEvent.keyCodeToString(keyCode);
        return name.startsWith("KEYCODE_") ? name.substring(8) : name;
    }

    /** Set once the first-run tutorial was shown. */
    public static final String ONBOARDING_DONE = "onboarding_done";
    /** The last "new features" guide shown (OnboardingActivity.NEWS). */
    public static final String NEWS_SEEN = "news_seen";

    /**
     * Best effort: true when Android's "restricted settings" protection is still on for this app
     * (sideloaded APK, Android 13+): its accessibility services and notification access stay greyed
     * out until the user allows it in the app info screen.
     */
    public static boolean restrictedByAndroid(Context c) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            return false;
        }
        try {
            android.app.AppOpsManager ops = c.getSystemService(android.app.AppOpsManager.class);
            int mode = ops.unsafeCheckOpNoThrow("android:access_restricted_settings", android.os.Process.myUid(), c.getPackageName());
            return mode == android.app.AppOpsManager.MODE_ERRORED || mode == android.app.AppOpsManager.MODE_IGNORED;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** True when the given accessibility service of this app is switched on. */
    public static boolean serviceEnabled(Context c, Class<? extends AccessibilityService> service) {
        String enabled = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        ComponentName cn = new ComponentName(c, service);
        return enabled.contains(cn.flattenToString()) || enabled.contains(cn.flattenToShortString());
    }
}
