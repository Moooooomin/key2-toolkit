package io.github.moooooomin.key2launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.provider.MediaStore;
import android.view.View;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Lists launchable apps (Korean-aware sort), caches icons, launches apps, and reports package changes. */
public final class AppRepository {

    /** One launchable activity. */
    public static final class App {
        public final ComponentName component;
        public final String label;
        final LauncherActivityInfo info;
        Drawable icon;

        App(LauncherActivityInfo info) {
            this.info = info;
            this.component = info.getComponentName();
            this.label = String.valueOf(info.getLabel());
        }
    }

    /** Called on the main thread after apps were added, removed, or changed. */
    public interface Listener {
        void onAppsChanged();
    }

    private final Context context;
    private final LauncherApps launcherApps;
    private final UserHandle user = Process.myUserHandle();
    private final Collator collator = Collator.getInstance(Locale.KOREAN);
    private final Map<String, App> byComponent = new HashMap<>();
    private List<App> apps = new ArrayList<>();
    private Listener listener;

    private final LauncherApps.Callback callback = new LauncherApps.Callback() {
        @Override public void onPackageRemoved(String packageName, UserHandle user) { reload(); }
        @Override public void onPackageAdded(String packageName, UserHandle user) { reload(); }
        @Override public void onPackageChanged(String packageName, UserHandle user) { reload(); }
        @Override public void onPackagesAvailable(String[] packageNames, UserHandle user, boolean replacing) { reload(); }
        @Override public void onPackagesUnavailable(String[] packageNames, UserHandle user, boolean replacing) { reload(); }
    };

    public AppRepository(Context context) {
        this.context = context.getApplicationContext();
        this.launcherApps = context.getSystemService(LauncherApps.class);
        reloadQuietly();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
        if (listener != null) {
            launcherApps.registerCallback(callback, new Handler(Looper.getMainLooper()));
        } else {
            launcherApps.unregisterCallback(callback);
        }
    }

    private void reload() {
        reloadQuietly();
        if (listener != null) {
            listener.onAppsChanged();
        }
    }

    private void reloadQuietly() {
        List<App> list = new ArrayList<>();
        byComponent.clear();
        String self = context.getPackageName();
        for (LauncherActivityInfo info : launcherApps.getActivityList(null, user)) {
            if (self.equals(info.getComponentName().getPackageName())) {
                continue;
            }
            App app = new App(info);
            list.add(app);
            byComponent.put(app.component.flattenToString(), app);
        }
        Collections.sort(list, (a, b) -> collator.compare(a.label, b.label));
        apps = list;
    }

    /** All apps, sorted by label. */
    public List<App> all() {
        return apps;
    }

    public App find(String flattenedComponent) {
        return flattenedComponent == null ? null : byComponent.get(flattenedComponent);
    }

    public Drawable icon(App app) {
        if (app.icon == null) {
            app.icon = app.info.getIcon(context.getResources().getDisplayMetrics().densityDpi);
        }
        return app.icon;
    }

    public void launch(App app, View source) {
        Rect bounds = null;
        if (source != null) {
            int[] pos = new int[2];
            source.getLocationOnScreen(pos);
            bounds = new Rect(pos[0], pos[1], pos[0] + source.getWidth(), pos[1] + source.getHeight());
        }
        launcherApps.startMainActivity(app.component, user, bounds, null);
    }

    public void openAppInfo(App app) {
        launcherApps.startAppDetailsActivity(app.component, user, null, null);
    }

    /**
     * Picks the launcher activity of the app that handles {@code intent} by default
     * (used for default dock apps: phone, messages, browser, camera).
     */
    public App defaultFor(Intent intent) {
        PackageManager pm = context.getPackageManager();
        ResolveInfo ri = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
        if (ri == null || ri.activityInfo == null) {
            return null;
        }
        String pkg = ri.activityInfo.packageName;
        for (App app : apps) {
            if (app.component.getPackageName().equals(pkg)) {
                return app;
            }
        }
        return null;
    }

    /** Intents used to pick the default dock: phone, messages, browser, camera. */
    public static Intent[] defaultDockIntents() {
        return new Intent[] {
            new Intent(Intent.ACTION_DIAL),
            new Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:")),
            new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://")),
            new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        };
    }
}
