package io.github.moooooomin.key2toolkit.actions;

import android.accessibilityservice.AccessibilityService;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * System actions the KEY2 launcher asks for (screen off, recent apps, screenshot, …). They need an
 * accessibility service, so whichever of the toolkit's services is on does them.
 */
public final class GlobalActions {

    private static final List<WeakReference<AccessibilityService>> services = new ArrayList<>();

    private GlobalActions() {
    }

    public static synchronized void register(AccessibilityService service) {
        unregister(service);
        services.add(new WeakReference<>(service));
    }

    public static synchronized void unregister(AccessibilityService service) {
        services.removeIf(r -> r.get() == null || r.get() == service);
    }

    /** One of the toolkit's accessibility services that is on (for overlays), or null. */
    public static synchronized AccessibilityService host() {
        for (WeakReference<AccessibilityService> r : services) {
            AccessibilityService s = r.get();
            if (s != null) return s;
        }
        return null;
    }

    /** Runs a GLOBAL_ACTION_*; false when no toolkit accessibility service is on. */
    public static synchronized boolean perform(int action) {
        for (WeakReference<AccessibilityService> r : services) {
            AccessibilityService s = r.get();
            if (s != null && s.performGlobalAction(action)) return true;
        }
        return false;
    }
}
