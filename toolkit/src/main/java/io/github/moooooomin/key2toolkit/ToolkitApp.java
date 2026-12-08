package io.github.moooooomin.key2toolkit;

import android.app.Application;

import com.google.android.material.color.DynamicColors;

/** Applies Material You dynamic color (palette taken from the wallpaper) to every screen. */
public class ToolkitApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        io.github.moooooomin.key2.common.CrashLog.install(this);
        DynamicColors.applyToActivitiesIfAvailable(this);
    }
}
