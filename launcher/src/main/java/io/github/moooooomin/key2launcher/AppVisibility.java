package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** Hidden apps (not shown in the drawer or search) and protected apps (unlock to open), as in Trebuchet. */
public final class AppVisibility {

    public static final int NORMAL = 0, HIDDEN = 1, PROTECTED = 2;
    private static final String PREFS = "app_visibility";
    private static final String KEY_HIDDEN = "hidden";
    private static final String KEY_PROTECTED = "protected";
    private final SharedPreferences prefs;

    public AppVisibility(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isHidden(String component) {
        return prefs.getStringSet(KEY_HIDDEN, new HashSet<>()).contains(component);
    }

    public boolean isProtected(String component) {
        return prefs.getStringSet(KEY_PROTECTED, new HashSet<>()).contains(component);
    }

    public int state(String component) {
        return isHidden(component) ? HIDDEN : isProtected(component) ? PROTECTED : NORMAL;
    }

    public void setState(String component, int state) {
        Set<String> hidden = new HashSet<>(prefs.getStringSet(KEY_HIDDEN, new HashSet<>()));
        Set<String> prot = new HashSet<>(prefs.getStringSet(KEY_PROTECTED, new HashSet<>()));
        hidden.remove(component);
        prot.remove(component);
        if (state == HIDDEN) hidden.add(component);
        if (state == PROTECTED) prot.add(component);
        prefs.edit().putStringSet(KEY_HIDDEN, hidden).putStringSet(KEY_PROTECTED, prot).apply();
    }

    public int hiddenCount() {
        return prefs.getStringSet(KEY_HIDDEN, new HashSet<>()).size();
    }

    public int protectedCount() {
        return prefs.getStringSet(KEY_PROTECTED, new HashSet<>()).size();
    }
}
