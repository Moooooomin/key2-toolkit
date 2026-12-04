package io.github.moooooomin.key2launcher;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.LauncherApps;
import android.content.pm.ShortcutInfo;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Process;
import android.os.UserHandle;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * App shortcuts ("새 탭", "새 채팅" …) from LauncherApps: the ones an app offers for its icon, and
 * the ones pinned to the home screen. Only the default home app may read them.
 */
final class DeepShortcuts {

    private static final int MAX = 5;
    private final Context context;
    private final LauncherApps apps;
    private final UserHandle user = Process.myUserHandle();
    private Map<String, ShortcutInfo> pinned;

    DeepShortcuts(Context context) {
        this.context = context.getApplicationContext();
        this.apps = context.getSystemService(LauncherApps.class);
    }

    /** True when this launcher is the default home app (only then are shortcuts readable). */
    boolean available() {
        try {
            return apps.hasShortcutHostPermission();
        } catch (SecurityException | IllegalStateException e) {
            return false;
        }
    }

    /** The shortcuts an app offers for one of its icons: static ones first, then dynamic, by rank. */
    List<ShortcutInfo> forActivity(ComponentName activity) {
        if (!available()) return Collections.emptyList();
        try {
            LauncherApps.ShortcutQuery q = new LauncherApps.ShortcutQuery()
                    .setPackage(activity.getPackageName())
                    .setActivity(activity)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC | LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST);
            List<ShortcutInfo> list = apps.getShortcuts(q, user);
            if (list == null) return Collections.emptyList();
            List<ShortcutInfo> out = new ArrayList<>();
            for (ShortcutInfo s : list) if (s.isEnabled()) out.add(s);
            out.sort((a, b) -> a.isDeclaredInManifest() != b.isDeclaredInManifest()
                    ? (a.isDeclaredInManifest() ? -1 : 1) : Integer.compare(a.getRank(), b.getRank()));
            return out.size() > MAX ? new ArrayList<>(out.subList(0, MAX)) : out;
        } catch (SecurityException | IllegalStateException e) {
            return Collections.emptyList();
        }
    }

    /** A pinned shortcut by package and id (cached until {@link #invalidate()}), or null. */
    ShortcutInfo pinned(String packageName, String id) {
        if (pinned == null) {
            pinned = new HashMap<>();
            if (available()) {
                try {
                    List<ShortcutInfo> list = apps.getShortcuts(new LauncherApps.ShortcutQuery()
                            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED), user);
                    if (list != null) for (ShortcutInfo s : list) pinned.put(s.getPackage() + "/" + s.getId(), s);
                } catch (SecurityException | IllegalStateException ignored) {
                    // not the default home app
                }
            }
        }
        return pinned.get(packageName + "/" + id);
    }

    void invalidate() {
        pinned = null;
    }

    Drawable icon(ShortcutInfo s) {
        try {
            Drawable d = apps.getShortcutIconDrawable(s, context.getResources().getDisplayMetrics().densityDpi);
            if (d != null) return d;
        } catch (SecurityException | IllegalStateException ignored) {
            // fall through
        }
        return context.getPackageManager().getDefaultActivityIcon();
    }

    boolean launch(String packageName, String id, View source) {
        Rect bounds = null;
        if (source != null) {
            int[] pos = new int[2];
            source.getLocationOnScreen(pos);
            bounds = new Rect(pos[0], pos[1], pos[0] + source.getWidth(), pos[1] + source.getHeight());
        }
        try {
            apps.startShortcut(packageName, id, bounds, null, user);
            return true;
        } catch (ActivityNotFoundException | IllegalStateException | SecurityException e) {
            return false;
        }
    }

    /** Keeps a shortcut that was dragged to the home screen (adds it to this app's pinned set). */
    void pin(String packageName, String id) {
        changePinned(packageName, id, true);
    }

    /** Lets go of a shortcut removed from the home screen. */
    void unpin(String packageName, String id) {
        changePinned(packageName, id, false);
    }

    private void changePinned(String packageName, String id, boolean add) {
        if (!available()) return;
        try {
            List<String> ids = new ArrayList<>();
            List<ShortcutInfo> list = apps.getShortcuts(new LauncherApps.ShortcutQuery().setPackage(packageName)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED), user);
            if (list != null) for (ShortcutInfo s : list) ids.add(s.getId());
            if (add && !ids.contains(id)) ids.add(id);
            if (!add) ids.remove(id);
            apps.pinShortcuts(packageName, ids, user);
            invalidate();
        } catch (SecurityException | IllegalStateException ignored) {
            // not the default home app
        }
    }

    /** A shortcut icon with its app's icon as a small badge in the corner (as Pixel Launcher shows them). */
    static Drawable badged(Drawable icon, Drawable app) {
        return new Drawable() {
            private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                icon.setBounds(b);
                icon.draw(canvas);
                int s = Math.round(b.width() * 0.42f);
                Rect badge = new Rect(b.right - s, b.bottom - s, b.right, b.bottom);
                ring.setColor(0xFFFFFFFF);
                canvas.drawCircle(badge.exactCenterX(), badge.exactCenterY(), s / 2f + b.width() * 0.03f, ring);
                app.setBounds(badge);
                app.draw(canvas);
            }

            @Override public void setAlpha(int alpha) { icon.setAlpha(alpha); app.setAlpha(alpha); }
            @Override public void setColorFilter(ColorFilter filter) { icon.setColorFilter(filter); }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
            @Override public int getIntrinsicWidth() { return icon.getIntrinsicWidth(); }
            @Override public int getIntrinsicHeight() { return icon.getIntrinsicHeight(); }
        };
    }
}
