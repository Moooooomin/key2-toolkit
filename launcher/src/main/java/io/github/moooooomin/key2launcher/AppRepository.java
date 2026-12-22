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
        /** The name shown: the one set by hand (설정한 이름) or the app's own. */
        public final String label;
        /** The app's own name (search finds both). */
        public final String originalLabel;
        final LauncherActivityInfo info;
        Drawable icon;

        App(LauncherActivityInfo info, String customLabel) {
            this.info = info;
            this.component = info.getComponentName();
            this.originalLabel = String.valueOf(info.getLabel());
            this.label = customLabel != null ? customLabel : originalLabel;
        }
    }

    /** Called on the main thread after apps were added, removed, or changed. */
    public interface Listener {
        void onAppsChanged();

        /** An app changed its shortcuts (many do with every message); the apps themselves are the same. */
        default void onShortcutsChanged(String packageName) { }
    }

    private final Context context;
    private final LauncherApps launcherApps;
    private final UserHandle user = Process.myUserHandle();
    private final Collator collator = Collator.getInstance(Locale.KOREAN);
    private final Map<String, App> byComponent = new HashMap<>();
    private List<App> apps = new ArrayList<>();
    private Listener listener;
    private IconPack iconPack;
    private final AppOverrides overrides;
    private int iconShape;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable reload = this::reload;

    private final LauncherApps.Callback callback = new LauncherApps.Callback() {
        @Override public void onPackageRemoved(String packageName, UserHandle user) { reloadSoon(); }
        @Override public void onPackageAdded(String packageName, UserHandle user) { reloadSoon(); }
        @Override public void onPackageChanged(String packageName, UserHandle user) { reloadSoon(); }
        @Override public void onPackagesAvailable(String[] packageNames, UserHandle user, boolean replacing) { reloadSoon(); }
        @Override public void onPackagesUnavailable(String[] packageNames, UserHandle user, boolean replacing) { reloadSoon(); }
        @Override public void onShortcutsChanged(String packageName, java.util.List<android.content.pm.ShortcutInfo> shortcuts, UserHandle user) {
            if (listener != null) listener.onShortcutsChanged(packageName);
        }
    };

    public AppRepository(Context context) {
        this.context = context.getApplicationContext();
        this.launcherApps = context.getSystemService(LauncherApps.class);
        this.overrides = new AppOverrides(context);
        reloadQuietly();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
        if (listener != null) {
            launcherApps.registerCallback(callback, main);
        } else {
            launcherApps.unregisterCallback(callback);
            main.removeCallbacks(reload);
        }
    }

    /** Updating one app reports several changes in a row: read the apps once, shortly after. */
    private void reloadSoon() {
        main.removeCallbacks(reload);
        main.postDelayed(reload, 200);
    }

    /** Reads the apps again (also after a name or icon was changed by hand). */
    public void reload() {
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
            App app = new App(info, overrides.label(info.getComponentName().flattenToString()));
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

    /**
     * Icon for the current theme: with {@code themed}, apps that ship a monochrome layer (Android 13+)
     * get it tinted on a circle in the theme colors; other apps keep their own icon.
     */
    /** Icon pack to use (package name), or null/empty for the apps' own icons. */
    public void setIconPack(String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            iconPack = null;
        } else if (iconPack == null || !iconPack.packageName.equals(packageName)) {
            iconPack = IconPack.load(context, packageName);
        }
    }

    /** Icon shape for apps' own icons (IconShapes.*); icon pack and hand-picked icons keep theirs. */
    public void setIconShape(int shape) {
        iconShape = shape;
    }

    /** An icon chosen by hand for an app ({@code pack:…} / {@code app:…}), or null. */
    Drawable customIcon(App app) {
        String spec = overrides.icon(app.component.flattenToString());
        if (spec == null) return null;
        if (spec.startsWith("pack:")) {
            int slash = spec.indexOf('/');
            return slash < 0 ? null : IconPack.single(context, spec.substring(5, slash), spec.substring(slash + 1));
        }
        if (spec.startsWith("app:")) {
            App other = find(spec.substring(4));
            return other == null ? null : IconShapes.apply(icon(other), iconShape);
        }
        return null;
    }

    public Drawable icon(App app, boolean themed, int background, int foreground) {
        Drawable custom = customIcon(app);
        if (custom != null) {
            return custom;
        }
        Drawable base = icon(app);
        if (iconPack != null) {
            Drawable packed = iconPack.icon(app.component, base, 192);
            if (packed != null) {
                return packed;
            }
        }
        if (themed && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
                && base instanceof android.graphics.drawable.AdaptiveIconDrawable) {
            Drawable mono = ((android.graphics.drawable.AdaptiveIconDrawable) base).getMonochrome();
            if (mono != null) {
                Drawable.ConstantState state = mono.getConstantState();
                return new ThemedIconDrawable(state != null ? state.newDrawable() : mono, background, foreground);
            }
        }
        return IconShapes.apply(base, iconShape);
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
