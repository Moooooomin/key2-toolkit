package io.github.moooooomin.key2launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2launcher.weather.WeatherController;
import io.github.moooooomin.key2launcher.weather.WeatherSceneView;
import io.github.moooooomin.key2launcher.weather.WeatherState;

import java.util.ArrayList;
import java.util.List;

/**
 * The home screen: weather scene + clock at the top, home grid, dock with the app drawer button.
 *
 * <p>Physical keyboard (BlackBerry Launcher style): a long press on a letter runs its long-press
 * shortcut; a short press runs its short-press shortcut when enabled, otherwise it opens the
 * drawer and starts searching with that letter (초성 search works too).
 */
public class LauncherActivity extends Activity
        implements AppRepository.Listener, AppDrawerView.Callbacks, WeatherController.Listener {

    private static final String BREEZY_WEATHER = "org.breezyweather";

    private AppRepository repository;
    private HomeStore homeStore;
    private LetterShortcuts shortcuts;
    private WeatherController weather;

    private WeatherSceneView sceneView;
    private LinearLayout content;
    private TextView weatherLine;
    private GridView homeGrid;
    private AppGridAdapter homeAdapter;
    private TextView emptyHint;
    private LinearLayout dock;
    private AppDrawerView drawer;
    private GestureDetector gestures;

    private int trackingKey = -1;
    private boolean longPressHandled;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);

        repository = new AppRepository(this);
        homeStore = new HomeStore(this);
        shortcuts = new LetterShortcuts(this);
        weather = new WeatherController(this);
        weather.setListener(this);

        buildViews();
        if (!homeStore.isInitialized()) {
            setDefaultDock();
            homeStore.markInitialized();
        }
        bindHome();
        bindDock();
        repository.setListener(this);

        WeatherState cached = weather.cached();
        if (cached != null) {
            onWeather(cached);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applySettings();
        if (LauncherPrefs.weatherEnabled(this)) {
            weather.refreshIfStale();
            if (!drawer.isOpen()) {
                sceneView.playIntro();
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Home pressed while already on the home screen.
        drawer.close();
    }

    @Override
    protected void onDestroy() {
        repository.setListener(null);
        weather.setListener(null);
        super.onDestroy();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (drawer.isOpen()) {
            drawer.close();
        }
        // The home screen never finishes on Back.
    }

    // ----- Views -----

    private void buildViews() {
        FrameLayout root = new FrameLayout(this);

        sceneView = new WeatherSceneView(this);
        root.addView(sceneView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout clockBox = new LinearLayout(this);
        clockBox.setOrientation(LinearLayout.VERTICAL);
        clockBox.setGravity(Gravity.CENTER_HORIZONTAL);
        clockBox.setPadding(dp(16), dp(20), dp(16), dp(8));
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("HH:mm");
        styleText(clock, 64);
        clock.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        clockBox.addView(clock);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("M월 d일 EEEE");
        date.setFormat24Hour("M월 d일 EEEE");
        styleText(date, 16);
        clockBox.addView(date);
        weatherLine = new TextView(this);
        styleText(weatherLine, 15);
        weatherLine.setPadding(0, dp(6), 0, 0);
        clockBox.addView(weatherLine);
        clockBox.setOnClickListener(v -> openWeatherApp());
        content.addView(clockBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout gridBox = new FrameLayout(this);
        homeGrid = new GridView(this);
        homeGrid.setNumColumns(LauncherPrefs.gridColumns(this));
        homeGrid.setVerticalSpacing(dp(10));
        homeGrid.setPadding(dp(8), dp(8), dp(8), dp(8));
        homeGrid.setClipToPadding(false);
        homeAdapter = new AppGridAdapter(this, repository);
        homeGrid.setAdapter(homeAdapter);
        homeGrid.setOnItemClickListener((parent, view, position, id) -> repository.launch(homeAdapter.getItem(position), view));
        homeGrid.setOnItemLongClickListener((parent, view, position, id) -> {
            showHomeItemMenu(homeAdapter.getItem(position), view);
            return true;
        });
        gridBox.addView(homeGrid, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.BOTTOM));
        emptyHint = new TextView(this);
        emptyHint.setText(R.string.home_empty_hint);
        styleText(emptyHint, 14);
        emptyHint.setGravity(Gravity.CENTER);
        emptyHint.setPadding(dp(32), 0, dp(32), 0);
        gridBox.addView(emptyHint, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        content.addView(gridBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(dp(8), dp(8), dp(8), dp(12));
        content.addView(dock, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        drawer = new AppDrawerView(this, repository, LauncherPrefs.gridColumns(this));
        drawer.setCallbacks(this);
        root.addView(drawer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            content.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            drawer.setPadding(dp(12) + bars.left, dp(12) + bars.top, dp(12) + bars.right, bars.bottom);
            return insets;
        });

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (drawer.isOpen() || Math.abs(vy) < Math.abs(vx) * 1.5f) {
                    return false;
                }
                if (vy < -dp(900)) {
                    drawer.open("");
                    return true;
                }
                if (vy > dp(900)) {
                    expandNotifications();
                    return true;
                }
                return false;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (!drawer.isOpen() && isEmptySpot(e)) {
                    showHomeMenu();
                }
            }
        });
        setContentView(root);
    }

    private void styleText(TextView view, int sp) {
        view.setTextColor(Color.WHITE);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setShadowLayer(dp(4), 0, dp(1), 0x99000000);
        view.setGravity(Gravity.CENTER_HORIZONTAL);
    }

    private void applySettings() {
        int columns = LauncherPrefs.gridColumns(this);
        homeGrid.setNumColumns(columns);
        boolean weatherOn = LauncherPrefs.weatherEnabled(this);
        sceneView.setVisibility(weatherOn ? View.VISIBLE : View.GONE);
        weatherLine.setVisibility(weatherOn ? View.VISIBLE : View.GONE);
        sceneView.setDrawSky(LauncherPrefs.weatherSky(this));
    }

    // ----- Home and dock -----

    private void setDefaultDock() {
        int slot = 0;
        for (Intent intent : AppRepository.defaultDockIntents()) {
            AppRepository.App app = repository.defaultFor(intent);
            if (app != null && slot < HomeStore.DOCK_SLOTS) {
                homeStore.setDockSlot(slot++, app.component.flattenToString());
            }
        }
    }

    private void bindHome() {
        List<AppRepository.App> apps = new ArrayList<>();
        for (String c : homeStore.home()) {
            AppRepository.App app = repository.find(c);
            if (app != null) {
                apps.add(app);
            }
        }
        homeAdapter.setItems(apps);
        emptyHint.setVisibility(apps.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void bindDock() {
        dock.removeAllViews();
        List<String> slots = homeStore.dock();
        for (int i = 0; i < slots.size(); i++) {
            if (i == 2) {
                dock.addView(dockButton(null, -1));
            }
            dock.addView(dockButton(repository.find(slots.get(i)), i));
        }
    }

    /** {@code slot} -1 is the drawer button. */
    private View dockButton(AppRepository.App app, int slot) {
        ImageView icon = new ImageView(this);
        int size = dp(52);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, size, 1f);
        icon.setLayoutParams(lp);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (slot < 0) {
            icon.setImageResource(R.drawable.ic_drawer);
            icon.setContentDescription("앱 서랍");
            icon.setOnClickListener(v -> drawer.open(""));
            icon.setOnLongClickListener(v -> {
                showHomeMenu();
                return true;
            });
        } else if (app != null) {
            icon.setImageDrawable(repository.icon(app));
            icon.setContentDescription(app.label);
            icon.setOnClickListener(v -> repository.launch(app, v));
            icon.setOnLongClickListener(v -> {
                showDockItemMenu(app, slot, v);
                return true;
            });
        }
        return icon;
    }

    private boolean isEmptySpot(MotionEvent e) {
        int[] grid = new int[2];
        homeGrid.getLocationOnScreen(grid);
        int x = (int) e.getRawX() - grid[0], y = (int) e.getRawY() - grid[1];
        boolean insideGrid = x >= 0 && y >= 0 && x < homeGrid.getWidth() && y < homeGrid.getHeight();
        if (insideGrid && homeGrid.pointToPosition(x, y) != GridView.INVALID_POSITION) {
            return false;
        }
        int[] d = new int[2];
        dock.getLocationOnScreen(d);
        return e.getRawY() < d[1];
    }

    @Override
    public void onAppsChanged() {
        bindHome();
        bindDock();
        drawer.refresh();
    }

    // ----- Menus -----

    private void showHomeMenu() {
        PopupMenu menu = new PopupMenu(this, weatherLine, Gravity.CENTER);
        menu.getMenu().add("배경화면");
        menu.getMenu().add("런처 설정");
        menu.setOnMenuItemClickListener(item -> {
            if ("배경화면".contentEquals(item.getTitle())) {
                startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "배경화면"));
            } else {
                startActivity(new Intent(this, SettingsActivity.class));
            }
            return true;
        });
        menu.show();
    }

    private void showHomeItemMenu(AppRepository.App app, View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "홈에서 제거");
        menu.getMenu().add(0, 2, 1, "글자 단축키 지정");
        menu.getMenu().add(0, 3, 2, "앱 정보");
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: homeStore.removeFromHome(app.component.flattenToString()); bindHome(); break;
                case 2: pickLetterShortcut(app); break;
                default: repository.openAppInfo(app);
            }
            return true;
        });
        menu.show();
    }

    private void showDockItemMenu(AppRepository.App app, int slot, View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "독에서 제거");
        menu.getMenu().add(0, 2, 1, "글자 단축키 지정");
        menu.getMenu().add(0, 3, 2, "앱 정보");
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: homeStore.setDockSlot(slot, null); bindDock(); break;
                case 2: pickLetterShortcut(app); break;
                default: repository.openAppInfo(app);
            }
            return true;
        });
        menu.show();
    }

    @Override
    public void onLaunch(AppRepository.App app, View source) {
        repository.launch(app, source);
        drawer.close();
    }

    @Override
    public void onLongPress(AppRepository.App app, View source) {
        PopupMenu menu = new PopupMenu(this, source);
        menu.getMenu().add(0, 1, 0, "홈 화면에 추가");
        for (int i = 0; i < HomeStore.DOCK_SLOTS; i++) {
            menu.getMenu().add(0, 10 + i, 1 + i, "독 " + (i + 1) + "번 자리에 놓기");
        }
        menu.getMenu().add(0, 2, 10, "글자 단축키 지정");
        menu.getMenu().add(0, 3, 11, "앱 정보");
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) {
                homeStore.addToHome(app.component.flattenToString());
                bindHome();
                Toast.makeText(this, app.label + "을(를) 홈 화면에 추가했습니다", Toast.LENGTH_SHORT).show();
            } else if (id >= 10) {
                homeStore.setDockSlot(id - 10, app.component.flattenToString());
                bindDock();
            } else if (id == 2) {
                pickLetterShortcut(app);
            } else {
                repository.openAppInfo(app);
            }
            return true;
        });
        menu.show();
    }

    @Override
    public void onClose() {
        // Nothing extra; the home screen is already behind the drawer.
    }

    /** Two steps: short or long press, then the letter. */
    private void pickLetterShortcut(AppRepository.App app) {
        String[] presses = {"짧게 누르기", "길게 누르기"};
        new AlertDialog.Builder(this)
                .setTitle(app.label + " 단축키")
                .setItems(presses, (d, which) -> {
                    LetterShortcuts.Press press = which == 0 ? LetterShortcuts.Press.SHORT : LetterShortcuts.Press.LONG;
                    String[] letters = new String[26];
                    for (int i = 0; i < 26; i++) {
                        char letter = (char) ('a' + i);
                        LetterShortcuts.Shortcut current = shortcuts.get(letter, press);
                        letters[i] = Character.toUpperCase(letter) + (current == null ? "" : "   (지금: " + current.label + ")");
                    }
                    new AlertDialog.Builder(this)
                            .setTitle(presses[which] + " 글자 고르기")
                            .setItems(letters, (d2, idx) -> {
                                char letter = (char) ('a' + idx);
                                shortcuts.set(letter, press, LetterShortcuts.Shortcut.forApp(app.component, app.label));
                                Toast.makeText(this, Character.toUpperCase(letter) + " " + presses[which] + " → " + app.label, Toast.LENGTH_SHORT).show();
                            })
                            .show();
                })
                .show();
    }

    // ----- Keyboard -----

    private static char letterFor(int keyCode) {
        return keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z ? (char) ('a' + (keyCode - KeyEvent.KEYCODE_A)) : 0;
    }

    private static boolean hasModifier(KeyEvent event) {
        return event.isCtrlPressed() || event.isAltPressed() || event.isMetaPressed() || event.isFunctionPressed();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        char letter = letterFor(keyCode);
        if (drawer.isOpen() || letter == 0 || hasModifier(event)) {
            return super.onKeyDown(keyCode, event);
        }
        if (event.getRepeatCount() == 0) {
            event.startTracking();
            trackingKey = keyCode;
            longPressHandled = false;
        }
        return true;
    }

    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (keyCode != trackingKey) {
            return super.onKeyLongPress(keyCode, event);
        }
        longPressHandled = true;
        char letter = letterFor(keyCode);
        if (!shortcuts.launch(this, letter, LetterShortcuts.Press.LONG)) {
            Toast.makeText(this, Character.toUpperCase(letter) + " 길게 누르기 단축키가 없습니다. 앱을 길게 눌러 지정하세요", Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode != trackingKey) {
            return super.onKeyUp(keyCode, event);
        }
        trackingKey = -1;
        if (longPressHandled || event.isCanceled()) {
            return true;
        }
        char letter = letterFor(keyCode);
        if (LauncherPrefs.shortPressShortcuts(this) && shortcuts.launch(this, letter, LetterShortcuts.Press.SHORT)) {
            return true;
        }
        int unicode = event.getUnicodeChar(event.getMetaState());
        drawer.open(unicode > 0 ? String.valueOf((char) unicode) : String.valueOf(letter));
        return true;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (!drawer.isOpen()) {
            gestures.onTouchEvent(ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    // ----- Weather -----

    @Override
    public void onWeather(WeatherState state) {
        weatherLine.setText(state.summary());
        sceneView.setWeather(state.scene(), !state.isDay);
    }

    private void openWeatherApp() {
        Intent breezy = getPackageManager().getLaunchIntentForPackage(BREEZY_WEATHER);
        if (breezy != null) {
            startActivity(breezy);
        } else {
            weather.refresh();
            sceneView.playIntro();
        }
    }

    // ----- System -----

    /** Opens the notification shade (needs EXPAND_STATUS_BAR, a normal permission). */
    @android.annotation.SuppressLint("WrongConstant") // "statusbar" is a hidden system service name
    private void expandNotifications() {
        try {
            Object statusBar = getSystemService("statusbar");
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(statusBar);
        } catch (Exception ignored) {
            // Not available on this build.
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
