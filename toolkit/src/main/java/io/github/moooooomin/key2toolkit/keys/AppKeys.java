package io.github.moooooomin.key2toolkit.keys;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.view.KeyEvent;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * Keys inside apps, set for all apps and, where wanted, for one app:
 * <ul>
 *   <li>{@link #SINGLE}: a key pressed on its own while nothing is being typed, e.g. Space = one
 *       screen down, Shift + Space = one screen up, T = top, B = bottom (like BlackBerry OS).</li>
 *   <li>{@link #PC}: the PC key layer: hold the layer key (Sym unless changed) and press a key to
 *       send Esc, Tab, arrows, Page Up/Down, Home/End, F1–F12 … (needs Shizuku to send keys).</li>
 * </ul>
 * A key is its key code, plus {@link #SHIFT} when Shift is held. An action is one of the
 * {@code ACTION_*} names or {@code "key:<key code>"} for a PC key. Stored as one JSON object.
 */
public final class AppKeys {

    public static final int SINGLE = 0, PC = 1;
    /** Added to a key code when the key is pressed with Shift. */
    public static final int SHIFT = 1 << 16;

    public static final String SCROLL_PAGE_DOWN = "scroll_page_down", SCROLL_PAGE_UP = "scroll_page_up",
            SCROLL_DOWN = "scroll_down", SCROLL_UP = "scroll_up", SCROLL_TOP = "scroll_top", SCROLL_BOTTOM = "scroll_bottom",
            BACK = "back", HOME = "home", RECENTS = "recents", NOTIFICATIONS = "notifications",
            QUICK_SETTINGS = "quick_settings", SCREENSHOT = "screenshot",
            /** The clipboard history. */
            CLIPBOARD = "clipboard";
    private static final String KEY_PREFIX = "key:";

    /** Default layer key: Sym (its own meaning comes back when it is tapped alone). */
    public static final int DEFAULT_LAYER_KEY = KeyEvent.KEYCODE_SYM;

    private static final String PREF = "app_keys";
    /**
     * Apps where single keys are off unless turned on: home screens are added at run time (the
     * KEY2 launcher searches as you type), plus terminals and the toolkit itself.
     */
    private static final String[] SINGLE_OFF = {
            "io.github.moooooomin.key2toolkit", "io.github.moooooomin.key2launcher", "com.android.systemui",
            "com.termux", "org.connectbot", "com.sonelli.juicessh", "jackpal.androidterm"};

    private static JSONObject cache;
    private static Set<String> homeApps;

    private AppKeys() {
    }

    // ----- what an action is -----

    public static String pcKey(int keyCode) {
        return KEY_PREFIX + keyCode;
    }

    /** The key code sent by a PC key action, or 0. */
    public static int pcKeyCode(String action) {
        if (action == null || !action.startsWith(KEY_PREFIX)) return 0;
        try {
            return Integer.parseInt(action.substring(KEY_PREFIX.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Actions to choose from, in menu order (the scroll and screen actions, then PC keys). */
    public static List<String> actions() {
        List<String> out = new ArrayList<>();
        Collections.addAll(out, SCROLL_PAGE_DOWN, SCROLL_PAGE_UP, SCROLL_DOWN, SCROLL_UP, SCROLL_TOP, SCROLL_BOTTOM,
                BACK, HOME, RECENTS, NOTIFICATIONS, QUICK_SETTINGS, SCREENSHOT, CLIPBOARD);
        for (int code : PC_KEYS) out.add(pcKey(code));
        return out;
    }

    private static final int[] PC_KEYS = {
            KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_PAGE_DOWN,
            KeyEvent.KEYCODE_MOVE_HOME, KeyEvent.KEYCODE_MOVE_END, KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.KEYCODE_DEL,
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_INSERT, KeyEvent.KEYCODE_MENU,
            KeyEvent.KEYCODE_F1, KeyEvent.KEYCODE_F2, KeyEvent.KEYCODE_F3, KeyEvent.KEYCODE_F4, KeyEvent.KEYCODE_F5,
            KeyEvent.KEYCODE_F6, KeyEvent.KEYCODE_F7, KeyEvent.KEYCODE_F8, KeyEvent.KEYCODE_F9, KeyEvent.KEYCODE_F10,
            KeyEvent.KEYCODE_F11, KeyEvent.KEYCODE_F12};

    /** True when the action sends a key (needs Shizuku). */
    public static boolean needsShizuku(String action) {
        return pcKeyCode(action) != 0;
    }

    public static String actionName(String action) {
        if (action == null) return Tr.t("없음");
        switch (action) {
            case SCROLL_PAGE_DOWN: return Tr.t("한 화면 아래로");
            case SCROLL_PAGE_UP: return Tr.t("한 화면 위로");
            case SCROLL_DOWN: return Tr.t("조금 아래로");
            case SCROLL_UP: return Tr.t("조금 위로");
            case SCROLL_TOP: return Tr.t("맨 위로");
            case SCROLL_BOTTOM: return Tr.t("맨 아래로");
            case BACK: return Tr.t("뒤로");
            case HOME: return Tr.t("홈 화면");
            case RECENTS: return Tr.t("최근 앱");
            case NOTIFICATIONS: return Tr.t("알림창");
            case QUICK_SETTINGS: return Tr.t("빠른 설정");
            case SCREENSHOT: return Tr.t("스크린샷");
            case CLIPBOARD: return Tr.t("클립보드 기록");
            default:
                String macro = io.github.moooooomin.key2toolkit.macro.MacroStore.nameOf(action);
                if (macro != null) return Tr.t("매크로: ") + macro;
                int code = pcKeyCode(action);
                return code != 0 ? pcKeyName(code) : Tr.t("없음");
        }
    }

    public static String pcKeyName(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_ESCAPE: return "Esc";
            case KeyEvent.KEYCODE_TAB: return "Tab";
            case KeyEvent.KEYCODE_DPAD_UP: return Tr.t("↑ 위");
            case KeyEvent.KEYCODE_DPAD_DOWN: return Tr.t("↓ 아래");
            case KeyEvent.KEYCODE_DPAD_LEFT: return Tr.t("← 왼쪽");
            case KeyEvent.KEYCODE_DPAD_RIGHT: return Tr.t("→ 오른쪽");
            case KeyEvent.KEYCODE_PAGE_UP: return "Page Up";
            case KeyEvent.KEYCODE_PAGE_DOWN: return "Page Down";
            case KeyEvent.KEYCODE_MOVE_HOME: return Tr.t("Home (줄 처음)");
            case KeyEvent.KEYCODE_MOVE_END: return Tr.t("End (줄 끝)");
            case KeyEvent.KEYCODE_FORWARD_DEL: return Tr.t("Delete (오른쪽 글자 지우기)");
            case KeyEvent.KEYCODE_DEL: return "Backspace";
            case KeyEvent.KEYCODE_ENTER: return "Enter";
            case KeyEvent.KEYCODE_INSERT: return "Insert";
            case KeyEvent.KEYCODE_MENU: return Tr.t("메뉴");
            default:
                if (code >= KeyEvent.KEYCODE_F1 && code <= KeyEvent.KEYCODE_F12) return "F" + (code - KeyEvent.KEYCODE_F1 + 1);
                return ToolkitPrefs.keyName(code);
        }
    }

    /** "T", "Space", "Shift + Space", … */
    public static String keyName(int key) {
        int code = key & ~SHIFT;
        String name;
        if (code >= KeyEvent.KEYCODE_A && code <= KeyEvent.KEYCODE_Z) name = String.valueOf((char) ('A' + code - KeyEvent.KEYCODE_A));
        else if (code == KeyEvent.KEYCODE_SPACE) name = "Space";
        else if (code == KeyEvent.KEYCODE_ENTER) name = "Enter";
        else if (code == KeyEvent.KEYCODE_DEL) name = "Del";
        else if (code == KeyEvent.KEYCODE_SYM) name = "Sym";
        else name = ToolkitPrefs.keyName(code);
        return (key & SHIFT) != 0 ? "Shift + " + name : name;
    }

    // ----- defaults -----

    static Map<Integer, String> defaults(int layer) {
        Map<Integer, String> m = new LinkedHashMap<>();
        if (layer == SINGLE) {
            m.put(KeyEvent.KEYCODE_SPACE, SCROLL_PAGE_DOWN);
            m.put(KeyEvent.KEYCODE_SPACE | SHIFT, SCROLL_PAGE_UP);
            m.put(KeyEvent.KEYCODE_T, SCROLL_TOP);
            m.put(KeyEvent.KEYCODE_B, SCROLL_BOTTOM);
        } else {
            // Left-hand keys, for the left thumb while the right one holds Sym.
            m.put(KeyEvent.KEYCODE_Q, pcKey(KeyEvent.KEYCODE_ESCAPE));
            m.put(KeyEvent.KEYCODE_E, pcKey(KeyEvent.KEYCODE_TAB));
            m.put(KeyEvent.KEYCODE_W, pcKey(KeyEvent.KEYCODE_DPAD_UP));
            m.put(KeyEvent.KEYCODE_A, pcKey(KeyEvent.KEYCODE_DPAD_LEFT));
            m.put(KeyEvent.KEYCODE_S, pcKey(KeyEvent.KEYCODE_DPAD_DOWN));
            m.put(KeyEvent.KEYCODE_D, pcKey(KeyEvent.KEYCODE_DPAD_RIGHT));
            m.put(KeyEvent.KEYCODE_R, pcKey(KeyEvent.KEYCODE_PAGE_UP));
            m.put(KeyEvent.KEYCODE_F, pcKey(KeyEvent.KEYCODE_PAGE_DOWN));
            m.put(KeyEvent.KEYCODE_T, pcKey(KeyEvent.KEYCODE_MOVE_HOME));
            m.put(KeyEvent.KEYCODE_G, pcKey(KeyEvent.KEYCODE_MOVE_END));
            m.put(KeyEvent.KEYCODE_X, pcKey(KeyEvent.KEYCODE_FORWARD_DEL));
            m.put(KeyEvent.KEYCODE_V, CLIPBOARD);
        }
        return m;
    }

    // ----- storage -----

    private static SharedPreferences prefs(Context c) {
        return ToolkitPrefs.get(c);
    }

    private static synchronized JSONObject root(Context c) {
        if (cache == null) {
            try {
                cache = new JSONObject(prefs(c).getString(PREF, "{}"));
            } catch (JSONException e) {
                cache = new JSONObject();
            }
        }
        return cache;
    }

    private static synchronized void save(Context c) {
        prefs(c).edit().putString(PREF, root(c).toString()).apply();
    }

    private static String layerName(int layer) {
        return layer == SINGLE ? "single" : "pc";
    }

    /** On for all apps (single keys and the PC layer are on unless switched off). */
    public static boolean enabled(Context c, int layer) {
        return root(c).optBoolean(layerName(layer) + "_on", true);
    }

    public static void setEnabled(Context c, int layer, boolean on) {
        put(root(c), layerName(layer) + "_on", on);
        save(c);
    }

    public static int layerKey(Context c) {
        return root(c).optInt("layer_key", DEFAULT_LAYER_KEY);
    }

    public static void setLayerKey(Context c, int keyCode) {
        put(root(c), "layer_key", keyCode);
        save(c);
    }

    /** The keys of all apps ({@code pkg} null) or of one app (null if it has none of its own). */
    public static Map<Integer, String> map(Context c, String pkg, int layer) {
        JSONObject holder = pkg == null ? root(c) : app(c, pkg, false);
        JSONObject m = holder == null ? null : holder.optJSONObject(layerName(layer));
        if (m == null) return pkg == null ? defaults(layer) : null;
        Map<Integer, String> out = new LinkedHashMap<>();
        for (Iterator<String> it = m.keys(); it.hasNext(); ) {
            String k = it.next();
            try {
                out.put(Integer.parseInt(k), m.getString(k));
            } catch (NumberFormatException | JSONException ignored) {
                // skip a broken entry
            }
        }
        return out;
    }

    /** Saves the keys of all apps or one app; null for an app = use the keys of all apps again. */
    public static void setMap(Context c, String pkg, int layer, Map<Integer, String> keys) {
        JSONObject holder = pkg == null ? root(c) : app(c, pkg, true);
        if (keys == null) {
            holder.remove(layerName(layer));
        } else {
            JSONObject m = new JSONObject();
            for (Map.Entry<Integer, String> e : keys.entrySet()) put(m, String.valueOf(e.getKey()), e.getValue());
            put(holder, layerName(layer), m);
        }
        save(c);
    }

    /** Every key that does {@code from} does {@code to} instead, in all layers and apps; null takes the keys off. */
    public static void replaceAction(Context c, String from, String to) {
        List<String> holders = new ArrayList<>(appsWithSettings(c));
        holders.add(0, null);
        for (String pkg : holders) {
            for (int layer : new int[] {SINGLE, PC}) {
                Map<Integer, String> keys = map(c, pkg, layer);
                if (keys == null || !keys.containsValue(from)) continue;
                if (to == null) keys.values().removeIf(from::equals); else keys.replaceAll((k, a) -> from.equals(a) ? to : a);
                setMap(c, pkg, layer, keys);
            }
        }
    }

    /** The keys that apply in an app: its own if it has them, else those of all apps. */
    public static Map<Integer, String> effectiveMap(Context c, String pkg, int layer) {
        Map<Integer, String> own = pkg == null ? null : map(c, pkg, layer);
        return own != null ? own : map(c, null, layer);
    }

    /** True when the layer works in this app (its own switch if set, else the default for it). */
    public static boolean activeIn(Context c, String pkg, int layer) {
        if (pkg == null) return false;
        JSONObject app = app(c, pkg, false);
        String key = layerName(layer) + "_on";
        if (app != null && app.has(key)) return app.optBoolean(key, true);
        if (!enabled(c, layer)) return false;
        return layer != SINGLE || !offByDefault(c, pkg);
    }

    /** Set (or with null clear) this app's own on/off switch for a layer. */
    public static void setActiveIn(Context c, String pkg, int layer, Boolean on) {
        JSONObject app = app(c, pkg, true);
        if (on == null) app.remove(layerName(layer) + "_on"); else put(app, layerName(layer) + "_on", on);
        save(c);
    }

    /** True when single keys are off in this app unless turned on (home screens, terminals, …). */
    public static boolean offByDefault(Context c, String pkg) {
        for (String p : SINGLE_OFF) if (p.equals(pkg)) return true;
        return homeApps(c).contains(pkg);
    }

    /** Apps that have settings of their own, in the order they were added. */
    public static List<String> appsWithSettings(Context c) {
        JSONObject apps = root(c).optJSONObject("apps");
        List<String> out = new ArrayList<>();
        if (apps != null) for (Iterator<String> it = apps.keys(); it.hasNext(); ) out.add(it.next());
        return out;
    }

    public static void addApp(Context c, String pkg) {
        app(c, pkg, true);
        save(c);
    }

    public static void removeApp(Context c, String pkg) {
        JSONObject apps = root(c).optJSONObject("apps");
        if (apps != null) apps.remove(pkg);
        save(c);
    }

    private static JSONObject app(Context c, String pkg, boolean create) {
        JSONObject root = root(c);
        JSONObject apps = root.optJSONObject("apps");
        if (apps == null) {
            if (!create) return null;
            apps = new JSONObject();
            put(root, "apps", apps);
        }
        JSONObject app = apps.optJSONObject(pkg);
        if (app == null && create) {
            app = new JSONObject();
            put(apps, pkg, app);
        }
        return app;
    }

    private static synchronized Set<String> homeApps(Context c) {
        if (homeApps == null) {
            homeApps = new HashSet<>();
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            for (ResolveInfo r : c.getPackageManager().queryIntentActivities(home, 0)) {
                homeApps.add(r.activityInfo.packageName);
            }
        }
        return homeApps;
    }

    private static void put(JSONObject o, String k, Object v) {
        try {
            o.put(k, v);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Forget the cached copy (tests). */
    static synchronized void reset() {
        cache = null;
        homeApps = null;
    }
}
