package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Launcher settings. */
public final class LauncherPrefs {

    private static final String PREFS = "launcher_settings";

    /** Short press of a letter key runs its shortcut (off: typing starts a search, like the BlackBerry Launcher default). */
    public static final String SHORT_PRESS_SHORTCUTS = "short_press_shortcuts";
    public static final String WEATHER_ENABLED = "weather_enabled";
    /** Draw the weather sky over the wallpaper (off: only rain/snow/etc. effects on top of the wallpaper). */
    public static final String WEATHER_SKY = "weather_sky";
    public static final String USE_LOCATION = "use_location";
    public static final String CITY_NAME = "city_name";
    public static final String CITY_LAT = "city_lat";
    public static final String CITY_LON = "city_lon";
    public static final String GRID_COLUMNS = "grid_columns";

    public static final String DEFAULT_CITY = "서울";
    public static final float DEFAULT_LAT = 37.5665f;
    public static final float DEFAULT_LON = 126.9780f;

    private LauncherPrefs() {
    }

    public static SharedPreferences get(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean shortPressShortcuts(Context c) {
        return get(c).getBoolean(SHORT_PRESS_SHORTCUTS, false);
    }

    public static boolean weatherEnabled(Context c) {
        return get(c).getBoolean(WEATHER_ENABLED, true);
    }

    public static boolean weatherSky(Context c) {
        return get(c).getBoolean(WEATHER_SKY, true);
    }

    public static boolean useLocation(Context c) {
        return get(c).getBoolean(USE_LOCATION, false);
    }

    public static int gridColumns(Context c) {
        return get(c).getInt(GRID_COLUMNS, 5);
    }

    public static String cityName(Context c) {
        return get(c).getString(CITY_NAME, DEFAULT_CITY);
    }

    public static double cityLat(Context c) {
        return get(c).getFloat(CITY_LAT, DEFAULT_LAT);
    }

    public static double cityLon(Context c) {
        return get(c).getFloat(CITY_LON, DEFAULT_LON);
    }
}
