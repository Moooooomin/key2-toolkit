package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** How often each app was opened from the launcher, for "frequently used" and shortcut suggestions. */
public final class UsageStore {

    private static final String PREFS = "app_usage";
    private final SharedPreferences prefs;

    public UsageStore(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Counts a launch. Older launches slowly count less, so today's habits win over last month's. */
    public void recordLaunch(String component) {
        long now = System.currentTimeMillis();
        float score = decayed(prefs.getString(component, null), now) + 1f;
        prefs.edit().putString(component, score + ":" + now).apply();
    }

    private static float decayed(String value, long now) {
        if (value == null) {
            return 0f;
        }
        int colon = value.indexOf(':');
        try {
            float score = Float.parseFloat(value.substring(0, colon));
            long at = Long.parseLong(value.substring(colon + 1));
            double weeks = Math.max(0, now - at) / (7.0 * 24 * 3600 * 1000);
            return (float) (score * Math.pow(0.5, weeks));   // half-life of one week
        } catch (RuntimeException e) {
            return 0f;
        }
    }

    /** Components ordered by use, most used first (only apps opened at least once). */
    public List<String> top(int max) {
        long now = System.currentTimeMillis();
        List<Object[]> rows = new ArrayList<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            float s = decayed(String.valueOf(e.getValue()), now);
            if (s > 0.05f) {
                rows.add(new Object[] {e.getKey(), s});
            }
        }
        Collections.sort(rows, (a, b) -> Float.compare((float) b[1], (float) a[1]));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < rows.size() && out.size() < max; i++) {
            out.add((String) rows.get(i)[0]);
        }
        return out;
    }
}
