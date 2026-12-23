package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Where things sit on the home screen: pages of grid cells plus the 4-slot dock.
 *
 * <p>A cell index is {@code rowFromBottom * MAX_COLUMNS + column} (counted from just above the
 * dock, so the layout stays put when the screen has room for more or fewer rows). An item is one of:
 * an app ({@code package/class}), a folder ({@code folder:id}), a widget ({@code widget:id:spanX:spanY}),
 * a stack of widgets ({@code stack:id:spanX:spanY}), an app shortcut ({@code shortcut:package/encodedId}) or the
 * built-in clock and weather block ({@code clock:spanX:spanY}). Items larger than one cell are anchored at their
 * bottom-left cell and grow up and to the right.
 */
public final class HomeStore {

    /** Dock slots kept; how many show is a setting (LauncherPrefs.dockCount). */
    public static final int DOCK_SLOTS = 6;
    public static final int MAX_COLUMNS = 16;
    static final String PREFS = "home_layout";
    private static final String KEY_HOME = "home";          // old ordered list (migrated once)
    private static final String KEY_CELLS = "cells";         // page 0 (name kept from before pages existed)
    private static final String KEY_PAGES = "pages";
    private static final String KEY_DOCK = "dock";
    private static final String KEY_LAST_ROWS = "last_rows";
    private static final String KEY_KNOWN = "known_apps";
    private static final String KEY_CLOCK_PLACED = "clock_placed";
    private static final String KEY_INITIALIZED = "initialized";

    private final SharedPreferences prefs;

    public HomeStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isInitialized() { return prefs.getBoolean(KEY_INITIALIZED, false); }
    public void markInitialized() { prefs.edit().putBoolean(KEY_INITIALIZED, true).apply(); }
    public boolean clockPlaced() { return prefs.getBoolean(KEY_CLOCK_PLACED, false); }
    public void markClockPlaced() { prefs.edit().putBoolean(KEY_CLOCK_PLACED, true).apply(); }

    public static int index(int rowFromBottom, int column) { return rowFromBottom * MAX_COLUMNS + column; }
    public static int rowOf(int index) { return index / MAX_COLUMNS; }
    public static int columnOf(int index) { return index % MAX_COLUMNS; }

    // ----- item strings -----

    public static boolean isWidget(String item) { return item.startsWith("widget:"); }
    public static boolean isClock(String item) { return item.startsWith("clock:"); }
    public static boolean isFolder(String item) { return item.startsWith("folder:"); }
    public static boolean isStack(String item) { return item.startsWith("stack:"); }
    /** A widget from a backup that still has to be placed again: {@code lost:spanX:spanY:package/class}. */
    public static boolean isLost(String item) { return item.startsWith("lost:"); }
    public static String lost(String provider, int spanX, int spanY) { return "lost:" + spanX + ":" + spanY + ":" + provider; }
    public static String lostProvider(String item) { return item.split(":", 4)[3]; }
    public static boolean isShortcut(String item) { return item.startsWith("shortcut:"); }
    public static boolean isApp(String item) {
        return !isWidget(item) && !isClock(item) && !isFolder(item) && !isStack(item) && !isShortcut(item) && !isLost(item);
    }

    /** A pinned app shortcut (deep shortcut); the id is URL-encoded so it never clashes with the separators. */
    public static String shortcut(String packageName, String id) {
        try {
            return "shortcut:" + packageName + "/" + java.net.URLEncoder.encode(id, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String shortcutPackage(String item) {
        return item.substring(9, item.indexOf('/'));
    }

    public static String shortcutId(String item) {
        try {
            return java.net.URLDecoder.decode(item.substring(item.indexOf('/') + 1), "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String stack(int id, int spanX, int spanY) { return "stack:" + id + ":" + spanX + ":" + spanY; }
    public static int stackId(String item) { return Integer.parseInt(item.split(":")[1]); }
    public static String folder(int id) { return "folder:" + id; }
    public static int folderId(String item) { return Integer.parseInt(item.substring(7)); }
    public static String widget(int id, int spanX, int spanY) { return "widget:" + id + ":" + spanX + ":" + spanY; }
    public static String clock(int spanX, int spanY) { return "clock:" + spanX + ":" + spanY; }

    public static int widgetId(String item) {
        return Integer.parseInt(item.split(":")[1]);
    }

    public static int spanX(String item) {
        if (isShortcut(item)) return 1;
        String[] p = item.split(":");
        return isWidget(item) || isStack(item) ? Integer.parseInt(p[2]) : isClock(item) || isLost(item) ? Integer.parseInt(p[1]) : 1;
    }

    public static int spanY(String item) {
        if (isShortcut(item)) return 1;
        String[] p = item.split(":");
        return isWidget(item) || isStack(item) ? Integer.parseInt(p[3]) : isClock(item) || isLost(item) ? Integer.parseInt(p[2]) : 1;
    }

    /** Same item with a new size (widgets, stacks and the clock). */
    public static String resized(String item, int spanX, int spanY) {
        if (isWidget(item)) return widget(widgetId(item), spanX, spanY);
        if (isStack(item)) return stack(stackId(item), spanX, spanY);
        if (isClock(item)) return clock(spanX, spanY);
        return item;
    }

    // ----- pages -----

    public int pageCount() {
        return Math.max(1, prefs.getInt(KEY_PAGES, 1));
    }

    public void setPageCount(int count) {
        prefs.edit().putInt(KEY_PAGES, Math.max(1, count)).apply();
    }

    private static String key(int page) {
        return page == 0 ? KEY_CELLS : KEY_CELLS + "_" + page;
    }

    /** Items of one page, index -> item. */
    public TreeMap<Integer, String> cells(int page, int columns) {
        TreeMap<Integer, String> map = new TreeMap<>();
        if (page == 0 && !prefs.contains(KEY_CELLS)) {
            // First run after the update from an ordered list: place it from the bottom-left, row by row.
            List<String> old = split(prefs.getString(KEY_HOME, ""));
            for (int i = 0; i < old.size(); i++) {
                map.put(index(i / columns, i % columns), old.get(i));
            }
            save(0, map);
            return map;
        }
        String raw = prefs.getString(key(page), "");
        if (!raw.isEmpty()) {
            for (String entry : raw.split("\\|")) {
                int eq = entry.indexOf('=');
                if (eq > 0) {
                    try {
                        map.put(Integer.parseInt(entry.substring(0, eq)), entry.substring(eq + 1));
                    } catch (NumberFormatException ignored) {
                        // Skip a broken entry.
                    }
                }
            }
        }
        return map;
    }

    public void save(int page, TreeMap<Integer, String> map) {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<Integer, String> e : map.entrySet()) {
            parts.add(e.getKey() + "=" + e.getValue());
        }
        prefs.edit().putString(key(page), TextUtils.join("|", parts)).apply();
    }

    /** Removes page {@code page} (any page but the only one) and moves the following pages one step left. */
    public void deletePage(int page, int columns) {
        int count = pageCount();
        if (count <= 1 || page < 0 || page >= count) {
            return;
        }
        for (int p = page; p < count - 1; p++) {
            save(p, cells(p + 1, columns));
        }
        prefs.edit().remove(key(count - 1)).apply();
        setPageCount(count - 1);
    }

    /** Where page index {@code page} ends up after page {@code deleted} is removed (the deleted page maps to the one before it). */
    public static int pageAfterDelete(int page, int deleted) {
        if (page > deleted) return page - 1;
        if (page == deleted) return Math.max(0, deleted - 1);
        return page;
    }

    /** Every app component placed on any page, including inside folders (for suggestions). */
    public Set<String> allApps(int columns) {
        Set<String> out = new HashSet<>();
        for (int p = 0; p < pageCount(); p++) {
            for (String item : cells(p, columns).values()) {
                if (isApp(item)) out.add(item);
                if (isFolder(item)) out.addAll(folderApps(folderId(item)));
            }
        }
        return out;
    }

    // ----- folders -----

    private static final String SEP = "\u001f";

    public int newFolder(String name, List<String> apps) {
        int id = prefs.getInt("next_folder", 1);
        prefs.edit().putInt("next_folder", id + 1).apply();
        setFolder(id, name, apps);
        return id;
    }

    public String folderName(int id) {
        String raw = prefs.getString("folder_" + id, "");
        int i = raw.indexOf('\u001f');
        return i < 0 ? raw : raw.substring(0, i);
    }

    public List<String> folderApps(int id) {
        List<String> out = new ArrayList<>(Arrays.asList(prefs.getString("folder_" + id, "").split(SEP, -1)));
        if (!out.isEmpty()) out.remove(0);   // the name
        out.removeIf(String::isEmpty);
        return out;
    }

    public void setFolder(int id, String name, List<String> apps) {
        List<String> parts = new ArrayList<>();
        parts.add(name == null ? "" : name.replace('\u001f', ' '));
        parts.addAll(apps);
        prefs.edit().putString("folder_" + id, TextUtils.join("\u001f", parts)).apply();
    }

    public void deleteFolder(int id) {
        prefs.edit().remove("folder_" + id).apply();
    }

    // ----- widget stacks (swipe up / down to change widget) -----

    public int newStack(List<Integer> widgetIds) {
        int id = prefs.getInt("next_stack", 1);
        prefs.edit().putInt("next_stack", id + 1).apply();
        setStack(id, widgetIds);
        return id;
    }

    public List<Integer> stackWidgets(int id) {
        List<Integer> out = new ArrayList<>();
        for (String s : prefs.getString("stack_" + id, "").split(",")) {
            if (!s.isEmpty()) {
                try {
                    out.add(Integer.parseInt(s));
                } catch (NumberFormatException ignored) {
                    // skip
                }
            }
        }
        return out;
    }

    public void setStack(int id, List<Integer> widgetIds) {
        prefs.edit().putString("stack_" + id, TextUtils.join(",", widgetIds)).apply();
    }

    public void deleteStack(int id) {
        prefs.edit().remove("stack_" + id).apply();
    }

    // ----- placement from outside the home screen (other apps' "add to home screen") -----

    /** Rows the home grid had last time it was laid out (for placing items when it isn't showing). */
    public int lastRows() { return prefs.getInt(KEY_LAST_ROWS, 5); }
    public void setLastRows(int rows) { if (rows != lastRows()) prefs.edit().putInt(KEY_LAST_ROWS, rows).apply(); }

    /** Notes the launcher keeps for itself here: changing them changes nothing on the home screen. */
    static boolean isBookkeeping(String key) { return KEY_LAST_ROWS.equals(key) || KEY_KNOWN.equals(key); }

    /**
     * Puts an item in the first free spot (page {@code preferPage} first, filling from the top-left as
     * people expect for new icons); adds a page when every page is full. Returns {page, anchor}.
     */
    public int[] placeAnywhere(String item, int spanX, int spanY, int rows, int columns, int preferPage) {
        rows = Math.max(rows, spanY);
        List<Integer> order = new ArrayList<>();
        if (preferPage >= 0 && preferPage < pageCount()) order.add(preferPage);
        for (int p = 0; p < pageCount(); p++) if (!order.contains(p)) order.add(p);
        for (int p : order) {
            TreeMap<Integer, String> cells = cells(p, columns);
            int anchor = nearestFree(occupied(cells, -1), index(Math.max(0, rows - spanY), 0), spanX, spanY, rows, columns);
            if (anchor >= 0) {
                cells.put(anchor, item);
                save(p, cells);
                return new int[] {p, anchor};
            }
        }
        int page = pageCount();
        setPageCount(page + 1);
        TreeMap<Integer, String> cells = new TreeMap<>();
        int anchor = index(Math.max(0, rows - spanY), 0);
        cells.put(anchor, item);
        save(page, cells);
        return new int[] {page, anchor};
    }

    // ----- popup widgets (BlackBerry style: swipe up on an app icon) -----

    public int popupWidget(String packageName) {
        return prefs.getInt("popup_" + packageName, -1);
    }

    public void setPopupWidget(String packageName, int widgetId) {
        if (widgetId < 0) prefs.edit().remove("popup_" + packageName).apply();
        else prefs.edit().putInt("popup_" + packageName, widgetId).apply();
    }

    // ----- dock -----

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

    // ----- new-app detection -----

    public Set<String> knownApps() { return new HashSet<>(prefs.getStringSet(KEY_KNOWN, new HashSet<>())); }
    public boolean hasKnownApps() { return prefs.contains(KEY_KNOWN); }
    public void setKnownApps(Set<String> components) { prefs.edit().putStringSet(KEY_KNOWN, new HashSet<>(components)).apply(); }

    private static List<String> split(String value) {
        List<String> out = new ArrayList<>();
        if (value != null && !value.isEmpty()) {
            for (String s : value.split("\\|")) {
                if (!s.isEmpty()) out.add(s);
            }
        }
        return out;
    }

    // ----- occupancy (pure, unit-tested) -----

    /** Cells covered by the items of a page, except the item anchored at {@code ignoreIndex}. */
    public static Set<Integer> occupied(Map<Integer, String> cells, int ignoreIndex) {
        Set<Integer> out = new HashSet<>();
        for (Map.Entry<Integer, String> e : cells.entrySet()) {
            if (e.getKey() == ignoreIndex) continue;
            int r0 = rowOf(e.getKey()), c0 = columnOf(e.getKey());
            for (int r = 0; r < spanY(e.getValue()); r++) {
                for (int c = 0; c < spanX(e.getValue()); c++) {
                    out.add(index(r0 + r, c0 + c));
                }
            }
        }
        return out;
    }

    /** Anchor of the item covering {@code cell} (an item may span several cells), or -1. */
    public static int anchorCovering(Map<Integer, String> cells, int cell) {
        int row = rowOf(cell), col = columnOf(cell);
        for (Map.Entry<Integer, String> e : cells.entrySet()) {
            int r0 = rowOf(e.getKey()), c0 = columnOf(e.getKey());
            if (row >= r0 && row < r0 + spanY(e.getValue()) && col >= c0 && col < c0 + spanX(e.getValue())) {
                return e.getKey();
            }
        }
        return -1;
    }

    /** True when an item of the given span fits with its anchor at {@code anchor}. */
    public static boolean fits(Set<Integer> occupied, int anchor, int spanX, int spanY, int rows, int columns) {
        int r0 = rowOf(anchor), c0 = columnOf(anchor);
        if (r0 < 0 || c0 < 0 || r0 + spanY > rows || c0 + spanX > columns) {
            return false;
        }
        for (int r = 0; r < spanY; r++) {
            for (int c = 0; c < spanX; c++) {
                if (occupied.contains(index(r0 + r, c0 + c))) return false;
            }
        }
        return true;
    }

    /** Free anchor closest to {@code target} for an item of the given span, or -1. */
    public static int nearestFree(Set<Integer> occupied, int target, int spanX, int spanY, int rows, int columns) {
        int tr = rowOf(target), tc = columnOf(target);
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                int idx = index(r, c);
                if (!fits(occupied, idx, spanX, spanY, rows, columns)) continue;
                float d = (r - tr) * (r - tr) * 1.2f + (c - tc) * (c - tc);
                if (d < bestD) {
                    bestD = d;
                    best = idx;
                }
            }
        }
        return best;
    }
}
