package io.github.moooooomin.key2toolkit;

import android.app.Application;

import com.google.android.material.color.DynamicColors;

/** Applies Material You dynamic color (palette taken from the wallpaper) to every screen. */
public class ToolkitApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        io.github.moooooomin.key2.common.CrashLog.install(this);
        io.github.moooooomin.key2toolkit.hub.HubStore.addListener(() -> io.github.moooooomin.key2toolkit.hub.HubWidget.refreshAll(this));
        DynamicColors.applyToActivitiesIfAvailable(this);
    }

    @Override
    public void onConfigurationChanged(@androidx.annotation.NonNull android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        io.github.moooooomin.key2.common.Tr.reset();   // the phone's language may have changed
    }
}
