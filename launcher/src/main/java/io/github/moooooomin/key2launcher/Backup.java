package io.github.moooooomin.key2launcher;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import io.github.moooooomin.key2.common.Tr;

/**
 * Home screen and settings to a JSON file and back: pages, dock, folders, letter shortcuts, hidden
 * apps, app names / icons, to-dos and all settings. Widgets can't move between installs (their ids
 * belong to this one): the file says which they were, and restoring leaves a box of the same size in
 * their place that puts the widget back when it is tapped.
 */
final class Backup {

    static final String[] FILES = {"launcher_settings", "home_layout", "app_visibility", "letter_shortcuts",
            "app_overrides", "productivity"};

    private Backup() {
    }

    static JSONObject export(Context context) throws JSONException {
        JSONObject files = new JSONObject();
        for (String name : FILES) {
            JSONObject file = new JSONObject();
            for (Map.Entry<String, ?> e : context.getSharedPreferences(name, Context.MODE_PRIVATE).getAll().entrySet()) {
                Object v = e.getValue();
                JSONObject entry = new JSONObject();
                if (v instanceof Boolean) entry.put("t", "b");
                else if (v instanceof Integer) entry.put("t", "i");
                else if (v instanceof Long) entry.put("t", "l");
                else if (v instanceof Float) entry.put("t", "f");
                else if (v instanceof String) entry.put("t", "s");
                else if (v instanceof Set) entry.put("t", "set");
                else continue;
                if (v instanceof Set) {
                    JSONArray array = new JSONArray();
                    for (Object o : (Set<?>) v) array.put(String.valueOf(o));
                    entry.put("v", array);
                } else if (v instanceof Float) {
                    entry.put("v", ((Float) v).doubleValue());
                } else {
                    entry.put("v", v);
                }
                file.put(e.getKey(), entry);
            }
            files.put(name, file);
        }
        JSONObject root = new JSONObject();
        root.put("app", "KEY2 Launcher");
        root.put("version", 1);
        root.put("files", files);
        root.put("widgets", widgets(context));
        return root;
    }

    /** Which widget each id (and each stack's first one) on the home screen is: {"9": "pkg/cls", "stack3": "pkg/cls"}. */
    private static JSONObject widgets(Context context) throws JSONException {
        JSONObject out = new JSONObject();
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        HomeStore store = new HomeStore(context);
        for (int page = 0; page < store.pageCount(); page++) {
            for (String item : store.cells(page, LauncherPrefs.gridColumns(context)).values()) {
                if (HomeStore.isWidget(item)) {
                    AppWidgetProviderInfo info = manager.getAppWidgetInfo(HomeStore.widgetId(item));
                    if (info != null) out.put(String.valueOf(HomeStore.widgetId(item)), info.provider.flattenToString());
                } else if (HomeStore.isStack(item)) {
                    for (int id : store.stackWidgets(HomeStore.stackId(item))) {
                        AppWidgetProviderInfo info = manager.getAppWidgetInfo(id);
                        if (info == null) continue;
                        out.put("stack" + HomeStore.stackId(item), info.provider.flattenToString());
                        break;
                    }
                }
            }
        }
        return out;
    }

    /** Replaces the saved layout and settings with the backup's. Returns how many widgets have to be placed again. */
    static int restore(Context context, JSONObject root) throws JSONException {
        if (!"KEY2 Launcher".equals(root.optString("app"))) {
            throw new JSONException(Tr.t("KEY2 런처 백업 파일이 아닙니다"));
        }
        JSONObject files = root.getJSONObject("files");
        JSONObject widgets = root.optJSONObject("widgets");   // (not in files from before 0.8.0)
        int dropped = 0;
        for (String name : FILES) {
            JSONObject file = files.optJSONObject(name);
            if (file == null) continue;
            SharedPreferences.Editor e = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear();
            Iterator<String> keys = file.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject entry = file.getJSONObject(key);
                if (name.equals("home_layout") && (key.startsWith("popup_") || key.startsWith("stack_"))) continue;
                switch (entry.getString("t")) {
                    case "b": e.putBoolean(key, entry.getBoolean("v")); break;
                    case "i": e.putInt(key, entry.getInt("v")); break;
                    case "l": e.putLong(key, entry.getLong("v")); break;
                    case "f": e.putFloat(key, (float) entry.getDouble("v")); break;
                    case "set": {
                        Set<String> set = new HashSet<>();
                        JSONArray array = entry.getJSONArray("v");
                        for (int i = 0; i < array.length(); i++) set.add(array.getString(i));
                        e.putStringSet(key, set);
                        break;
                    }
                    default: {
                        String value = entry.getString("v");
                        if (name.equals("home_layout") && key.startsWith("cells")) {
                            for (String cell : value.split("\\|")) {
                                String item = cell.substring(cell.indexOf('=') + 1);
                                if (HomeStore.isWidget(item) || HomeStore.isStack(item)) dropped++;
                            }
                            value = withoutWidgets(value, widgets);
                        }
                        e.putString(key, value);
                    }
                }
            }
            if (name.equals(LauncherPrefs.PREFS)) {   // the backup may be from before the guide shown last
                e.putInt(LauncherPrefs.NEWS_SEEN, LauncherPrefs.get(context).getInt(LauncherPrefs.NEWS_SEEN, 0));
            }
            e.commit();
        }
        return dropped;
    }

    /** A page's "index=item|…" list with boxes to place them again instead of widgets and stacks (left out if unknown). */
    static String withoutWidgets(String cells, JSONObject widgets) {
        StringBuilder out = new StringBuilder();
        for (String entry : cells.split("\\|")) {
            int eq = entry.indexOf('=');
            if (eq < 0) continue;
            String item = entry.substring(eq + 1);
            if (HomeStore.isWidget(item) || HomeStore.isStack(item)) {
                String key = HomeStore.isWidget(item) ? String.valueOf(HomeStore.widgetId(item)) : "stack" + HomeStore.stackId(item);
                String provider = widgets == null ? "" : widgets.optString(key);
                if (provider.isEmpty()) continue;
                entry = entry.substring(0, eq + 1) + HomeStore.lost(provider, HomeStore.spanX(item), HomeStore.spanY(item));
            }
            if (out.length() > 0) out.append('|');
            out.append(entry);
        }
        return out.toString();
    }
}
