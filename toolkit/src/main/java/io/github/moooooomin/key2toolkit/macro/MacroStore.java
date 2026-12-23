package io.github.moooooomin.key2toolkit.macro;

import android.content.Context;
import android.view.KeyEvent;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.moooooomin.key2.common.Tr;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.keys.AppKeys;

/**
 * Macros: a name and steps done one after another by one key. A step is a string:
 * {@code text:…} (typed at the caret), {@code chord:<meta>:<key code>} (e.g. Ctrl + A),
 * {@code app:<package>}, {@code wait:<ms>}, or an action of {@link AppKeys} (a PC key, back, …).
 */
public final class MacroStore {

    static final String TEXT = "text:", CHORD = "chord:", APP = "app:", WAIT = "wait:";
    private static final String PREF = "macros", ACTION = "macro:";

    private MacroStore() {
    }

    /** The {@link AppKeys} action that runs a macro. */
    public static String action(String name) {
        return ACTION + name;
    }

    /** The macro an action runs, or null. */
    public static String nameOf(String action) {
        return action != null && action.startsWith(ACTION) ? action.substring(ACTION.length()) : null;
    }

    public static Map<String, List<String>> all(Context c) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        try {
            JSONArray a = new JSONArray(ToolkitPrefs.get(c).getString(PREF, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                JSONArray s = o.getJSONArray("s");
                List<String> steps = new ArrayList<>();
                for (int k = 0; k < s.length(); k++) steps.add(s.getString(k));
                out.put(o.getString("n"), steps);
            }
        } catch (JSONException e) {
            // what could be read
        }
        return out;
    }

    static void save(Context c, Map<String, List<String>> macros) {
        JSONArray a = new JSONArray();
        try {
            for (Map.Entry<String, List<String>> e : macros.entrySet()) {
                a.put(new JSONObject().put("n", e.getKey()).put("s", new JSONArray(e.getValue())));
            }
        } catch (JSONException ignored) {
            // Strings only; can't fail.
        }
        ToolkitPrefs.get(c).edit().putString(PREF, a.toString()).apply();
    }

    static int number(String step) {
        try {
            return Integer.parseInt(step.substring(step.lastIndexOf(':') + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** {meta state, key code} of a chord. */
    static int[] chord(String step) {
        String[] p = step.split(":");
        try {
            return new int[] {Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            return new int[] {0, 0};
        }
    }

    static String ctrl(int keyCode) {
        return CHORD + (KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON) + ":" + keyCode;
    }

    static boolean needsShizuku(String step) {
        return step.startsWith(CHORD) || AppKeys.needsShizuku(step);
    }

    /** What a step does, in words ({@code app} names a package). */
    static String describe(String step, java.util.function.Function<String, String> app) {
        if (step.startsWith(TEXT)) return Tr.t("글 넣기: ") + step.substring(TEXT.length());
        if (step.startsWith(CHORD)) return "Ctrl + " + AppKeys.keyName(chord(step)[1]);
        if (step.startsWith(APP)) return Tr.t("앱 열기: ") + app.apply(step.substring(APP.length()));
        if (step.startsWith(WAIT)) return String.format(java.util.Locale.KOREA, Tr.t("%s초 기다리기"), trim(number(step) / 1000f));
        return AppKeys.actionName(step);
    }

    private static String trim(float seconds) {
        return seconds == Math.round(seconds) ? String.valueOf(Math.round(seconds)) : String.valueOf(seconds);
    }
}
