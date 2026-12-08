package io.github.moooooomin.key2toolkit.touchpad;

import android.content.Context;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/** Touch pad settings (in the toolkit's preferences; keys start with "touchpad_"). */
public final class TouchpadPrefs {

    /**
     * System: the touch pad scrolls as the phone does by itself (the best scrolling there is: an
     * injected drag cannot follow the finger, see TouchpadService). Cursor: a mouse pointer.
     * MODE_SCROLL is an old value, read as MODE_SYSTEM.
     */
    public static final int MODE_SYSTEM = 0, MODE_SCROLL = 1, MODE_CURSOR = 2;
    /** Choices shown in settings, and the mode each one stands for. */
    public static final String[] CHOICES = {Tr.t("기본 (스크롤)"), Tr.t("커서")};
    public static final int[] CHOICE_MODES = {MODE_SYSTEM, MODE_CURSOR};

    static final String MODE = "touchpad_mode";
    static final String CURSOR_SPEED = "touchpad_cursor_speed";

    private TouchpadPrefs() {
    }

    public static int mode(Context c) {
        return ToolkitPrefs.get(c).getInt(MODE, MODE_SYSTEM) == MODE_CURSOR ? MODE_CURSOR : MODE_SYSTEM;
    }

    public static String modeName(Context c) {
        return mode(c) == MODE_CURSOR ? Tr.t("커서") : Tr.t("기본 (스크롤)");
    }

    public static void setMode(Context c, int mode) {
        ToolkitPrefs.get(c).edit().putInt(MODE, mode).apply();
    }


    public static int cursorSpeed(Context c) {
        return ToolkitPrefs.get(c).getInt(CURSOR_SPEED, 1);
    }


    /** Base pointer speed (acceleration is added on top). */
    static float cursorScale(Context c) {
        switch (cursorSpeed(c)) {
            case 0: return 0.7f;
            case 2: return 1.5f;
            default: return 1.0f;
        }
    }


    static void put(Context c, String key, int value) {
        ToolkitPrefs.get(c).edit().putInt(key, value).apply();
    }

    static void put(Context c, String key, boolean value) {
        ToolkitPrefs.get(c).edit().putBoolean(key, value).apply();
    }
}
