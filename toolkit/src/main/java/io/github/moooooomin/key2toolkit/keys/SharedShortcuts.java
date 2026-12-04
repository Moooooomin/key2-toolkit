package io.github.moooooomin.key2toolkit.keys;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;

/** Reads the KEY2 launcher's letter shortcuts (same signing key) so Speed + letter opens the same apps. */
public final class SharedShortcuts {

    public static final String LAUNCHER = "io.github.moooooomin.key2launcher";
    private static final Uri URI = Uri.parse("content://io.github.moooooomin.key2launcher.shortcuts");

    private SharedShortcuts() {
    }

    /** The long-press shortcut of a letter, or its short-press one, or null. */
    public static LetterShortcuts.Shortcut lookup(Context context, char letter) {
        String longJson = null, shortJson = null;
        try (Cursor c = context.getContentResolver().query(URI, null, null, null, null)) {
            if (c == null) return null;
            while (c.moveToNext()) {
                String key = c.getString(0);
                if (key.equals("L_" + letter)) longJson = c.getString(1);
                if (key.equals("S_" + letter)) shortJson = c.getString(1);
            }
        } catch (RuntimeException e) {
            return null;   // launcher not installed, or signed with another key
        }
        String json = longJson != null ? longJson : shortJson;
        return json == null ? null : LetterShortcuts.Shortcut.fromJson(json);
    }

    public static boolean launcherInstalled(Context context) {
        return context.getPackageManager().getLaunchIntentForPackage(LAUNCHER) != null;
    }

    /** Opens the launcher's letter shortcut list. */
    public static Intent settingsIntent() {
        return new Intent().setClassName(LAUNCHER, LAUNCHER + ".ShortcutSettingsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
