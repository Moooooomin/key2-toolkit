package io.github.moooooomin.key2launcher;

import android.content.Context;
import android.content.SharedPreferences;
import io.github.moooooomin.key2.common.Tr;

/** Launcher settings. */
public final class LauncherPrefs {

    static final String PREFS = "launcher_settings";

    // Keyboard
    /** Short press of a letter key runs its shortcut (off: typing starts a search, like the BlackBerry Launcher default). */
    public static final String SHORT_PRESS_SHORTCUTS = "short_press_shortcuts";

    // Weather
    public static final String WEATHER_ENABLED = "weather_enabled";
    /** Old on/off setting (off = effects only); read once to pick the initial {@link #WEATHER_MODE}. */
    public static final String WEATHER_SKY = "weather_sky";
    /** 0 effects over the wallpaper, 1 weather sky, 2 sky for a moment then the wallpaper (WeatherSceneView.MODE_*). */
    public static final String WEATHER_MODE = "weather_mode";
    /** Weather shader resolution: 0 low, 1 normal, 2 high. */
    public static final String WEATHER_QUALITY = "weather_quality";
    public static final String USE_LOCATION = "use_location";
    public static final String CITY_NAME = "city_name";
    public static final String CITY_LAT = "city_lat";
    public static final String CITY_LON = "city_lon";

    // Home screen (several follow LineageOS Trebuchet's settings)
    public static final String GRID_COLUMNS = "grid_columns";
    /** 0 small, 1 normal, 2 large. */
    public static final String ICON_SIZE = "icon_size";
    public static final String LABELS_HOME = "labels_home";
    /** Icons can't be added, moved or removed on the home screen. */
    public static final String LOCK_LAYOUT = "lock_layout";
    /** Newly installed apps get an icon on the home screen. */
    public static final String AUTO_ADD_NEW = "auto_add_new";
    public static final String ALLOW_ROTATION = "allow_rotation";

    // Search bar on the home screen
    /** 0 bottom, 1 top (above everything, so above the clock block), 2 hidden. */
    public static final String SEARCH_POSITION = "search_position";
    /** 0 small, 1 normal, 2 large. */
    public static final String SEARCH_SIZE = "search_size";
    /** 0 solid, 1 translucent, 2 clear (outline only). */
    public static final String SEARCH_STYLE = "search_style";

    // App drawer
    public static final String LABELS_DRAWER = "labels_drawer";
    /** Put the cursor in the search bar whenever the drawer opens. */
    public static final String DRAWER_SEARCH_FOCUS = "drawer_search_focus";

    /** The drawer's search also finds contacts (needs the permission). */
    public static final String SEARCH_CONTACTS = "search_contacts";
    /** Charging clock: darker late at night, and the next calendar event (its title shows on the locked phone). */
    public static final String CHARGE_DIM = "charge_dim", CHARGE_EVENT = "charge_event";

    // Theme
    /** 0 wallpaper (Material You), 1.. fixed seed colors (see {@link #SEED_COLORS}). */
    public static final String THEME_COLOR = "theme_color";
    /** 0 follow system, 1 light, 2 dark (drawer, menus, settings). */
    public static final String THEME_NIGHT = "theme_night";
    /** Monochrome icons tinted with the theme colors (apps that provide one). */
    public static final String THEMED_ICONS = "themed_icons";

    /** Swipe right on the first page opens the Google app (its feed), like Trebuchet's "Show Google app". */
    public static final String GOOGLE_FEED = "google_feed";
    /** Notification dots on app icons (needs notification access). */
    public static final String NOTIFICATION_DOTS = "notification_dots";
    /** In the "brief" weather mode, keep rain/snow effects over the wallpaper after the sky fades. */
    public static final String BRIEF_KEEP_EFFECTS = "brief_keep_effects";
    /** "Frequently used" row at the top of the drawer. */
    public static final String DRAWER_FREQUENT = "drawer_frequent";
    /** Letter headers (ㄱ, ㄴ, … A, B, …) between groups of apps in the drawer. */
    public static final String DRAWER_SECTIONS = "drawer_sections";
    /** Clock block: 0 small, 1 normal, 2 large clock. */
    public static final String CLOCK_SIZE = "clock_size";
    public static final String CLOCK_DATE = "clock_date";
    public static final String CLOCK_WEATHER = "clock_weather";

    /** Icon pack package name ("" = the apps' own icons). */
    public static final String ICON_PACK = "icon_pack";
    /** BlackBerry-style popup widgets: swipe up on an app icon to see its widget. */
    public static final String POPUP_WIDGETS = "popup_widgets";

    /** Air quality: hazy sky when the air is bad, and "미세먼지 나쁨" under the clock. */
    public static final String WEATHER_AIR = "weather_air";
    /** Rain on the glass: a windscreen wiper sweeps it when the weather is shown. */
    public static final String WEATHER_WIPER = "weather_wiper";
    /** Snow: a breath mists the glass and a fingertip draws a little face in it. */
    public static final String WEATHER_BREATH = "weather_breath";
    /** Spring: cherry blossom petals drift across the screen in the blossom season, on dry days. */
    public static final String WEATHER_PETALS = "weather_petals";
    /** Clock block: next alarm and next calendar event under the weather line (At a Glance). */
    public static final String CLOCK_ALARM = "clock_alarm";
    public static final String CLOCK_EVENT = "clock_event";
    /** Once a day, look for a newer release on GitHub and say so under the clock. */
    public static final String UPDATE_CHECK = "update_check";
    /** The wallpaper moves along when the pages are swiped. */
    public static final String WALLPAPER_SCROLL = "wallpaper_scroll";
    /** Home gestures: HomeActions codes. */
    public static final String GESTURE_DOUBLE_TAP = "gesture_double_tap";
    public static final String GESTURE_SWIPE_DOWN = "gesture_swipe_down";
    public static final String GESTURE_SWIPE_UP = "gesture_swipe_up";
    /** IconShapes code; rows of the home grid (0 = as many as fit); dock slots (0 = no dock); label size 0..2. */
    public static final String ICON_SHAPE = "icon_shape";
    public static final String GRID_ROWS = "grid_rows";
    public static final String DOCK_COUNT = "dock_count";
    public static final String LABEL_SIZE = "label_size";
    /** Notification badges: 0 dot, 1 number. */
    public static final String DOT_STYLE = "dot_style";
    /** BlackBerry-style productivity tab on the right edge. */
    public static final String PRODUCTIVITY = "productivity_tab";
    /** Home page that Home and Back return to (set in edit mode). */
    public static final String DEFAULT_PAGE = "default_page";

    public static final String ONBOARDING_DONE = "onboarding_done";
    public static final String SETUP_DONE = "setup_done";
    /** The last "new features" guide shown (OnboardingActivity.NEWS). */
    public static final String NEWS_SEEN = "news_seen";

    /** Seed colors for the fixed color themes, index = THEME_COLOR - 1. */
    public static final int[] SEED_COLORS = {0xFF3A6EA5, 0xFF2E7D5B, 0xFF6B4FA0, 0xFFC0622B, 0xFFB0456A, 0xFF5F6B73};
    public static final String[] SEED_NAMES = {Tr.t("파랑"), Tr.t("초록"), Tr.t("보라"), Tr.t("주황"), Tr.t("분홍"), Tr.t("회색")};

    public static final String DEFAULT_CITY = Tr.t("서울");
    public static final float DEFAULT_LAT = 37.5665f;
    public static final float DEFAULT_LON = 126.9780f;

    private LauncherPrefs() {
    }

    public static SharedPreferences get(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static boolean bool(Context c, String key, boolean def) {
        return get(c).getBoolean(key, def);
    }

    private static int integer(Context c, String key, int def) {
        return get(c).getInt(key, def);
    }

    public static boolean shortPressShortcuts(Context c) { return bool(c, SHORT_PRESS_SHORTCUTS, false); }
    public static boolean weatherEnabled(Context c) { return bool(c, WEATHER_ENABLED, true); }
    public static boolean useLocation(Context c) { return bool(c, USE_LOCATION, false); }
    public static int weatherQuality(Context c) { return integer(c, WEATHER_QUALITY, 1); }
    public static int gridColumns(Context c) { return integer(c, GRID_COLUMNS, 5); }
    public static int iconSize(Context c) { return integer(c, ICON_SIZE, 1); }
    public static boolean labelsHome(Context c) { return bool(c, LABELS_HOME, true); }
    public static boolean labelsDrawer(Context c) { return bool(c, LABELS_DRAWER, true); }
    public static boolean lockLayout(Context c) { return bool(c, LOCK_LAYOUT, false); }
    public static boolean autoAddNew(Context c) { return bool(c, AUTO_ADD_NEW, true); }
    public static boolean allowRotation(Context c) { return bool(c, ALLOW_ROTATION, false); }
    public static int searchPosition(Context c) { return integer(c, SEARCH_POSITION, 0); }
    public static int searchSize(Context c) { return integer(c, SEARCH_SIZE, 1); }
    public static int searchStyle(Context c) { return integer(c, SEARCH_STYLE, 0); }
    public static boolean drawerSearchFocus(Context c) { return bool(c, DRAWER_SEARCH_FOCUS, false); }
    public static boolean searchContacts(Context c) { return bool(c, SEARCH_CONTACTS, false); }
    public static boolean chargeDim(Context c) { return bool(c, CHARGE_DIM, true); }
    public static boolean chargeEvent(Context c) { return bool(c, CHARGE_EVENT, false); }
    public static int themeColor(Context c) { return integer(c, THEME_COLOR, 0); }
    public static int themeNight(Context c) { return integer(c, THEME_NIGHT, 0); }
    public static boolean themedIcons(Context c) { return bool(c, THEMED_ICONS, false); }
    public static boolean onboardingDone(Context c) { return bool(c, ONBOARDING_DONE, false); }
    public static boolean setupDone(Context c) { return bool(c, SETUP_DONE, false); }
    public static String iconPack(Context c) { return get(c).getString(ICON_PACK, ""); }
    public static boolean popupWidgets(Context c) { return bool(c, POPUP_WIDGETS, true); }
    public static boolean googleFeed(Context c) { return bool(c, GOOGLE_FEED, false); }
    public static boolean notificationDots(Context c) { return bool(c, NOTIFICATION_DOTS, false); }
    public static boolean briefKeepEffects(Context c) { return bool(c, BRIEF_KEEP_EFFECTS, false); }
    public static boolean drawerFrequent(Context c) { return bool(c, DRAWER_FREQUENT, true); }
    public static boolean drawerSections(Context c) { return bool(c, DRAWER_SECTIONS, true); }
    public static int clockSize(Context c) { return integer(c, CLOCK_SIZE, 1); }
    public static boolean clockDate(Context c) { return bool(c, CLOCK_DATE, true); }
    public static boolean clockWeather(Context c) { return bool(c, CLOCK_WEATHER, true); }
    public static int defaultPage(Context c) { return integer(c, DEFAULT_PAGE, 0); }
    public static boolean weatherWiper(Context c) { return bool(c, WEATHER_WIPER, true); }
    public static boolean weatherBreath(Context c) { return bool(c, WEATHER_BREATH, true); }
    public static boolean weatherPetals(Context c) { return bool(c, WEATHER_PETALS, true); }
    public static boolean weatherAir(Context c) { return bool(c, WEATHER_AIR, true); }
    public static boolean clockAlarm(Context c) { return bool(c, CLOCK_ALARM, true); }
    public static boolean clockEvent(Context c) { return bool(c, CLOCK_EVENT, false); }
    public static boolean updateCheck(Context c) { return bool(c, UPDATE_CHECK, true); }
    public static boolean wallpaperScroll(Context c) { return bool(c, WALLPAPER_SCROLL, true); }
    public static int gestureDoubleTap(Context c) { return integer(c, GESTURE_DOUBLE_TAP, HomeActions.NONE); }
    public static int gestureSwipeDown(Context c) { return integer(c, GESTURE_SWIPE_DOWN, HomeActions.NOTIFICATIONS); }
    public static int gestureSwipeUp(Context c) { return integer(c, GESTURE_SWIPE_UP, HomeActions.DRAWER); }
    public static int iconShape(Context c) { return integer(c, ICON_SHAPE, IconShapes.SYSTEM); }
    public static int gridRows(Context c) { return integer(c, GRID_ROWS, 0); }
    public static int dockCount(Context c) { return Math.max(0, Math.min(HomeStore.DOCK_SLOTS, integer(c, DOCK_COUNT, 4))); }
    public static int labelSize(Context c) { return integer(c, LABEL_SIZE, 1); }
    public static boolean dotNumbers(Context c) { return integer(c, DOT_STYLE, 0) == 1; }
    public static boolean productivityTab(Context c) { return bool(c, PRODUCTIVITY, true); }

    /** Label text size in sp for the label size setting. */
    public static float labelSp(Context c) {
        switch (labelSize(c)) {
            case 0: return 11f;
            case 2: return 13.5f;
            default: return 12f;
        }
    }

    public static int weatherMode(Context c) {
        SharedPreferences p = get(c);
        return p.contains(WEATHER_MODE) ? p.getInt(WEATHER_MODE, 1) : (p.getBoolean(WEATHER_SKY, true) ? 1 : 0);
    }

    /** Shader resolution as a fraction of the screen for the quality setting. */
    public static float weatherQualityScale(Context c) {
        // Measured on the KEY2 (Adreno 512): a rainy sky runs ~27 fps at 0.35 and drops to ~10 fps at
        // 0.5, so the choices stay low; the picture is scaled up smoothly.
        switch (weatherQuality(c)) {
            case 0: return 0.3f;
            case 2: return 0.45f;
            default: return 0.35f;
        }
    }

    /** Icon size multiplier for the icon size setting. */
    public static float iconScale(Context c) {
        switch (iconSize(c)) {
            case 0: return 0.85f;
            case 2: return 1.15f;
            default: return 1f;
        }
    }

    public static String cityName(Context c) { return get(c).getString(CITY_NAME, DEFAULT_CITY); }
    public static double cityLat(Context c) { return get(c).getFloat(CITY_LAT, DEFAULT_LAT); }
    public static double cityLon(Context c) { return get(c).getFloat(CITY_LON, DEFAULT_LON); }
}
