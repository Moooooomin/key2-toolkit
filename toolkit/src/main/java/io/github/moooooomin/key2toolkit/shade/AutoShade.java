package io.github.moooooomin.key2toolkit.shade;

import android.content.Context;

import java.util.HashSet;
import java.util.Set;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;

/**
 * The shade by itself in chosen apps: up when one comes to the front, away when it is left. Closing
 * it by hand holds until the app is opened again, and a shade put up by hand is never taken away.
 */
public final class AutoShade {

    public static final String APPS = "shade_apps";
    static final int NOTHING = 0, SHOW = 1, HIDE = 2;

    private static final AutoShade now = new AutoShade();
    private String front;
    private boolean mine;

    AutoShade() {
    }

    public static Set<String> apps(Context c) {
        return new HashSet<>(ToolkitPrefs.get(c).getStringSet(APPS, new HashSet<>()));
    }

    static void setApps(Context c, Set<String> apps) {
        ToolkitPrefs.get(c).edit().putStringSet(APPS, new HashSet<>(apps)).apply();
    }

    /** Whether any app is chosen: without one there is no need to look at what is in front. */
    public static boolean used(Context c) {
        return now.mine || !ToolkitPrefs.get(c).getStringSet(APPS, java.util.Collections.emptySet()).isEmpty();
    }

    /** What is in front may have changed. {@code pkg} null, the status bar or a keyboard: nothing has. */
    public static void frontIs(Context c, String pkg) {
        switch (now.next(pkg, apps(c), PrivacyShade.shown())) {
            case SHOW: PrivacyShade.toggle(c); break;
            case HIDE: PrivacyShade.hide(); break;
            default: break;
        }
    }

    int next(String pkg, Set<String> chosen, boolean shown) {
        if (pkg == null || pkg.equals("com.android.systemui") || pkg.equals(front)) return NOTHING;
        front = pkg;
        if (chosen.contains(pkg)) {
            if (shown) return NOTHING;
            mine = true;
            return SHOW;
        }
        boolean hide = mine && shown;
        mine = false;
        return hide ? HIDE : NOTHING;
    }
}
