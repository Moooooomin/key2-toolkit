package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Names and icons changed by hand (Nova's "편집"): per app, a label and an icon taken from an icon
 * pack ({@code pack:package/drawable}) or from another app ({@code app:package/class}).
 */
final class AppOverrides {

    static final String PREFS = "app_overrides";
    private final SharedPreferences prefs;

    AppOverrides(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    String label(String component) {
        return prefs.getString("label_" + component, null);
    }

    void setLabel(String component, String label) {
        if (label == null || label.trim().isEmpty()) prefs.edit().remove("label_" + component).apply();
        else prefs.edit().putString("label_" + component, label.trim()).apply();
    }

    String icon(String component) {
        return prefs.getString("icon_" + component, null);
    }

    void setIcon(String component, String spec) {
        if (spec == null) prefs.edit().remove("icon_" + component).apply();
        else prefs.edit().putString("icon_" + component, spec).apply();
    }

    void clear(String component) {
        prefs.edit().remove("label_" + component).remove("icon_" + component).apply();
    }
}
