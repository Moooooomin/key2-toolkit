package io.github.moooooomin.key2toolkit.clip;

import android.content.Context;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.touchpad.KeyInjector;

/**
 * Texts copied lately, newest first. Only while the user has it on, only in memory (gone when the
 * phone restarts), and without what an app marked as private, such as a password manager's.
 */
public final class ClipStore {

    private static final String ENABLED = "clip_history";
    static final int MAX = 30;
    private static final List<String> clips = new ArrayList<>();

    private ClipStore() {
    }

    public static boolean enabled(Context c) {
        return ToolkitPrefs.get(c).getBoolean(ENABLED, false);
    }

    static void setEnabled(Context c, boolean on) {
        ToolkitPrefs.get(c).edit().putBoolean(ENABLED, on).apply();
        if (!on) clear();
        KeyInjector.get(c).watchClipboard();
    }

    public static synchronized void add(String text, boolean sensitive) {
        if (sensitive || text == null || text.trim().isEmpty()) return;
        clips.remove(text);
        clips.add(0, text);
        while (clips.size() > MAX) clips.remove(clips.size() - 1);
    }

    static synchronized List<String> all() {
        return Collections.unmodifiableList(new ArrayList<>(clips));
    }

    static synchronized void remove(String text) {
        clips.remove(text);
    }

    static synchronized void clear() {
        clips.clear();
    }
}
