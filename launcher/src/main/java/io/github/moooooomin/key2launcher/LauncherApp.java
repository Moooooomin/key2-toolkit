package io.github.moooooomin.key2launcher;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.DynamicColorsOptions;

/**
 * Launcher theme: Material You colors from the wallpaper or from a chosen seed color, applied to
 * every launcher screen, and the light/dark choice for the drawer, menus and settings.
 */
public class LauncherApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        io.github.moooooomin.key2.common.CrashLog.install(this);
        applyNightMode(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityPreCreated(Activity activity, Bundle state) { applyColors(activity); }
            @Override public void onActivityCreated(Activity activity, Bundle state) { }
            @Override public void onActivityStarted(Activity activity) { }
            @Override public void onActivityResumed(Activity activity) { }
            @Override public void onActivityPaused(Activity activity) { }
            @Override public void onActivityStopped(Activity activity) { }
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) { }
            @Override public void onActivityDestroyed(Activity activity) { }
        });
    }

    @Override
    public void onConfigurationChanged(@androidx.annotation.NonNull android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        io.github.moooooomin.key2.common.Tr.reset();   // the phone's language may have changed
    }

    public static void applyNightMode(Context context) {
        int night = LauncherPrefs.themeNight(context);
        AppCompatDelegate.setDefaultNightMode(night == 1 ? AppCompatDelegate.MODE_NIGHT_NO
                : night == 2 ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    static void applyColors(Activity activity) {
        int color = LauncherPrefs.themeColor(activity);
        DynamicColorsOptions.Builder options = new DynamicColorsOptions.Builder();
        if (color > 0 && color <= LauncherPrefs.SEED_COLORS.length) {
            options.setContentBasedSource(LauncherPrefs.SEED_COLORS[color - 1]);
        }
        DynamicColors.applyToActivityIfAvailable(activity, options.build());
    }
}
