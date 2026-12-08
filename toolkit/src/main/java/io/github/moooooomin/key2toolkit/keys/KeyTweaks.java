package io.github.moooooomin.key2toolkit.keys;

import android.content.Context;
import android.view.KeyEvent;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * Small key helpers for typing (all need Shizuku to send the changed key):
 * <ul>
 *   <li>sticky Shift / Alt: tap the key once and the next key gets it (tap twice: locked until the
 *       next tap), so it doesn't have to be held;</li>
 *   <li>remapped keys: a key you rarely use (e.g. $) sends another key instead, or acts as a
 *       one-shot Shift / Alt (a right Shift for the KEY2).</li>
 * </ul>
 */
public final class KeyTweaks {

    public static final String STICKY_SHIFT = "sticky_shift", STICKY_ALT = "sticky_alt";
    /** Peek: hold the Speed key alone for the newest notifications (on by default). */
    public static final String PEEK = "peek";
    private static final String REMAP = "key_remap";
    /** Remap targets that are not keys: the next key gets Shift / Alt. */
    public static final String TO_SHIFT = "shift", TO_ALT = "alt";

    private static Map<Integer, String> remapCache;

    private KeyTweaks() {
    }

    public static boolean sticky(Context c, String which) {
        return ToolkitPrefs.get(c).getBoolean(which, false);
    }

    public static boolean peek(Context c) {
        return ToolkitPrefs.get(c).getBoolean(PEEK, true);
    }

    public static void setSticky(Context c, String which, boolean on) {
        ToolkitPrefs.get(c).edit().putBoolean(which, on).apply();
    }

    /** Source key code → target ({@link AppKeys#pcKey} action, {@link #TO_SHIFT} or {@link #TO_ALT}). */
    public static synchronized Map<Integer, String> remaps(Context c) {
        if (remapCache == null) {
            remapCache = new LinkedHashMap<>();
            try {
                JSONObject o = new JSONObject(ToolkitPrefs.get(c).getString(REMAP, "{}"));
                for (Iterator<String> it = o.keys(); it.hasNext(); ) {
                    String k = it.next();
                    remapCache.put(Integer.parseInt(k), o.getString(k));
                }
            } catch (JSONException | NumberFormatException ignored) {
                // start empty
            }
        }
        return remapCache;
    }

    public static synchronized void setRemap(Context c, int from, String to) {
        Map<Integer, String> m = new LinkedHashMap<>(remaps(c));
        if (to == null) m.remove(from); else m.put(from, to);
        JSONObject o = new JSONObject();
        try {
            for (Map.Entry<Integer, String> e : m.entrySet()) o.put(String.valueOf(e.getKey()), e.getValue());
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        ToolkitPrefs.get(c).edit().putString(REMAP, o.toString()).apply();
        remapCache = m;
    }

    /** What a remapped key can become, in menu order. */
    public static List<String> targets() {
        List<String> out = new ArrayList<>();
        out.add(TO_SHIFT);
        out.add(TO_ALT);
        for (String a : AppKeys.actions()) if (AppKeys.needsShizuku(a)) out.add(a);
        return out;
    }

    public static String targetName(String target) {
        if (TO_SHIFT.equals(target)) return Tr.t("Shift (다음 글자 하나)");
        if (TO_ALT.equals(target)) return Tr.t("Alt (다음 글자 하나)");
        return AppKeys.actionName(target);
    }

    /** Keys that must keep their meaning (they can't be remapped). */
    public static boolean protectedKey(int code) {
        return code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_HOME || code == KeyEvent.KEYCODE_POWER
                || code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN
                || KeyEvent.isModifierKey(code);
    }
}
