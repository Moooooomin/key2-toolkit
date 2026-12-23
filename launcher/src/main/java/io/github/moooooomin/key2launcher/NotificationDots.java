package io.github.moooooomin.key2launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.core.app.NotificationManagerCompat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Which apps currently have notifications. The KEY2 toolkit watches notifications and shares only
 * the package names (same signing key); the launcher itself has no notification listener, because
 * Play Protect blocks sideloaded apps that declare one.
 */
public final class NotificationDots {

    public interface Listener {
        void onDotsChanged();
    }

    public static final String TOOLKIT = "io.github.moooooomin.key2toolkit";
    /** The toolkit's listener, for the notification access screen. */
    public static final ComponentName LISTENER = new ComponentName(TOOLKIT, TOOLKIT + ".dots.DotListenerService");
    private static final Uri URI = Uri.parse("content://io.github.moooooomin.key2toolkit.dots");

    private static final Map<String, Integer> packages = new HashMap<>();
    private static final List<Listener> listeners = new ArrayList<>();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final ExecutorService io = Executors.newSingleThreadExecutor();
    private static Context app;
    private static ContentObserver observer;

    private NotificationDots() {
    }

    public static synchronized boolean has(String packageName) {
        return packages.containsKey(packageName);
    }

    /** How many notifications an app has (0 = none). */
    public static synchronized int count(String packageName) {
        Integer n = packages.get(packageName);
        return n == null ? 0 : n;
    }

    /** All of them together. */
    public static synchronized int total() {
        int sum = 0;
        for (int n : packages.values()) sum += n;
        return sum;
    }

    /** Starts watching the toolkit when the first listener comes. Main thread only. */
    public static void addListener(Context context, Listener l) {
        listeners.add(l);
        if (observer == null) {
            app = context.getApplicationContext();
            observer = new ContentObserver(main) {
                @Override
                public void onChange(boolean selfChange) {
                    reload();
                }
            };
            // Works even before the toolkit is installed: the observer only waits for a change.
            app.getContentResolver().registerContentObserver(URI, true, observer);
        }
        reload();
    }

    public static void removeListener(Listener l) {
        listeners.remove(l);
        if (listeners.isEmpty() && observer != null) {
            app.getContentResolver().unregisterContentObserver(observer);
            observer = null;
        }
    }

    /** Asks the toolkit again (also after the user comes back from the permission screen). */
    public static void reload() {
        if (app == null) return;
        Context context = app;
        io.execute(() -> {
            Map<String, Integer> current = new HashMap<>();
            try (Cursor c = context.getContentResolver().query(URI, null, null, null, null)) {
                int countColumn = c == null ? -1 : c.getColumnIndex("count");   // toolkit 0.3.0+
                while (c != null && c.moveToNext()) current.put(c.getString(0), countColumn >= 0 ? c.getInt(countColumn) : 1);
            } catch (RuntimeException e) {
                // Toolkit missing, older, or signed with another key: no dots.
            }
            main.post(() -> {
                synchronized (NotificationDots.class) {
                    if (packages.equals(current)) return;
                    packages.clear();
                    packages.putAll(current);
                }
                for (Listener l : new ArrayList<>(listeners)) l.onDotsChanged();
            });
        });
    }

    /** True when the KEY2 toolkit is installed with notification dots in it (0.2.1 or later). */
    public static boolean toolkitReady(Context context) {
        try {
            context.getPackageManager().getServiceInfo(LISTENER, PackageManager.MATCH_DISABLED_COMPONENTS);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** True when the user allowed the toolkit to see notifications. */
    public static boolean permitted(Context context) {
        return NotificationManagerCompat.getEnabledListenerPackages(context).contains(TOOLKIT);
    }
}
