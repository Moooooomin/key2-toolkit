package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Which apps sit on the home grid and in the dock (stored as flattened component names). */
public final class HomeStore {

    public static final int DOCK_SLOTS = 4;
    private static final String PREFS = "home_layout";
    private static final String KEY_HOME = "home";
    private static final String KEY_DOCK = "dock";
    private static final String KEY_INITIALIZED = "initialized";

    private final SharedPreferences prefs;

    public HomeStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isInitialized() {
        return prefs.getBoolean(KEY_INITIALIZED, false);
    }

    public void markInitialized() {
        prefs.edit().putBoolean(KEY_INITIALIZED, true).apply();
    }

    public List<String> home() {
        return split(prefs.getString(KEY_HOME, ""));
    }

    public void setHome(List<String> components) {
        prefs.edit().putString(KEY_HOME, TextUtils.join("|", components)).apply();
    }

    public void addToHome(String component) {
        List<String> list = home();
        if (!list.contains(component)) {
            list.add(component);
            setHome(list);
        }
    }

    public void removeFromHome(String component) {
        List<String> list = home();
        if (list.remove(component)) {
            setHome(list);
        }
    }

    /** Always {@link #DOCK_SLOTS} entries; empty slots are "". */
    public List<String> dock() {
        List<String> list = new ArrayList<>(Arrays.asList(prefs.getString(KEY_DOCK, "").split("\\|", -1)));
        while (list.size() < DOCK_SLOTS) {
            list.add("");
        }
        return new ArrayList<>(list.subList(0, DOCK_SLOTS));
    }

    public void setDockSlot(int slot, String component) {
        List<String> list = dock();
        list.set(slot, component == null ? "" : component);
        prefs.edit().putString(KEY_DOCK, TextUtils.join("|", list)).apply();
    }

    private static List<String> split(String value) {
        List<String> out = new ArrayList<>();
        if (value != null && !value.isEmpty()) {
            for (String s : value.split("\\|")) {
                if (!s.isEmpty()) {
                    out.add(s);
                }
            }
        }
        return out;
    }
}
