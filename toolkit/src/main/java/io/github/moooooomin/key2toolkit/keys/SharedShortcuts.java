package io.github.moooooomin.key2toolkit.keys;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Reads the KEY2 launcher's letter shortcuts (same signing key) so Speed + letter opens the same apps. */
public final class SharedShortcuts {

    public static final String LAUNCHER = "io.github.moooooomin.key2launcher";
    private static final Uri URI = Uri.parse("content://io.github.moooooomin.key2launcher.shortcuts");

    private SharedShortcuts() {
    }

    /** The launcher's shortcuts as last read ("L_a" / "S_a" to json); null = never read yet. */
    private static volatile Map<String, String> cache;
    private static final AtomicBoolean reading = new AtomicBoolean();
    private static final ExecutorService io = Executors.newSingleThreadExecutor();

    /**
     * Reads the shortcuts again in the background. Called when the Speed key goes down, so they are
     * fresh by the time the letter comes, and the letter itself doesn't wait for the launcher (whose
     * process may have to start first).
     */
    public static void refresh(Context context) {
        if (!reading.compareAndSet(false, true)) return;
        Context app = context.getApplicationContext();
        io.execute(() -> {
            try {
                cache = read(app);
            } finally {
                reading.set(false);
            }
        });
    }

    /** The long-press shortcut of a letter, or its short-press one, or null. */
    public static LetterShortcuts.Shortcut lookup(Context context, char letter) {
        Map<String, String> all = cache;
        if (all == null) cache = all = read(context);   // the very first time
        String json = all.get("L_" + letter);
        if (json == null) json = all.get("S_" + letter);
        return json == null ? null : LetterShortcuts.Shortcut.fromJson(json);
    }

    private static Map<String, String> read(Context context) {
        Map<String, String> out = new HashMap<>();
        try (Cursor c = context.getContentResolver().query(URI, null, null, null, null)) {
            while (c != null && c.moveToNext()) out.put(c.getString(0), c.getString(1));
        } catch (RuntimeException e) {
            out.clear();   // launcher not installed, or signed with another key
        }
        return out;
    }

    public static boolean launcherInstalled(Context context) {
        return context.getPackageManager().getLaunchIntentForPackage(LAUNCHER) != null;
    }

    /** Opens the launcher's letter shortcut list. */
    public static Intent settingsIntent() {
        return new Intent().setClassName(LAUNCHER, LAUNCHER + ".ShortcutSettingsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
