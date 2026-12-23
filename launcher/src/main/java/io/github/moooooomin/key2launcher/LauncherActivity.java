package io.github.moooooomin.key2launcher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.IntentFilter;
import android.content.pm.ShortcutInfo;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import io.github.moooooomin.key2.common.shortcut.LetterShortcuts;
import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.onboarding.OnboardingActivity;
import io.github.moooooomin.key2launcher.weather.WeatherController;
import io.github.moooooomin.key2launcher.weather.WeatherSceneView;
import io.github.moooooomin.key2launcher.weather.WeatherState;
import io.github.moooooomin.key2launcher.weather.WeatherWallpaperService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import io.github.moooooomin.key2.common.Tr;

/**
 * The home screen over the live weather: pages of grid cells holding apps, widgets and the clock &amp;
 * weather block, a page indicator, a 4-app dock, and a search bar (bottom, top or hidden).
 *
 * <p>Long-press anything to drag it: drop on a cell, a dock slot, the screen edge (to change page),
 * or on the targets at the top: remove, app info, letter shortcut. Long-press an empty spot for the
 * edit mode (One UI / Pixel style): the pages shrink, a page can be added, deleted or made the
 * default page, and wallpaper, theme, widgets and settings sit at the bottom.
 *
 * <p>Physical keyboard (BlackBerry Launcher style): a long press on a letter runs its long-press
 * shortcut; a short press runs its short-press shortcut when enabled, otherwise it opens the
 * drawer and starts searching with that letter (초성 search works too).
 */
public class LauncherActivity extends AppCompatActivity implements AppRepository.Listener, AppDrawerView.Callbacks,
        AppDrawerView.Source, WeatherController.Listener, NotificationDots.Listener, Workspace.Listener {

    /** Opens the productivity tab on its to-dos. */
    static final String EXTRA_TODOS = "todos";

    private static final String BREEZY_WEATHER = "org.breezyweather";
    private static final String GOOGLE_APP = "com.google.android.googlequicksearchbox";
    private static final int REQ_CONFIGURE_WIDGET = 11;

    /** What is being dragged and where it came from. */
    private static final class DragInfo {
        static final int DRAWER = 0, HOME = 1, DOCK = 2, FOLDER = 3;
        final String item;
        final AppRepository.App app;   // null for widgets, folders and the clock block
        final int from, page, index, spanX, spanY;
        final int folderId;            // FOLDER: the folder it came out of (page/index = the folder's cell)
        final View origin;

        DragInfo(String item, AppRepository.App app, int from, int page, int index, View origin) {
            this(item, app, from, page, index, -1, origin);
        }

        DragInfo(String item, AppRepository.App app, int from, int page, int index, int folderId, View origin) {
            this.item = item;
            this.app = app;
            this.from = from;
            this.page = page;
            this.index = index;
            this.folderId = folderId;
            this.spanX = HomeStore.spanX(item);
            this.spanY = HomeStore.spanY(item);
            this.origin = origin;
        }
    }

    private AppRepository repository;
    private HomeStore homeStore;
    private LetterShortcuts shortcuts;
    private WeatherController weather;
    private UsageStore usage;
    private AppVisibility visibility;
    private AppWidgetManager widgetManager;
    private KeyWidgetHost widgetHost;
    private final Map<Integer, AppWidgetHostView> widgetViews = new HashMap<>();
    /** Widgets already told their size on every layout change (see watchWidgetSize). */
    private final Set<Integer> sizedWidgets = new HashSet<>();

    private FrameLayout root;
    private WeatherSceneView sceneView;
    private LinearLayout content;
    private Workspace workspace;
    /** The Google app's feed left of the first page (when the Google app allows it). */
    private FeedOverlay feed;
    private PageIndicator pageIndicator;
    private LinearLayout dock;
    private MaterialCardView searchPill;
    private ImageView pillIcon;
    private TextView pillHint;
    private ImageButton pillApps;
    private DropTargetBar dropBar;
    private AppDrawerView drawer;
    private GestureDetector gestures;
    private ImageView weatherIcon;
    private TextView weatherLine;
    /** "1시간 안에 비 소식 (70%)" under the weather line; only there when the weather line is. */
    private TextView rainSoonLine;
    private WeatherState lastWeather;
    private int dockHover = -1;
    private String appliedTheme;

    /** Edit mode (long-press an empty spot): the pages shrink by this much, with page actions above and home actions below. */
    private static final float EDIT_SHRINK = 0.2f;
    private boolean editMode;
    private ValueAnimator editAnim;
    private LinearLayout editBar;
    private LinearLayout editHeader;
    private TextView editHomeChip;
    private ImageButton editDelete;
    private AddPageView addPageView;
    /** A page added while dragging to the screen edge; removed again if nothing was dropped on it. */
    private int autoAddedPage = -1;

    private DeepShortcuts deep;
    private ShortcutsPopup shortcutsPopup;
    /** A long press that showed the app's shortcuts: moving the finger now drags the icon (as in Launcher3). */
    private Runnable pendingDrag;
    private float downRawX, downRawY;
    /** The touch began on an empty spot of the home screen (a long enough swipe there counts even if slow to register). */
    private boolean downOnEmpty;
    private ProductivityPanel productivity;
    private FrameLayout edgeHandle;
    private boolean handleTouch;
    private ActivityResultLauncher<String> permission;
    private Runnable afterPermission;
    private TextView glanceAlarm, glanceEvent, glanceUpdate;
    /** Arrow keys on the home screen (from the toolkit's PC key layer). */
    private KeyFocus keyFocus;
    private boolean wallpaperScroll;
    private final BroadcastReceiver glanceReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (PowerManager.ACTION_POWER_SAVE_MODE_CHANGED.equals(intent.getAction())) applyPowerSave();
            else refreshGlanceExtra();
        }
    };

    /** Something the home screen shows was changed (settings, layout, names …) since it was last built. */
    private boolean homeDirty;
    private boolean started, shortcutsReadable;
    /** Marks the home screen for rebuilding; what is changed here is shown by the code that changes it. */
    private final SharedPreferences.OnSharedPreferenceChangeListener homeWatcher = (prefs, key) -> {
        if (!HomeStore.isBookkeeping(key) && !UpdateChecker.isOwnNote(key)) homeDirty = true;
    };
    /** The files that decide what the home screen looks like. */
    private static final String[] HOME_PREFS = {LauncherPrefs.PREFS, HomeStore.PREFS, AppVisibility.PREFS, AppOverrides.PREFS};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int flipDirection;
    private final Runnable flipPage = this::flipPageNow;

    private int pendingWidgetId = -1;
    private AppWidgetProviderInfo pendingWidget;
    private ActivityResultLauncher<Intent> bindWidget;

    private int trackingKey = -1;
    private boolean longPressHandled;

    private final Map<String, List<AppWidgetProviderInfo>> providers = new HashMap<>();
    private FolderView openFolder;
    private ResizeFrame resizeFrame;
    private FrameLayout popupWidget;
    private AppRepository.App pendingPopupApp;
    private View pendingPopupAnchor;
    private boolean swallowUp;
    private float dragStartX, dragStartY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setDecorFitsSystemWindows(false);
        appliedTheme = themeSignature();

        repository = new AppRepository(this);
        repository.setIconPack(LauncherPrefs.iconPack(this));
        homeStore = new HomeStore(this);
        shortcuts = new LetterShortcuts(this);
        weather = new WeatherController(this);
        weather.setListener(this);
        usage = new UsageStore(this);
        visibility = new AppVisibility(this);
        widgetManager = AppWidgetManager.getInstance(this);
        widgetHost = new KeyWidgetHost(getApplicationContext(), this::onWidgetLongPress);
        deep = new DeepShortcuts(this);
        AppCell.setStyle(LauncherPrefs.labelSp(this), LauncherPrefs.dotNumbers(this));
        repository.setIconShape(LauncherPrefs.iconShape(this));
        permission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            Runnable after = afterPermission;
            afterPermission = null;
            if (granted && after != null) after.run();
        });
        bindWidget = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) configureOrPlaceWidget(); else cancelPendingWidget();
        });

        buildViews();
        if (!homeStore.isInitialized()) {
            setDefaultDock();
            homeStore.markInitialized();
        }
        if (!homeStore.hasKnownApps()) {
            homeStore.setKnownApps(currentComponents());
        }
        for (String name : HOME_PREFS) getSharedPreferences(name, MODE_PRIVATE).registerOnSharedPreferenceChangeListener(homeWatcher);
        shortcutsReadable = deep.available();
        applySearchBar();
        bindHome();
        bindDock();
        homeDirty = false;
        workspace.setCurrentPage(Math.min(LauncherPrefs.defaultPage(this), homeStore.pageCount() - 1), false);
        repository.setListener(this);
        workspace.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (workspace.getHeight() > 0) {
                    workspace.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    placeClockOnce();
                }
            }
        });

        WeatherState cached = weather.cached();
        if (cached != null) {
            onWeather(cached);
        }
        // The home screen never finishes on Back; Back only closes the drawer.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (productivity != null && productivity.onBack()) return;   // the Hub's reply field first
                if (closeOverlays()) return;
                if (drawer.isOpen()) drawer.close(); else goToDefaultPage();
            }
        });
        if (!LauncherPrefs.onboardingDone(this)) {
            startActivity(new Intent(this, OnboardingActivity.class).putExtra(OnboardingActivity.EXTRA_FIRST_RUN, true));
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        widgetHost.startListening();
        if (LauncherPrefs.googleFeed(this)) {
            feed.connect();
        } else {
            feed.disconnect();
        }
        NotificationDots.addListener(this, this);
        IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_TICK);
        filter.addAction(android.app.AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED);
        filter.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
        androidx.core.content.ContextCompat.registerReceiver(this, glanceReceiver, filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
        refreshGlanceExtra();
        UpdateChecker.checkIfDue(this, this::refreshGlanceExtra);
        if (keyFocus == null) keyFocus = new KeyFocus(workspace, dock);
        root.post(keyFocus::prepare);   // after the home screen is laid out
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        WeatherWallpaperService.setCovered(false);
        widgetHost.stopListening();
        NotificationDots.removeListener(this);
        try {
            unregisterReceiver(glanceReceiver);
        } catch (IllegalArgumentException ignored) {
            // not registered
        }
        exitEditMode(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!themeSignature().equals(appliedTheme)) {
            recreate();
            return;
        }
        applySettings();
        feed.onResume();
        if (LauncherPrefs.onboardingDone(this)
                && LauncherPrefs.get(this).getInt(LauncherPrefs.NEWS_SEEN, 0) < OnboardingActivity.NEWS) {
            // Updated: what is new, once (the guide notes that it was shown).
            startActivity(new Intent(this, OnboardingActivity.class).putExtra(OnboardingActivity.EXTRA_NEWS, true));
        }
        if (!editMode) workspace.settle();
        if (LauncherPrefs.weatherEnabled(this)) {
            weather.refreshIfStale();
            if (!drawer.isOpen()) {
                sceneView.playIntro();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        feed.onPause();
        if (keyFocus != null) keyFocus.clear();
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        feed.attachWindow();
    }

    @Override
    public void onDetachedFromWindow() {
        feed.detachWindow();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (hasDebugExtra(intent)) {
            readDebugScene(intent);
            return;
        }
        if (intent.getBooleanExtra(EXTRA_TODOS, false)) {   // from the to-do widget
            getSharedPreferences("productivity", MODE_PRIVATE).edit().putInt("tab", ProductivityPanel.TAB_TODO).apply();
            openProductivity();
            return;
        }
        // Home pressed while already on the home screen: close what is open, or go to the default page.
        if (feed.isReady() && feed.progress() > 0f) {
            feed.close();
            return;
        }
        getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(), 0);   // it must not stay over the dock
        if (closeOverlays()) return;
        if (drawer.isOpen()) drawer.close(); else goToDefaultPage();
    }

    @Override
    public void onConfigurationChanged(@androidx.annotation.NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        homeDirty = true;   // colors or sizes may differ: rebuilt the next time the home screen comes back
    }

    @Override
    protected void onDestroy() {
        for (String name : HOME_PREFS) getSharedPreferences(name, MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(homeWatcher);
        feed.disconnect();
        repository.setListener(null);
        weather.setListener(null);
        super.onDestroy();
    }

    private String themeSignature() {
        return LauncherPrefs.themeColor(this) + ":" + LauncherPrefs.themeNight(this) + ":" + LauncherPrefs.themedIcons(this)
                + ":" + LauncherPrefs.iconSize(this) + ":" + LauncherPrefs.labelsDrawer(this) + ":" + LauncherPrefs.iconPack(this)
                + ":" + LauncherPrefs.iconShape(this) + ":" + LauncherPrefs.labelSize(this) + ":" + LauncherPrefs.dotNumbers(this);
    }

    // ----- Views -----

    private void buildViews() {
        root = new FrameLayout(this);
        sceneView = new WeatherSceneView(this);
        root.addView(sceneView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);   // edit mode: the shrunk workspace shows its neighbour pages beside it
        root.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        workspace = new Workspace(this);
        workspace.setListener(this);
        feed = new FeedOverlay(this, progress -> { });
        content.addView(workspace, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        pageIndicator = new PageIndicator(this);
        content.addView(pageIndicator, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(M3.dp(this, 16), M3.dp(this, 4), M3.dp(this, 16), M3.dp(this, 10));
        content.addView(dock, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        searchPill = buildSearchPill();

        addPageView = new AddPageView(this);
        addPageView.setAlpha(0f);
        workspace.setAddPageView(addPageView);
        editHeader = buildEditHeader();
        editHeader.setVisibility(View.GONE);
        root.addView(editHeader, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, M3.dp(this, 52), Gravity.TOP));
        editBar = buildEditBar();
        editBar.setVisibility(View.GONE);
        root.addView(editBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        edgeHandle = buildEdgeHandle();
        root.addView(edgeHandle, new FrameLayout.LayoutParams(M3.dp(this, 28), M3.dp(this, 120), Gravity.END | Gravity.CENTER_VERTICAL));

        dropBar = new DropTargetBar(this);
        root.addView(dropBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        drawer = new AppDrawerView(this, this, LauncherPrefs.gridColumns(this));
        drawer.setCallbacks(this);
        root.addView(drawer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            content.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            dropBar.setPadding(dropBar.getPaddingLeft(), bars.top + M3.dp(this, 12), dropBar.getPaddingRight(), dropBar.getPaddingBottom());
            drawer.setInsets(bars.top, bars.bottom);
            editBar.setPadding(bars.left + M3.dp(this, 8), M3.dp(this, 8), bars.right + M3.dp(this, 8), bars.bottom + M3.dp(this, 20));
            return insets;
        });
        root.setOnDragListener((v, e) -> onDrag(e));

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (drawer.isOpen() || handleTouch || Math.abs(vy) < Math.abs(vx) * 1.5f) {
                    return false;
                }
                if (e1 != null && stackAt(e1) != null) {
                    return false;   // a widget stack uses vertical swipes to change widget
                }
                if (vy < -M3.dp(LauncherActivity.this, 900)) {
                    AppCell cell = popupTargetAt(e1);
                    if (cell != null) {
                        showPopupWidget(cell.app(), cell);
                    } else {
                        runGesture(LauncherPrefs.gestureSwipeUp(LauncherActivity.this));
                    }
                    swallowUp = true;
                    return true;
                }
                if (vy > M3.dp(LauncherActivity.this, 900)) {
                    runGesture(LauncherPrefs.gestureSwipeDown(LauncherActivity.this));
                    swallowUp = true;
                    return true;
                }
                return false;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                int action = LauncherPrefs.gestureDoubleTap(LauncherActivity.this);
                if (action == HomeActions.NONE || drawer.isOpen() || editMode || handleTouch || !isEmptySpot(e)) {
                    return false;
                }
                runGesture(action);
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (!drawer.isOpen() && !editMode && !handleTouch && isEmptySpot(e)) {
                    enterEditMode();
                    swallowUp = true;   // the finger is still down: its lift must not count as a tap on a page
                }
            }
        });
        setContentView(root);
    }

    /** Clock, date and a one-line weather summary: a block that sits on the home grid like a widget. */
    private View buildGlance() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(M3.dp(this, 16), M3.dp(this, 4), M3.dp(this, 16), M3.dp(this, 4));
        int size = LauncherPrefs.clockSize(this);

        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm");
        clock.setFormat24Hour("HH:mm");
        styleOnWallpaper(clock, size == 0 ? 60 : size == 2 ? 88 : 76);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clock.setLetterSpacing(-0.02f);
        clock.setIncludeFontPadding(false);
        box.addView(clock);

        if (LauncherPrefs.clockDate(this)) {
            TextClock date = new TextClock(this);
            date.setFormat12Hour(Tr.t("M월 d일 EEEE"));
            date.setFormat24Hour(Tr.t("M월 d일 EEEE"));
            styleOnWallpaper(date, 16);
            date.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            date.setPadding(0, M3.dp(this, 4), 0, 0);
            box.addView(date);
        }

        weatherIcon = null;
        weatherLine = null;
        rainSoonLine = null;
        if (LauncherPrefs.clockWeather(this) && LauncherPrefs.weatherEnabled(this)) {
            LinearLayout glance = new LinearLayout(this);
            glance.setGravity(Gravity.CENTER_VERTICAL);
            glance.setPadding(0, M3.dp(this, 6), 0, 0);
            weatherIcon = new ImageView(this);
            weatherIcon.setImageTintList(ColorStateList.valueOf(Color.WHITE));
            weatherIcon.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny);
            int iconSize = M3.dp(this, 20);
            glance.addView(weatherIcon, new LinearLayout.LayoutParams(iconSize, iconSize));
            weatherLine = new TextView(this);
            styleOnWallpaper(weatherLine, 15);
            weatherLine.setPadding(M3.dp(this, 6), 0, 0, 0);
            glance.addView(weatherLine);
            box.addView(glance, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            rainSoonLine = glanceLine(io.github.moooooomin.key2.common.R.drawable.ic_m3_rain);
            box.addView(rainSoonLine, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        glanceAlarm = glanceLine(io.github.moooooomin.key2.common.R.drawable.ic_m3_alarm);
        glanceEvent = glanceLine(io.github.moooooomin.key2.common.R.drawable.ic_m3_event);
        LinearLayout extra = new LinearLayout(this);
        extra.setGravity(Gravity.CENTER);
        extra.addView(glanceAlarm);
        extra.addView(glanceEvent);
        box.addView(extra, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        glanceUpdate = glanceLine(io.github.moooooomin.key2.common.R.drawable.ic_m3_backup);
        glanceUpdate.setOnLongClickListener(v -> {
            UpdateChecker.skip(this);
            Toast.makeText(this, Tr.t("이 버전 알림을 숨겼습니다 (설정 → 정보에서 확인)"), Toast.LENGTH_SHORT).show();
            refreshGlanceExtra();
            return true;
        });
        box.addView(glanceUpdate, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        refreshGlanceExtra();
        box.setOnClickListener(v -> openForecast());
        return box;
    }

    /** Material 3 search bar: tap = search, apps icon = drawer. Position, size and look come from settings. */
    private MaterialCardView buildSearchPill() {
        MaterialCardView pill = new MaterialCardView(this);
        pill.setCardElevation(0);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(M3.dp(this, 20), 0, M3.dp(this, 6), 0);
        pillIcon = new ImageView(this);
        pillIcon.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_search);
        row.addView(pillIcon, new LinearLayout.LayoutParams(M3.dp(this, 24), M3.dp(this, 24)));
        pillHint = M3.textView(this, Tr.t("앱 검색 · 바로 타이핑해도 돼요"), R.attr.textAppearanceBodyLarge, R.attr.colorOnSurfaceVariant);
        pillHint.setPadding(M3.dp(this, 14), 0, 0, 0);
        pillHint.setSingleLine(true);
        pillHint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(pillHint, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pillApps = new ImageButton(this);
        pillApps.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_apps);
        TypedValue ripple = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        pillApps.setBackgroundResource(ripple.resourceId);
        pillApps.setContentDescription(Tr.t("모든 앱"));
        pillApps.setOnClickListener(v -> openDrawer("", false));
        row.addView(pillApps, new LinearLayout.LayoutParams(M3.dp(this, 48), M3.dp(this, 48)));
        pill.addView(row);
        pill.setOnClickListener(v -> openDrawer("", true));
        pill.setOnLongClickListener(v -> {
            enterEditMode();
            return true;
        });
        return pill;
    }

    /** Search bar settings: 0 bottom / 1 top (above the clock) / 2 hidden; small / normal / large; solid / translucent / clear. */
    private void applySearchBar() {
        int position = LauncherPrefs.searchPosition(this);
        int size = LauncherPrefs.searchSize(this);
        int style = LauncherPrefs.searchStyle(this);
        if (searchPill.getParent() != null) {
            ((ViewGroup) searchPill.getParent()).removeView(searchPill);
        }
        int height = M3.dp(this, size == 0 ? 44 : size == 2 ? 64 : 56);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
        if (position == 1) {
            lp.setMargins(M3.dp(this, 16), M3.dp(this, 8), M3.dp(this, 16), M3.dp(this, 4));
            content.addView(searchPill, 0, lp);
        } else if (position == 0) {
            lp.setMargins(M3.dp(this, 16), 0, M3.dp(this, 16), M3.dp(this, 14));
            content.addView(searchPill, lp);
        }
        searchPill.setRadius(height / 2f);
        pillHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, size == 0 ? 14 : size == 2 ? 18 : 16);
        int container = M3.color(this, R.attr.colorSurfaceContainerHigh);
        int fg;
        if (style == 2) {
            searchPill.setCardBackgroundColor(Color.TRANSPARENT);
            searchPill.setStrokeColor(0x8CFFFFFF);
            searchPill.setStrokeWidth(M3.dp(this, 1.5f));
            fg = Color.WHITE;
            pillHint.setShadowLayer(M3.dp(this, 6), 0, M3.dp(this, 1), 0xCC000000);
        } else {
            searchPill.setCardBackgroundColor((container & 0x00FFFFFF) | (style == 1 ? 0x8C000000 : 0xF0000000));
            searchPill.setStrokeWidth(0);
            fg = style == 1 ? Color.WHITE : M3.color(this, R.attr.colorOnSurfaceVariant);
            pillHint.setShadowLayer(0, 0, 0, 0);
        }
        pillHint.setTextColor(fg);
        pillIcon.setImageTintList(ColorStateList.valueOf(fg));
        pillApps.setImageTintList(ColorStateList.valueOf(style == 0 ? M3.color(this, R.attr.colorOnSurface) : Color.WHITE));
    }

    private void styleOnWallpaper(TextView view, int sp) {
        view.setTextColor(Color.WHITE);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        // Strong shadow so white text stays readable over bright clouds and snow.
        view.setShadowLayer(M3.dp(this, 8), 0, M3.dp(this, 1), 0xCC000000);
        view.setGravity(Gravity.CENTER_HORIZONTAL);
    }

    private void applySettings() {
        AppCell.setStyle(LauncherPrefs.labelSp(this), LauncherPrefs.dotNumbers(this));
        repository.setIconShape(LauncherPrefs.iconShape(this));
        dock.setVisibility(dockShown() ? View.VISIBLE : View.GONE);
        wallpaperScroll = LauncherPrefs.wallpaperScroll(this);
        if (!wallpaperScroll && root.getWindowToken() != null) {
            WallpaperManager.getInstance(this).setWallpaperOffsets(root.getWindowToken(), 0.5f, 0.5f);
        }
        updateEdgeHandle();
        setRequestedOrientation(LauncherPrefs.allowRotation(this)
                ? ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        drawer.setColumns(LauncherPrefs.gridColumns(this));
        boolean weatherOn = LauncherPrefs.weatherEnabled(this);
        sceneView.setVisibility(weatherOn ? View.VISIBLE : View.GONE);
        // Over the weather wallpaper the rain would fall twice: show the whole sky here, the wallpaper rests meanwhile.
        int mode = WeatherWallpaperService.active() ? WeatherSceneView.MODE_SKY : LauncherPrefs.weatherMode(this);
        sceneView.setMode(mode);
        WeatherWallpaperService.setCovered(started && weatherOn && mode == WeatherSceneView.MODE_SKY);
        sceneView.setBriefKeepsEffects(LauncherPrefs.briefKeepEffects(this));
        sceneView.setWiper(LauncherPrefs.weatherWiper(this));
        sceneView.setBreath(LauncherPrefs.weatherBreath(this));
        sceneView.setPetals(LauncherPrefs.weatherPetals(this));
        applyAir();
        sceneView.setQuality(LauncherPrefs.weatherQualityScale(this));
        applyPowerSave();
        updateWeatherPaused();
        boolean readable = deep.available();   // (changes when this becomes the default home app)
        if (homeDirty || readable != shortcutsReadable) {
            shortcutsReadable = readable;
            rebuildHome();
        } else {
            onDotsChanged();   // the notification access may have changed
        }
    }

    /**
     * Makes the home screen, dock, search bar and drawer again. Not done every time the home screen
     * comes back, only when something they show has changed (see homeWatcher).
     */
    private void rebuildHome() {
        applySearchBar();
        bindHome();
        bindDock();
        drawer.refresh();
        homeDirty = false;
    }

    private void applyPowerSave() {
        PowerManager power = getSystemService(PowerManager.class);
        sceneView.setPowerSave(power != null && power.isPowerSaveMode());
    }

    /** The drawer and the productivity tab cover the weather: no need to keep drawing it. */
    private void updateWeatherPaused() {
        sceneView.setAnimate(!drawer.isOpen() && productivity == null);
    }

    // ----- AppDrawerView.Source -----

    @Override
    public List<AppRepository.App> visibleApps() {
        List<AppRepository.App> out = new ArrayList<>();
        for (AppRepository.App app : repository.all()) {
            if (!visibility.isHidden(app.component.flattenToString())) {
                out.add(app);
            }
        }
        return out;
    }

    /** Most used apps; until there is enough history, filled up with the dock and home screen apps. */
    @Override
    public List<AppRepository.App> frequentApps(int max) {
        if (!LauncherPrefs.drawerFrequent(this)) {
            return new ArrayList<>();
        }
        List<String> order = new ArrayList<>(usage.top(max * 2));
        for (String c : homeStore.dock()) if (!c.isEmpty() && !order.contains(c)) order.add(c);
        for (String c : homeStore.allApps(LauncherPrefs.gridColumns(this))) if (!order.contains(c)) order.add(c);
        List<AppRepository.App> out = new ArrayList<>();
        for (String c : order) {
            AppRepository.App app = repository.find(c);
            if (app != null && !visibility.isHidden(c) && out.size() < max) {
                out.add(app);
            }
        }
        return out;
    }

    @Override
    public Drawable iconFor(AppRepository.App app) {
        return repository.icon(app, LauncherPrefs.themedIcons(this),
                M3.color(this, R.attr.colorSecondaryContainer), M3.color(this, R.attr.colorOnSecondaryContainer));
    }

    @Override
    public boolean showLabels() {
        return LauncherPrefs.labelsDrawer(this);
    }

    @Override
    public float iconScale() {
        return LauncherPrefs.iconScale(this);
    }

    @Override
    public boolean showSections() {
        return LauncherPrefs.drawerSections(this);
    }

    @Override
    public boolean hasDot(AppRepository.App app) {
        return dotsOn() && NotificationDots.has(app.component.getPackageName());
    }

    @Override
    public int dotCount(AppRepository.App app) {
        return dotsOn() ? NotificationDots.count(app.component.getPackageName()) : 0;
    }

    private boolean dotsOn() {
        return LauncherPrefs.notificationDots(this) && NotificationDots.permitted(this);
    }

    // ----- Home pages and dock -----

    private int columns() {
        return LauncherPrefs.gridColumns(this);
    }

    private int iconPx() {
        return Math.round(M3.dp(this, 52) * LauncherPrefs.iconScale(this));
    }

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
        deep.invalidate();
        int fixedRows = LauncherPrefs.gridRows(this);
        int cols = columns(), iconPx = iconPx();
        boolean labels = LauncherPrefs.labelsHome(this);
        int cellHeight = AppCell.cellHeight(this, iconPx, labels);
        List<HomeGridView> grids = new ArrayList<>();
        for (int page = 0; page < homeStore.pageCount(); page++) {
            HomeGridView grid = new HomeGridView(this);
            grid.setPadding(M3.dp(this, 8), M3.dp(this, 4), M3.dp(this, 8), M3.dp(this, 4));
            grid.setColumns(cols);
            grid.setCellHeight(cellHeight);
            grid.setFixedRows(fixedRows);
            for (Map.Entry<Integer, String> e : homeStore.cells(page, cols).entrySet()) {
                View v = itemView(e.getValue(), page, e.getKey(), iconPx, labels);
                if (v != null) {
                    grid.addCell(e.getKey(), HomeStore.spanX(e.getValue()), HomeStore.spanY(e.getValue()), v);
                }
            }
            grids.add(grid);
        }
        workspace.setPages(grids);
        pageIndicator.set(grids.size(), workspace.currentPage());
        workspace.post(() -> {
            if (workspace.pageCount() > 0 && workspace.currentGrid().getHeight() > 0) homeStore.setLastRows(workspace.currentGrid().rows());
        });
        if (lastWeather != null) {
            showWeatherLine(lastWeather);
        }
    }

    private View itemView(String item, int page, int index, int iconPx, boolean labels) {
        if (HomeStore.isApp(item)) {
            AppRepository.App app = repository.find(item);
            if (app == null) return null;
            AppCell cell = new AppCell(this, iconPx, true);
            cell.bind(app, iconFor(app), labels);
            cell.setBadge(dotCount(app));
            cell.setPopupHint(hasPopup(app));
            cell.setOnClickListener(v -> launchApp(app, v));
            cell.setOnLongClickListener(v -> {
                onIconLongPress(cell, app, () -> startItemDrag(new DragInfo(item, app, DragInfo.HOME, page, index, cell), cell.icon, cell));
                return true;
            });
            return cell;
        }
        if (HomeStore.isShortcut(item)) {
            String pkg = HomeStore.shortcutPackage(item), sid = HomeStore.shortcutId(item);
            ShortcutInfo info = deep.pinned(pkg, sid);
            if (info == null) return null;   // the app removed it, or this isn't the default home app
            AppCell cell = new AppCell(this, iconPx, true);
            AppRepository.App owner = null;
            for (AppRepository.App a : repository.all()) {
                if (a.component.getPackageName().equals(pkg)) {
                    owner = a;
                    break;
                }
            }
            Drawable icon = deep.icon(info);
            CharSequence label = info.getShortLabel() != null ? info.getShortLabel() : info.getLongLabel();
            cell.bindCustom(owner != null ? DeepShortcuts.badged(icon, iconFor(owner)) : icon, label == null ? "" : label.toString(), labels);
            cell.setOnClickListener(v -> {
                if (!deep.launch(pkg, sid, v)) Toast.makeText(this, Tr.t("바로가기를 열 수 없습니다"), Toast.LENGTH_SHORT).show();
            });
            cell.setOnLongClickListener(v -> {
                startItemDrag(new DragInfo(item, null, DragInfo.HOME, page, index, cell), cell.icon, cell);
                return true;
            });
            return cell;
        }
        if (HomeStore.isStack(item)) {
            List<View> views = new ArrayList<>();
            for (int wid : homeStore.stackWidgets(HomeStore.stackId(item))) {
                AppWidgetProviderInfo info = widgetManager.getAppWidgetInfo(wid);
                if (info == null) continue;
                AppWidgetHostView view = widgetViews.get(wid);
                if (view == null) {
                    view = widgetHost.createView(getApplicationContext(), wid, info);
                    widgetViews.put(wid, view);
                } else if (view.getParent() != null) {
                    ((ViewGroup) view.getParent()).removeView(view);
                }
                watchWidgetSize(wid, view);
                views.add(view);
            }
            return views.isEmpty() ? null : new WidgetStackView(this, views, 0);
        }
        if (HomeStore.isFolder(item)) {
            int id = HomeStore.folderId(item);
            List<AppRepository.App> apps = folderApps(id);
            if (apps.isEmpty()) return null;
            AppCell cell = new AppCell(this, iconPx, true);
            cell.bindCustom(folderIcon(apps), homeStore.folderName(id).isEmpty() ? Tr.t("폴더") : homeStore.folderName(id), labels);
            int count = 0;
            for (AppRepository.App a : apps) count += dotCount(a);
            cell.setBadge(count);
            cell.setFolder(id);
            cell.setOnClickListener(v -> showFolder(id, page, index));
            cell.setOnLongClickListener(v -> {
                startItemDrag(new DragInfo(item, null, DragInfo.HOME, page, index, cell), cell.icon, cell);
                return true;
            });
            return cell;
        }
        if (HomeStore.isClock(item)) {
            View glance = buildGlance();
            glance.setOnLongClickListener(v -> {
                startItemDrag(new DragInfo(item, null, DragInfo.HOME, page, index, glance), glance, glance);
                return true;
            });
            return glance;
        }
        if (HomeStore.isLost(item)) return lostWidget(item, page, index);
        int id = HomeStore.widgetId(item);
        AppWidgetProviderInfo info = widgetManager.getAppWidgetInfo(id);
        if (info == null) return null;   // the widget's app was uninstalled
        AppWidgetHostView view = widgetViews.get(id);
        if (view == null) {
            view = widgetHost.createView(getApplicationContext(), id, info);
            widgetViews.put(id, view);
        } else if (view.getParent() != null) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        watchWidgetSize(id, view);
        return view;
    }

    /** A widget from a backup: a box of its size that puts the widget back when tapped (hold it to move or remove it). */
    private View lostWidget(String item, int page, int index) {
        ComponentName provider = ComponentName.unflattenFromString(HomeStore.lostProvider(item));
        AppWidgetProviderInfo info = null;
        if (provider != null) {
            for (AppWidgetProviderInfo p : widgetManager.getInstalledProvidersForPackage(provider.getPackageName(), Process.myUserHandle())) {
                if (p.provider.equals(provider)) info = p;
            }
        }
        AppWidgetProviderInfo found = info;
        TextView box = new TextView(this);
        styleOnWallpaper(box, 14);
        box.setGravity(Gravity.CENTER);
        GradientDrawable outline = new GradientDrawable();
        outline.setCornerRadius(M3.dp(this, 18));
        outline.setColor(0x33000000);
        outline.setStroke(M3.dp(this, 1), 0x99FFFFFF, M3.dp(this, 6), M3.dp(this, 4));
        box.setBackground(outline);
        box.setText(found != null ? found.loadLabel(getPackageManager()) + "\n" + Tr.t("눌러서 위젯 다시 놓기")
                : Tr.t("앱이 없어 놓을 수 없는 위젯") + (provider == null ? "" : "\n" + provider.getPackageName()));
        box.setOnClickListener(v -> {
            if (found == null) {
                Toast.makeText(this, Tr.t("이 위젯의 앱을 먼저 설치해 주세요. 길게 눌러 지울 수 있습니다"), Toast.LENGTH_LONG).show();
                return;
            }
            bindNewWidget(found, new int[] {page, index});
        });
        box.setOnLongClickListener(v -> {
            startItemDrag(new DragInfo(item, null, DragInfo.HOME, page, index, box), box, box);
            return true;
        });
        return box;
    }

    private void bindDock() {
        dock.removeAllViews();
        List<String> slots = homeStore.dock();
        int shown = LauncherPrefs.dockCount(this);
        for (int i = 0; i < Math.min(slots.size(), shown); i++) {
            dock.addView(dockButton(repository.find(slots.get(i)), i));
        }
    }

    private View dockButton(AppRepository.App app, int slot) {
        FrameLayout cell = new FrameLayout(this);
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, M3.dp(this, 64), 1f));
        if (app == null) {
            return cell;
        }
        AppCell icon = new AppCell(this, Math.round(M3.dp(this, 56) * LauncherPrefs.iconScale(this)), true);
        icon.setPadding(0, 0, 0, 0);
        icon.bind(app, iconFor(app), false);
        icon.setBadge(dotCount(app));
        icon.setPopupHint(hasPopup(app));
        cell.addView(icon, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        icon.setOnClickListener(v -> launchApp(app, v));
        icon.setOnLongClickListener(v -> {
            onIconLongPress(icon, app, () -> startItemDrag(new DragInfo(app.component.flattenToString(), app, DragInfo.DOCK, -1, slot, icon), icon.icon, icon));
            return true;
        });
        return cell;
    }

    /** The clock block goes on the first page's top rows the first time (also after updating from the fixed clock). */
    private void placeClockOnce() {
        if (homeStore.clockPlaced()) {
            return;
        }
        HomeGridView grid = workspace.page(0);
        int rows = grid.rows(), cols = grid.columns();
        TreeMap<Integer, String> cells = homeStore.cells(0, cols);
        int anchor = HomeStore.nearestFree(HomeStore.occupied(cells, -1), HomeStore.index(Math.max(0, rows - 2), 0), cols, 2, rows, cols);
        if (anchor >= 0) {
            cells.put(anchor, HomeStore.clock(cols, 2));
            homeStore.save(0, cells);
        }
        homeStore.markClockPlaced();
        bindHome();
    }

    private boolean hasClock() {
        for (int p = 0; p < homeStore.pageCount(); p++) {
            for (String item : homeStore.cells(p, columns()).values()) {
                if (HomeStore.isClock(item)) return true;
            }
        }
        return false;
    }

    private Set<String> currentComponents() {
        Set<String> set = new HashSet<>();
        for (AppRepository.App app : repository.all()) {
            set.add(app.component.flattenToString());
        }
        return set;
    }

    @Override
    public void onAppsChanged() {
        providers.clear();
        deep.invalidate();
        Set<String> now = currentComponents();
        Set<String> known = homeStore.knownApps();
        if (LauncherPrefs.autoAddNew(this) && !LauncherPrefs.lockLayout(this)) {
            for (String c : now) {
                if (!known.contains(c) && !visibility.isHidden(c) && !homeStore.allApps(columns()).contains(c)) {
                    placeAnywhere(c, 1, 1, false);
                }
            }
        }
        homeStore.setKnownApps(now);
        if (started) rebuildHome(); else homeDirty = true;   // out of sight: when the home screen comes back
    }

    @Override
    public void onShortcutsChanged(String packageName) {
        deep.invalidate();
        for (int page = 0; page < homeStore.pageCount(); page++) {
            for (String item : homeStore.cells(page, columns()).values()) {
                if (HomeStore.isShortcut(item) && HomeStore.shortcutPackage(item).equals(packageName)) {
                    if (started) bindHome(); else homeDirty = true;
                    return;
                }
            }
        }
    }

    /** Puts an item on the first page with room (current page first when {@code currentFirst}); adds a page if all are full. */
    private void placeAnywhere(String item, int spanX, int spanY, boolean currentFirst) {
        int rows = workspace.pageCount() > 0 && workspace.currentGrid().getHeight() > 0 ? workspace.currentGrid().rows() : homeStore.lastRows();
        homeStore.placeAnywhere(item, spanX, spanY, rows, columns(), currentFirst ? workspace.currentPage() : -1);
    }

    private boolean isEmptySpot(MotionEvent e) {
        HomeGridView grid = workspace.currentGrid();
        int[] pos = new int[2];
        grid.getLocationOnScreen(pos);
        int index = grid.cellAt(e.getRawX() - pos[0], e.getRawY() - pos[1]);
        if (index >= 0 && HomeStore.occupied(homeStore.cells(workspace.currentPage(), columns()), -1).contains(index)) {
            return false;
        }
        int[] d = new int[2];
        dock.getLocationOnScreen(d);
        return e.getRawY() < d[1];
    }

    // ----- Workspace.Listener -----

    @Override
    public void onPageChanged(int page) {
        pageIndicator.set(workspace.pageCount(), page);
        if (editMode) updateEditHeader();
    }

    @Override
    public void onEditPageTapped(int page) {
        if (page >= workspace.pageCount()) {
            addPage();
        } else {
            exitEditMode(true);
        }
    }

    @Override
    public boolean feedReady() {
        return LauncherPrefs.googleFeed(this) && feed.isReady();
    }

    @Override
    public void onFeedScroll(int phase, float progress, float velocity) {
        switch (phase) {
            case Workspace.FEED_START:
                feed.startScroll();
                break;
            case Workspace.FEED_MOVE:
                feed.onScroll(progress);
                break;
            default:
                feed.endScroll();
                break;
        }
    }

    @Override
    public void onSwipePastFirst() {
        if (!LauncherPrefs.googleFeed(this) || feed.isReady()) {
            return;   // the feed itself slid in (Workspace drove it)
        }
        Intent google = getPackageManager().getLaunchIntentForPackage(GOOGLE_APP);
        if (google != null) {
            startActivity(google);
        } else {
            Toast.makeText(this, Tr.t("Google 앱이 설치되어 있지 않습니다"), Toast.LENGTH_SHORT).show();
        }
    }

    // ----- Drag and drop -----

    private void startItemDrag(DragInfo info, View shadowOf, View origin) {
        origin.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        ClipData data = ClipData.newPlainText("item", info.item);
        if (origin.startDragAndDrop(data, new View.DragShadowBuilder(shadowOf), info, 0) && info.from != DragInfo.DRAWER) {
            origin.setVisibility(View.INVISIBLE);
        }
    }

    @Override
    public void onStartDrag(AppRepository.App app, AppCell cell) {
        onIconLongPress(cell, app, () -> {
            startItemDrag(new DragInfo(app.component.flattenToString(), app, DragInfo.DRAWER, -1, -1, cell), cell.icon, cell);
            drawer.hideNow();
        });
    }

    /**
     * Long press on an app icon: when the app has shortcuts they pop up next to it and moving the
     * finger drags the icon; apps without shortcuts start dragging right away.
     */
    private void onIconLongPress(View cell, AppRepository.App app, Runnable startDrag) {
        List<ShortcutInfo> list = app == null ? Collections.emptyList() : deep.forActivity(app.component);
        if (list.isEmpty()) {
            startDrag.run();
            return;
        }
        cell.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (shortcutsPopup != null) shortcutsPopup.closeNow();
        shortcutsPopup = new ShortcutsPopup(this, list, deep, cell, new ShortcutsPopup.Listener() {
            @Override
            public void onLaunch(ShortcutInfo shortcut, View row) {
                if (!deep.launch(shortcut.getPackage(), shortcut.getId(), row)) {
                    Toast.makeText(LauncherActivity.this, Tr.t("바로가기를 열 수 없습니다"), Toast.LENGTH_SHORT).show();
                } else if (drawer.isOpen()) {
                    drawer.close();
                }
            }

            @Override
            public void onDrag(ShortcutInfo shortcut, View row, View icon) {
                startItemDrag(new DragInfo(HomeStore.shortcut(shortcut.getPackage(), shortcut.getId()), null, DragInfo.DRAWER, -1, -1, row), icon, row);
                if (drawer.isOpen()) drawer.hideNow();
            }

            @Override
            public void onClosed() {
                shortcutsPopup = null;
                pendingDrag = null;
            }
        });
        root.addView(shortcutsPopup, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pendingDrag = startDrag;
    }

    private void onWidgetLongPress(KeyWidgetHost.KeyWidgetView view) {
        int id = view.getAppWidgetId();
        for (int p = 0; p < homeStore.pageCount(); p++) {
            for (Map.Entry<Integer, String> e : homeStore.cells(p, columns()).entrySet()) {
                if (HomeStore.isWidget(e.getValue()) && HomeStore.widgetId(e.getValue()) == id) {
                    startItemDrag(new DragInfo(e.getValue(), null, DragInfo.HOME, p, e.getKey(), view), view, view);
                    return;
                }
                if (HomeStore.isStack(e.getValue()) && homeStore.stackWidgets(HomeStore.stackId(e.getValue())).contains(id)
                        && view.getParent() instanceof WidgetStackView) {
                    View stack = (View) view.getParent();
                    startItemDrag(new DragInfo(e.getValue(), null, DragInfo.HOME, p, e.getKey(), stack), stack, stack);
                    return;
                }
            }
        }
    }

    /** The widget stack under the start of a swipe, or null. */
    private WidgetStackView stackAt(MotionEvent e) {
        if (workspace.pageCount() == 0) return null;
        HomeGridView grid = workspace.currentGrid();
        int[] pos = new int[2];
        for (int i = 0; i < grid.getChildCount(); i++) {
            View v = grid.getChildAt(i);
            if (!(v instanceof WidgetStackView)) continue;
            v.getLocationOnScreen(pos);
            if (e.getRawX() >= pos[0] && e.getRawX() < pos[0] + v.getWidth() && e.getRawY() >= pos[1] && e.getRawY() < pos[1] + v.getHeight()) {
                return (WidgetStackView) v;
            }
        }
        return null;
    }

    private boolean onDrag(DragEvent e) {
        if (!(e.getLocalState() instanceof DragInfo)) {
            return false;
        }
        DragInfo info = (DragInfo) e.getLocalState();
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                dragStartX = e.getX();
                dragStartY = e.getY();
                dropBar.show(info.from != DragInfo.DRAWER && !LauncherPrefs.lockLayout(this), info.app != null);
                return true;
            case DragEvent.ACTION_DRAG_LOCATION:
                updateHover(info, e.getX(), e.getY());
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                clearHover();
                return true;
            case DragEvent.ACTION_DROP:
                return drop(info, e.getX(), e.getY());
            case DragEvent.ACTION_DRAG_ENDED:
                clearHover();
                dropBar.hide();
                info.origin.setVisibility(View.VISIBLE);
                handler.post(this::removeAutoAddedPage);
                return true;
            default:
                return true;
        }
    }

    /** Grid cell under a point given in root coordinates. */
    private int cellUnder(float x, float y) {
        HomeGridView grid = workspace.currentGrid();
        float gx = x - content.getLeft() - workspace.getLeft() - (grid.getLeft() - workspace.getScrollX());
        float gy = y - content.getTop() - workspace.getTop() - grid.getTop();
        return grid.cellAt(gx, gy);
    }

    /** Anchor (bottom-left cell) for an item centred under the finger, as the drag shadow is. */
    private int anchorFor(int cell, int spanX, int spanY) {
        if (cell < 0) return -1;
        int rows = workspace.currentGrid().rows();
        int row = Math.max(0, Math.min(rows - spanY, HomeStore.rowOf(cell) - (spanY - 1) / 2));
        int col = Math.max(0, Math.min(columns() - spanX, HomeStore.columnOf(cell) - (spanX - 1) / 2));
        return HomeStore.index(row, col);
    }

    private void updateHover(DragInfo info, float x, float y) {
        float edge = M3.dp(this, 26);
        int dir = x < edge ? -1 : x > root.getWidth() - edge ? 1 : 0;
        if (dir != flipDirection) {
            flipDirection = dir;
            handler.removeCallbacks(flipPage);
            if (dir != 0) handler.postDelayed(flipPage, 550);
        }
        int target = dropBar.targetAt(x, y);
        dropBar.setHover(target);
        if (target != DropTargetBar.NONE) {
            workspace.currentGrid().setHighlight(-1);
            setDockHover(-1);
            return;
        }
        int slot = info.app != null ? dockSlotAt(x, y) : -1;
        setDockHover(slot);
        int anchor = slot >= 0 ? -1 : anchorFor(cellUnder(x, y), info.spanX, info.spanY);
        workspace.currentGrid().setHighlight(anchor, info.spanX, info.spanY);
    }

    private void flipPageNow() {
        int current = workspace.currentPage();
        int target = current + flipDirection;
        if (flipDirection == 0 || target < 0) return;
        workspace.currentGrid().setHighlight(-1);
        if (target >= workspace.pageCount()) {
            if (homeStore.cells(current, columns()).isEmpty()) return;   // already on an empty last page
            autoAddedPage = workspace.pageCount();
            homeStore.setPageCount(workspace.pageCount() + 1);
            bindHome();
        }
        workspace.setCurrentPage(target, true);
        flipDirection = 0;
    }

    private void clearHover() {
        handler.removeCallbacks(flipPage);
        flipDirection = 0;
        dropBar.setHover(DropTargetBar.NONE);
        for (int i = 0; i < workspace.pageCount(); i++) workspace.page(i).setHighlight(-1);
        setDockHover(-1);
    }

    private int dockSlotAt(float x, float y) {
        float top = content.getTop() + dock.getTop(), bottom = top + dock.getHeight();
        if (y < top || y > bottom) {
            return -1;
        }
        for (int i = 0; i < dock.getChildCount(); i++) {
            View c = dock.getChildAt(i);
            float left = content.getLeft() + dock.getLeft() + c.getLeft();
            if (x >= left && x < left + c.getWidth()) {
                return i;
            }
        }
        return -1;
    }

    private void setDockHover(int slot) {
        if (slot == dockHover) {
            return;
        }
        if (dockHover >= 0 && dockHover < dock.getChildCount()) {
            dock.getChildAt(dockHover).setBackground(null);
        }
        dockHover = slot;
        if (slot >= 0 && slot < dock.getChildCount()) {
            GradientDrawable hl = new GradientDrawable();
            hl.setCornerRadius(M3.dp(this, 18));
            hl.setColor(0x2EFFFFFF);
            hl.setStroke(M3.dp(this, 1.5f), 0x99FFFFFF);
            dock.getChildAt(slot).setBackground(hl);
        }
    }

    /** Takes the dragged item out of where it came from (home cell or dock slot). */
    private void removeFromSource(DragInfo info) {
        if (info.from == DragInfo.HOME) {
            TreeMap<Integer, String> cells = homeStore.cells(info.page, columns());
            cells.remove(info.index);
            homeStore.save(info.page, cells);
        } else if (info.from == DragInfo.DOCK) {
            homeStore.setDockSlot(info.index, null);
        } else if (info.from == DragInfo.FOLDER) {
            List<String> apps = homeStore.folderApps(info.folderId);
            apps.remove(info.item);
            homeStore.setFolder(info.folderId, homeStore.folderName(info.folderId), apps);
            tidyFolder(info.folderId, info.page, info.index);
        }
    }

    /** A folder with one app left becomes that app; an empty folder disappears. */
    private void tidyFolder(int id, int page, int index) {
        List<String> apps = homeStore.folderApps(id);
        if (apps.size() > 1) return;
        TreeMap<Integer, String> cells = homeStore.cells(page, columns());
        if (!HomeStore.folder(id).equals(cells.get(index))) return;
        if (apps.size() == 1) cells.put(index, apps.get(0)); else cells.remove(index);
        homeStore.save(page, cells);
        homeStore.deleteFolder(id);
    }

    private boolean drop(DragInfo info, float x, float y) {
        int target = dropBar.targetAt(x, y);
        if (target == DropTargetBar.APP_INFO && info.app != null) {
            repository.openAppInfo(info.app);
            return true;
        }
        if (target == DropTargetBar.SHORTCUT && info.app != null) {
            startActivity(new Intent(this, ShortcutSettingsActivity.class).putExtra(ShortcutSettingsActivity.EXTRA_COMPONENT, info.item));
            return true;
        }
        if (target == DropTargetBar.EDIT && info.app != null) {
            AppEditDialog.show(this, repository, info.app, this::iconFor, () -> {
                bindHome();
                bindDock();
                drawer.refresh();
            });
            return true;
        }
        if (LauncherPrefs.lockLayout(this)) {
            Toast.makeText(this, Tr.t("홈 화면 레이아웃이 잠겨 있습니다 (설정 → 홈 화면)"), Toast.LENGTH_SHORT).show();
            return false;
        }
        if (target == DropTargetBar.REMOVE) {
            removeFromSource(info);
            if (HomeStore.isWidget(info.item)) {
                int id = HomeStore.widgetId(info.item);
                widgetHost.deleteAppWidgetId(id);
                widgetViews.remove(id);
            } else if (HomeStore.isFolder(info.item)) {
                homeStore.deleteFolder(HomeStore.folderId(info.item));
            } else if (HomeStore.isStack(info.item)) {
                for (int wid : homeStore.stackWidgets(HomeStore.stackId(info.item))) {
                    widgetHost.deleteAppWidgetId(wid);
                    widgetViews.remove(wid);
                }
                homeStore.deleteStack(HomeStore.stackId(info.item));
            } else if (HomeStore.isShortcut(info.item) && !onHomeAnywhere(info.item)) {
                deep.unpin(HomeStore.shortcutPackage(info.item), HomeStore.shortcutId(info.item));
            }
            bindHome();
            bindDock();
            return true;
        }
        int cols = columns();
        int slot = info.app != null ? dockSlotAt(x, y) : -1;
        if (slot >= 0) {
            String previous = homeStore.dock().get(slot);
            if (info.from == DragInfo.DOCK) {
                homeStore.setDockSlot(info.index, previous);               // swap within the dock
            } else if (info.from == DragInfo.HOME) {
                TreeMap<Integer, String> cells = homeStore.cells(info.page, cols);
                cells.remove(info.index);
                if (!previous.isEmpty()) cells.put(info.index, previous);  // swap with the home cell
                homeStore.save(info.page, cells);
            } else if (info.from == DragInfo.FOLDER) {
                removeFromSource(info);
            }
            homeStore.setDockSlot(slot, info.item);
            bindHome();
            bindDock();
            return true;
        }

        int page = workspace.currentPage();
        int rows = workspace.currentGrid().rows();
        int cell = cellUnder(x, y);
        int anchor = anchorFor(cell, info.spanX, info.spanY);
        if (anchor < 0) {
            return false;
        }
        TreeMap<Integer, String> cells = homeStore.cells(page, cols);
        boolean samePage = info.from == DragInfo.HOME && info.page == page;
        boolean nearStart = samePage && Math.hypot(x - dragStartX, y - dragStartY) < M3.dp(this, 24);
        if ((HomeStore.isWidget(info.item) || HomeStore.isStack(info.item)) && !nearStart) {
            // A widget dropped on another widget of the same size makes a stack (One UI style).
            int covering = HomeStore.anchorCovering(cells, cell);
            String other = covering >= 0 ? cells.get(covering) : null;
            if (other != null && (HomeStore.isWidget(other) || HomeStore.isStack(other)) && !(samePage && covering == info.index)
                    && HomeStore.spanX(other) == info.spanX && HomeStore.spanY(other) == info.spanY) {
                return stackOnto(info, page, covering, other);
            }
        }
        String under = cells.get(cell);
        if (info.app != null && under != null && !(samePage && cell == info.index) && !under.equals(info.item)
                && !(samePage && Math.hypot(x - dragStartX, y - dragStartY) < M3.dp(this, 24))
                && (HomeStore.isApp(under) || HomeStore.isFolder(under))) {
            return dropOnIcon(info, page, cell, under);
        }
        boolean inPlace = nearStart;
        if (inPlace) {
            if (HomeStore.isWidget(info.item) || HomeStore.isClock(info.item) || HomeStore.isStack(info.item)) {
                handler.post(() -> showResize(page, info.index, info.item));   // put back where it was: offer resizing
            }
            return true;
        }
        if (samePage) cells.remove(info.index);
        Set<Integer> occupied = HomeStore.occupied(cells, -1);
        String occupant = cells.get(cell);
        int place;
        if (HomeStore.fits(occupied, anchor, info.spanX, info.spanY, rows, cols)) {
            place = anchor;
        } else if (samePage && info.spanX == 1 && info.spanY == 1 && occupant != null && HomeStore.isApp(occupant)) {
            cells.remove(cell);                                            // swap two app icons
            cells.put(info.index, occupant);
            place = cell;
        } else if (info.from == DragInfo.DOCK && occupant != null && HomeStore.isApp(occupant) && info.spanX == 1) {
            homeStore.setDockSlot(info.index, occupant);                   // swap with the dock
            cells.remove(cell);
            place = cell;
        } else {
            place = HomeStore.nearestFree(occupied, anchor, info.spanX, info.spanY, rows, cols);
        }
        if (place < 0) {
            Toast.makeText(this, Tr.t("이 페이지에 빈 공간이 부족합니다"), Toast.LENGTH_SHORT).show();
            return false;
        }
        if (info.from == DragInfo.HOME && !samePage) {
            removeFromSource(info);
        } else if (info.from == DragInfo.DOCK && info.item.equals(homeStore.dock().get(info.index))) {
            homeStore.setDockSlot(info.index, null);   // moved out of the dock (not swapped)
        } else if (info.from == DragInfo.DRAWER) {
            // One icon per app: an icon already elsewhere on the home screen moves here.
            for (int p = 0; p < homeStore.pageCount(); p++) {
                if (p == page) continue;
                TreeMap<Integer, String> other = homeStore.cells(p, cols);
                if (other.values().remove(info.item)) homeStore.save(p, other);
            }
            cells.values().remove(info.item);
        }
        cells.put(place, info.item);
        homeStore.save(page, cells);
        if (HomeStore.isShortcut(info.item) && info.from == DragInfo.DRAWER) {
            deep.pin(HomeStore.shortcutPackage(info.item), HomeStore.shortcutId(info.item));   // keep it once it's on the home screen
        }
        bindHome();
        bindDock();
        return true;
    }

    private boolean onHomeAnywhere(String item) {
        for (int p = 0; p < homeStore.pageCount(); p++) {
            if (homeStore.cells(p, columns()).containsValue(item)) return true;
        }
        return false;
    }

    /** Puts the dragged widget (or stack) into the widget or stack at {@code anchor}. */
    private boolean stackOnto(DragInfo info, int page, int anchor, String target) {
        List<Integer> ids = HomeStore.isStack(target) ? homeStore.stackWidgets(HomeStore.stackId(target))
                : new ArrayList<>(Collections.singletonList(HomeStore.widgetId(target)));
        if (HomeStore.isStack(info.item)) {
            ids.addAll(homeStore.stackWidgets(HomeStore.stackId(info.item)));
            homeStore.deleteStack(HomeStore.stackId(info.item));
        } else {
            ids.add(HomeStore.widgetId(info.item));
        }
        int id;
        if (HomeStore.isStack(target)) {
            id = HomeStore.stackId(target);
            homeStore.setStack(id, ids);
        } else {
            id = homeStore.newStack(ids);
        }
        removeFromSource(info);
        TreeMap<Integer, String> cells = homeStore.cells(page, columns());
        cells.put(anchor, HomeStore.stack(id, HomeStore.spanX(target), HomeStore.spanY(target)));
        homeStore.save(page, cells);
        bindHome();
        Toast.makeText(this, Tr.t("위젯 스택: 위아래로 쓸어 넘깁니다"), Toast.LENGTH_SHORT).show();
        return true;
    }

    /** Takes a stack apart: its widgets go to free spots (this page first). */
    private void splitStack(int page, int anchor, String item) {
        TreeMap<Integer, String> cells = homeStore.cells(page, columns());
        if (!item.equals(cells.get(anchor))) return;
        cells.remove(anchor);
        homeStore.save(page, cells);
        int sx = HomeStore.spanX(item), sy = HomeStore.spanY(item);
        List<Integer> ids = homeStore.stackWidgets(HomeStore.stackId(item));
        homeStore.deleteStack(HomeStore.stackId(item));
        int rows = workspace.currentGrid().rows();
        for (int wid : ids) homeStore.placeAnywhere(HomeStore.widget(wid, sx, sy), sx, sy, rows, columns(), page);
        bindHome();
    }

    /** An app dropped on an app makes a folder; dropped on a folder, it goes in. */
    private boolean dropOnIcon(DragInfo info, int page, int cell, String under) {
        List<String> apps;
        int id;
        if (HomeStore.isFolder(under)) {
            id = HomeStore.folderId(under);
            apps = homeStore.folderApps(id);
            if (info.from == DragInfo.FOLDER && info.folderId == id) return false;
            if (!apps.contains(info.item)) apps.add(info.item);
            homeStore.setFolder(id, homeStore.folderName(id), apps);
        } else {
            apps = new ArrayList<>();
            apps.add(under);
            apps.add(info.item);
            id = homeStore.newFolder("", apps);
        }
        if (info.from != DragInfo.DRAWER) {
            removeFromSource(info);
        }
        TreeMap<Integer, String> cells = homeStore.cells(page, columns());
        cells.put(cell, HomeStore.folder(id));
        homeStore.save(page, cells);
        bindHome();
        bindDock();
        return true;
    }

    // ----- Folders -----

    private List<AppRepository.App> folderApps(int id) {
        List<AppRepository.App> out = new ArrayList<>();
        for (String c : homeStore.folderApps(id)) {
            AppRepository.App app = repository.find(c);
            if (app != null) out.add(app);
        }
        return out;
    }

    private Drawable folderIcon(List<AppRepository.App> apps) {
        List<Drawable> icons = new ArrayList<>();
        for (int i = 0; i < Math.min(4, apps.size()); i++) icons.add(iconFor(apps.get(i)));
        return new FolderIconDrawable(icons, 0x66FFFFFF);
    }

    private void showFolder(int id, int page, int index) {
        closeOverlays();
        openFolder = new FolderView(this, homeStore.folderName(id), folderApps(id), new FolderView.Icons() {
            @Override public Drawable iconFor(AppRepository.App app) { return LauncherActivity.this.iconFor(app); }
            @Override public boolean hasDot(AppRepository.App app) { return LauncherActivity.this.hasDot(app); }
        }, new FolderView.Listener() {
            @Override
            public void onLaunch(AppRepository.App app, View source) {
                launchApp(app, source);
                if (openFolder != null) openFolder.close();
            }

            @Override
            public void onDragOut(AppRepository.App app, AppCell cell) {
                if (LauncherPrefs.lockLayout(LauncherActivity.this)) return;
                startItemDrag(new DragInfo(app.component.flattenToString(), app, DragInfo.FOLDER, page, index, id, cell), cell.icon, cell);
                if (openFolder != null) openFolder.closeNow();
            }

            @Override
            public void onRename(String name) {
                homeStore.setFolder(id, name, homeStore.folderApps(id));
                bindHome();
            }

            @Override
            public void onClosed() {
                openFolder = null;
            }
        });
        root.addView(openFolder, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** Closes an open folder, popup widget or resize frame; true if something was open. */
    private boolean closeOverlays() {
        boolean any = false;
        if (shortcutsPopup != null) {
            shortcutsPopup.close();
            any = true;
        }
        if (productivity != null) {
            productivity.close();
            any = true;
        }
        if (editMode) {
            exitEditMode(true);
            any = true;
        }
        if (openFolder != null) {
            openFolder.close();
            any = true;
        }
        if (popupWidget != null) {
            closePopupWidget();
            any = true;
        }
        if (resizeFrame != null) {
            resizeFrame.finish();
            resizeFrame = null;
            any = true;
        }
        return any;
    }

    // ----- Widget resizing -----

    private void showResize(int page, int anchor, String item) {
        if (page != workspace.currentPage()) return;
        HomeGridView grid = workspace.currentGrid();
        int cols = grid.columns(), rows = grid.rows();
        int minX = 1, minY = 1, maxY = rows;
        boolean horizontal = true, vertical = true;
        if (HomeStore.isClock(item)) {
            minX = Math.min(3, cols);
            minY = 2;
            maxY = 3;
        } else {
            int wid = HomeStore.isStack(item) ? firstOrMinus(homeStore.stackWidgets(HomeStore.stackId(item))) : HomeStore.widgetId(item);
            AppWidgetProviderInfo info = widgetManager.getAppWidgetInfo(wid);
            if (info == null) return;
            horizontal = (info.resizeMode & AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0;
            vertical = (info.resizeMode & AppWidgetProviderInfo.RESIZE_VERTICAL) != 0;
            if (!horizontal && !vertical) {
                Toast.makeText(this, Tr.t("이 위젯은 크기를 바꿀 수 없습니다"), Toast.LENGTH_SHORT).show();
                return;
            }
            float cw = Math.max(1, grid.cellWidthPx()), ch = Math.max(1, grid.cellHeight());
            minX = Math.max(1, (int) Math.ceil(Math.max(1, info.minResizeWidth) / cw));
            minY = Math.max(1, (int) Math.ceil(Math.max(1, info.minResizeHeight) / ch));
        }
        TreeMap<Integer, String> cells = homeStore.cells(page, cols);
        float ox = content.getLeft() + workspace.getLeft() + (grid.getLeft() - workspace.getScrollX());
        float oy = content.getTop() + workspace.getTop() + grid.getTop();
        resizeFrame = new ResizeFrame(this, grid, ox, oy, anchor, HomeStore.spanX(item), HomeStore.spanY(item),
                HomeStore.occupied(cells, anchor), minX, minY, maxY, horizontal, vertical, (newAnchor, sx, sy) -> {
                    TreeMap<Integer, String> now = homeStore.cells(page, cols);
                    now.remove(anchor);
                    now.put(newAnchor, HomeStore.resized(item, sx, sy));
                    homeStore.save(page, now);
                    resizeFrame = null;
                    bindHome();
                });
        root.addView(resizeFrame, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (HomeStore.isStack(item)) {
            Snackbar.make(root, Tr.t("위젯 스택 · 점을 끌어 크기 바꾸기"), Snackbar.LENGTH_LONG)
                    .setAction(Tr.t("스택 나누기"), v -> {
                        if (resizeFrame != null) {
                            root.removeView(resizeFrame);
                            resizeFrame = null;
                        }
                        splitStack(page, anchor, item);
                    })
                    .show();
        } else {
            Toast.makeText(this, Tr.t("모서리 점을 끌어 크기를 바꾸고, 바깥을 누르면 끝납니다"), Toast.LENGTH_SHORT).show();
        }
    }

    private static int firstOrMinus(List<Integer> list) {
        return list.isEmpty() ? -1 : list.get(0);
    }

    // ----- Popup widgets (BlackBerry style) -----

    private List<AppWidgetProviderInfo> providersFor(String packageName) {
        List<AppWidgetProviderInfo> list = providers.get(packageName);
        if (list == null) {
            list = widgetManager.getInstalledProvidersForPackage(packageName, Process.myUserHandle());
            providers.put(packageName, list);
        }
        return list;
    }

    private boolean hasPopup(AppRepository.App app) {
        return LauncherPrefs.popupWidgets(this) && !providersFor(app.component.getPackageName()).isEmpty();
    }

    /** Home or dock icon under the start of a swipe that has a popup widget, or null. */
    private AppCell popupTargetAt(MotionEvent e) {
        if (e == null || !LauncherPrefs.popupWidgets(this)) return null;
        List<View> candidates = new ArrayList<>();
        HomeGridView grid = workspace.currentGrid();
        for (int i = 0; i < grid.getChildCount(); i++) candidates.add(grid.getChildAt(i));
        for (int i = 0; i < dock.getChildCount(); i++) {
            View slot = dock.getChildAt(i);
            if (slot instanceof FrameLayout && ((FrameLayout) slot).getChildCount() > 0) candidates.add(((FrameLayout) slot).getChildAt(0));
        }
        int[] pos = new int[2];
        for (View v : candidates) {
            if (!(v instanceof AppCell) || ((AppCell) v).app() == null) continue;
            v.getLocationOnScreen(pos);
            if (e.getRawX() >= pos[0] && e.getRawX() < pos[0] + v.getWidth() && e.getRawY() >= pos[1] && e.getRawY() < pos[1] + v.getHeight()) {
                return hasPopup(((AppCell) v).app()) ? (AppCell) v : null;
            }
        }
        return null;
    }

    private void showPopupWidget(AppRepository.App app, View anchor) {
        String pkg = app.component.getPackageName();
        int id = homeStore.popupWidget(pkg);
        if (id >= 0 && widgetManager.getAppWidgetInfo(id) != null) {
            openPopupWidget(app, id, anchor);
            return;
        }
        List<AppWidgetProviderInfo> list = providersFor(pkg);
        if (list.isEmpty()) return;
        if (list.size() == 1) {
            bindPopupWidget(app, list.get(0), anchor);
            return;
        }
        WidgetPicker.chooseFor(this, app.label, list, columns(), this::spanFor, info -> bindPopupWidget(app, info, anchor));
    }

    /** "다른 위젯": drop the current popup widget and choose another of the app's widgets. */
    private void switchPopupWidget(AppRepository.App app, int oldId, View anchor) {
        closePopupWidget();
        String pkg = app.component.getPackageName();
        WidgetPicker.chooseFor(this, app.label, providersFor(pkg), columns(), this::spanFor, info -> {
            widgetHost.deleteAppWidgetId(oldId);
            widgetViews.remove(oldId);
            homeStore.setPopupWidget(pkg, -1);
            bindPopupWidget(app, info, anchor);
        });
    }

    /** Tells a widget its size whenever it changes, so it picks the right layout (not its smallest, text-only one). */
    private void watchWidgetSize(int id, AppWidgetHostView v) {
        if (!sizedWidgets.add(id)) return;
        v.addOnLayoutChangeListener((vv, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) {
                float d = getResources().getDisplayMetrics().density;
                float w = (r - l) / d, h = (b - t) / d;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    v.updateAppWidgetSize(new Bundle(), java.util.Collections.singletonList(new android.util.SizeF(w, h)));
                } else {
                    v.updateAppWidgetSize(null, Math.round(w), Math.round(h), Math.round(w), Math.round(h));
                }
            }
        });
    }

    private void bindPopupWidget(AppRepository.App app, AppWidgetProviderInfo info, View anchor) {
        pendingPopupApp = app;
        pendingPopupAnchor = anchor;
        pendingWidget = info;
        pendingWidgetId = widgetHost.allocateAppWidgetId();
        if (widgetManager.bindAppWidgetIdIfAllowed(pendingWidgetId, info.getProfile(), info.provider, null)) {
            configureOrPlaceWidget();
        } else {
            bindWidget.launch(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.getProfile()));
        }
    }

    private void openPopupWidget(AppRepository.App app, int id, View anchor) {
        closeOverlays();
        AppWidgetProviderInfo info = widgetManager.getAppWidgetInfo(id);
        if (info == null) return;
        popupWidget = new FrameLayout(this);
        popupWidget.setBackgroundColor(0x4D000000);
        popupWidget.setClickable(true);
        popupWidget.setOnClickListener(v -> closePopupWidget());

        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(M3.dp(this, 24));
        card.setCardElevation(M3.dp(this, 4));
        card.setStrokeWidth(0);
        card.setCardBackgroundColor(M3.color(this, R.attr.colorSurfaceContainer));
        card.setClickable(true);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(M3.dp(this, 16), M3.dp(this, 6), M3.dp(this, 4), 0);
        ImageView appIcon = new ImageView(this);
        appIcon.setImageDrawable(iconFor(app));
        head.addView(appIcon, new LinearLayout.LayoutParams(M3.dp(this, 24), M3.dp(this, 24)));
        TextView name = M3.textView(this, app.label, R.attr.textAppearanceTitleSmall, R.attr.colorOnSurface);
        name.setPadding(M3.dp(this, 10), 0, 0, 0);
        head.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        com.google.android.material.button.MaterialButton toHome =
                new com.google.android.material.button.MaterialButton(this, null, R.attr.borderlessButtonStyle);
        toHome.setText(Tr.t("홈에 두기"));
        toHome.setOnClickListener(v -> {
            int[] span = spanFor(info);
            AppWidgetHostView view = widgetViews.get(id);
            if (view != null && view.getParent() != null) ((ViewGroup) view.getParent()).removeView(view);
            homeStore.setPopupWidget(app.component.getPackageName(), -1);   // the next swipe makes a new one
            placeAnywhere(HomeStore.widget(id, span[0], span[1]), span[0], span[1], true);
            closePopupWidget();
            bindHome();
        });
        head.addView(toHome);
        if (providersFor(app.component.getPackageName()).size() > 1) {
            com.google.android.material.button.MaterialButton other =
                    new com.google.android.material.button.MaterialButton(this, null, R.attr.borderlessButtonStyle);
            other.setText(Tr.t("다른 위젯"));
            other.setOnClickListener(v -> switchPopupWidget(app, id, anchor));
            head.addView(other, 2);
        }
        box.addView(head);

        AppWidgetHostView view = widgetViews.get(id);
        if (view == null) {
            view = widgetHost.createView(getApplicationContext(), id, info);
            widgetViews.put(id, view);
        } else if (view.getParent() != null) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        watchWidgetSize(id, view);
        int[] span = spanFor(info);
        HomeGridView grid = workspace.currentGrid();
        int height = Math.min(Math.round(root.getHeight() * 0.45f), Math.max(M3.dp(this, 110), span[1] * grid.cellHeight()));
        box.addView(view, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
        card.addView(box);

        int[] a = new int[2];
        anchor.getLocationInWindow(a);
        int cardHeight = height + M3.dp(this, 48);
        int top = Math.max(content.getPaddingTop() + M3.dp(this, 8), a[1] - cardHeight - M3.dp(this, 8));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        lp.setMargins(M3.dp(this, 12), top, M3.dp(this, 12), 0);
        popupWidget.addView(card, lp);
        root.addView(popupWidget, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        popupWidget.setAlpha(0f);
        card.setTranslationY(M3.dp(this, 24));
        popupWidget.animate().alpha(1f).setDuration(160).start();
        card.animate().translationY(0).setDuration(220).start();
    }

    private void closePopupWidget() {
        FrameLayout p = popupWidget;
        popupWidget = null;
        if (p != null) {
            p.animate().alpha(0f).setDuration(140).withEndAction(() -> root.removeView(p)).start();
        }
    }

    /**
     * A page that dragging to the screen edge added is removed again when nothing was dropped on it.
     * Pages added in edit mode stay, even when empty (as in One UI); delete them in edit mode.
     */
    private void removeAutoAddedPage() {
        int page = autoAddedPage;
        autoAddedPage = -1;
        if (page > 0 && page == homeStore.pageCount() - 1 && homeStore.cells(page, columns()).isEmpty()
                && workspace.currentPage() != page) {
            homeStore.setPageCount(page);
            bindHome();
        }
    }

    // ----- Widgets -----

    private int[] spanFor(AppWidgetProviderInfo info) {
        HomeGridView grid = workspace.currentGrid();
        int cols = columns(), rows = Math.max(grid.rows(), 4);
        int sx, sy;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            sx = info.targetCellWidth;
            sy = info.targetCellHeight;
        } else {
            float cw = grid.cellWidthPx() > 1 ? grid.cellWidthPx() : getResources().getDisplayMetrics().widthPixels / (float) cols;
            float ch = grid.cellHeight();
            sx = (int) Math.ceil(info.minWidth / cw);
            sy = (int) Math.ceil(info.minHeight / ch);
        }
        return new int[] {Math.max(1, Math.min(cols, sx)), Math.max(1, Math.min(rows, sy))};
    }

    private void showWidgetPicker() {
        WidgetPicker.show(this, !hasClock(), columns(), this::spanFor, new WidgetPicker.Listener() {
            @Override
            public void onPickClock() {
                placeAnywhere(HomeStore.clock(columns(), 2), columns(), 2, true);
                bindHome();
            }

            @Override
            public void onPickWidget(AppWidgetProviderInfo info) {
                bindNewWidget(info, null);
            }
        });
    }

    /** Where the widget being added goes ({page, cell} of a box left by a backup); null = any free spot. */
    private int[] pendingSpot;

    /** Gets a new widget of this kind, asking Android's permission the first time, and then places it. */
    private void bindNewWidget(AppWidgetProviderInfo info, int[] spot) {
        pendingPopupApp = null;
        pendingSpot = spot;
        pendingWidget = info;
        pendingWidgetId = widgetHost.allocateAppWidgetId();
        if (widgetManager.bindAppWidgetIdIfAllowed(pendingWidgetId, info.getProfile(), info.provider, null)) {
            configureOrPlaceWidget();
        } else {
            bindWidget.launch(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.getProfile()));
        }
    }

    private void configureOrPlaceWidget() {
        if (pendingWidget != null && pendingWidget.configure != null) {
            try {
                widgetHost.startAppWidgetConfigureActivityForResult(this, pendingWidgetId, 0, REQ_CONFIGURE_WIDGET, null);
                return;
            } catch (ActivityNotFoundException | SecurityException e) {
                // Place it unconfigured.
            }
        }
        placePendingWidget();
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CONFIGURE_WIDGET) {
            if (resultCode == RESULT_OK) placePendingWidget(); else cancelPendingWidget();
        }
    }

    private void placePendingWidget() {
        if (pendingWidget == null || pendingWidgetId < 0) return;
        if (pendingPopupApp != null) {
            homeStore.setPopupWidget(pendingPopupApp.component.getPackageName(), pendingWidgetId);
            AppRepository.App app = pendingPopupApp;
            View anchor = pendingPopupAnchor;
            int id = pendingWidgetId;
            pendingPopupApp = null;
            pendingPopupAnchor = null;
            pendingWidget = null;
            pendingWidgetId = -1;
            openPopupWidget(app, id, anchor);
            return;
        }
        int[] spot = pendingSpot;
        pendingSpot = null;
        if (spot != null) {
            TreeMap<Integer, String> cells = homeStore.cells(spot[0], columns());
            String box = cells.get(spot[1]);
            if (box != null && HomeStore.isLost(box)) {
                cells.put(spot[1], HomeStore.widget(pendingWidgetId, HomeStore.spanX(box), HomeStore.spanY(box)));
                homeStore.save(spot[0], cells);
                pendingWidget = null;
                pendingWidgetId = -1;
                bindHome();
                return;
            }
        }
        int[] span = spanFor(pendingWidget);
        placeAnywhere(HomeStore.widget(pendingWidgetId, span[0], span[1]), span[0], span[1], true);
        pendingWidget = null;
        pendingWidgetId = -1;
        bindHome();
    }

    private void cancelPendingWidget() {
        if (pendingWidgetId >= 0) widgetHost.deleteAppWidgetId(pendingWidgetId);
        pendingPopupApp = null;
        pendingPopupAnchor = null;
        pendingSpot = null;
        pendingWidget = null;
        pendingWidgetId = -1;
    }

    // ----- Launching -----

    private void launchApp(AppRepository.App app, View source) {
        String comp = app.component.flattenToString();
        if (visibility.isProtected(comp)) {
            Unlock.then(this, "'" + app.label + Tr.t("' 열기"), () -> doLaunch(app, source));
        } else {
            doLaunch(app, source);
        }
    }

    private void doLaunch(AppRepository.App app, View source) {
        usage.recordLaunch(app.component.flattenToString());
        repository.launch(app, source);
    }

    private void openDrawer(String query, boolean focus) {
        drawer.open(query, focus || LauncherPrefs.drawerSearchFocus(this));
    }

    // ----- Menus -----

    // ----- Edit mode -----

    private void goToDefaultPage() {
        workspace.setCurrentPage(Math.min(LauncherPrefs.defaultPage(this), workspace.pageCount() - 1), true);
    }

    /** Long-press an empty spot: the pages shrink so they can be added, deleted or made the default (One UI / Pixel style). */
    private void enterEditMode() {
        if (editMode || drawer.isOpen()) return;
        closeOverlays();
        editMode = true;
        workspace.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        workspace.setAddPageView(LauncherPrefs.lockLayout(this) ? null : addPageView);
        workspace.setEditing(true);
        // Shrink around a point chosen so the page actions fit above the page.
        float pivotY = Math.min(workspace.getHeight(), M3.dp(this, 62) / EDIT_SHRINK);
        workspace.setPivotX(workspace.getWidth() / 2f);
        workspace.setPivotY(pivotY);
        float pageTop = content.getTop() + workspace.getTop() + pivotY * EDIT_SHRINK;
        editHeader.setTranslationY(Math.max(0, pageTop - M3.dp(this, 56)));
        editHeader.setVisibility(View.VISIBLE);
        editBar.setVisibility(View.VISIBLE);
        edgeHandle.setVisibility(View.GONE);
        // A tap beside the pages (above, below, in the dock area) ends edit mode.
        content.setOnClickListener(v -> exitEditMode(true));
        updateEditHeader();
        animateEdit(1f);
    }

    private void exitEditMode(boolean animate) {
        if (!editMode) return;
        editMode = false;
        content.setOnClickListener(null);
        content.setClickable(false);
        if (animate) {
            animateEdit(0f);
        } else {
            if (editAnim != null) editAnim.cancel();
            applyEdit(0f);
            finishEditExit();
        }
    }

    private void animateEdit(float target) {
        if (editAnim != null) editAnim.cancel();
        float from = workspace.getScaleX() >= 1f ? 0f : (1f - workspace.getScaleX()) / EDIT_SHRINK;
        editAnim = ValueAnimator.ofFloat(from, target);
        editAnim.setDuration(240);
        editAnim.setInterpolator(new DecelerateInterpolator(1.5f));
        editAnim.addUpdateListener(a -> applyEdit((float) a.getAnimatedValue()));
        editAnim.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!cancelled && target == 0f) finishEditExit();
            }
        });
        editAnim.start();
    }

    /** 0 = normal home screen, 1 = edit mode. */
    private void applyEdit(float t) {
        float scale = 1f - EDIT_SHRINK * t;
        workspace.setScaleX(scale);
        workspace.setScaleY(scale);
        workspace.setEditProgress(t);
        dock.setAlpha(1f - t);
        searchPill.setAlpha(1f - t);
        // Hidden views take no touches, so the dock and search bar can't be used under the edit bar.
        int hide = t >= 1f ? View.INVISIBLE : View.VISIBLE;
        if (dockShown()) dock.setVisibility(hide);
        searchPill.setVisibility(hide);
        editBar.setAlpha(t);
        editBar.setTranslationY((1f - t) * M3.dp(this, 32));
        editHeader.setAlpha(t);
    }

    private void finishEditExit() {
        workspace.setEditing(false);
        editBar.setVisibility(View.GONE);
        editHeader.setVisibility(View.GONE);
        dock.setVisibility(dockShown() ? View.VISIBLE : View.GONE);
        searchPill.setVisibility(View.VISIBLE);
        updateEdgeHandle();
    }

    private boolean dockShown() {
        return LauncherPrefs.dockCount(this) > 0;
    }

    /** Above the page: make it the default page, delete it. Hidden on the add-page card. */
    private void updateEditHeader() {
        int page = workspace.currentPage();
        boolean addCard = page >= workspace.pageCount();
        editHeader.setVisibility(addCard ? View.INVISIBLE : View.VISIBLE);
        boolean isDefault = page == Math.min(LauncherPrefs.defaultPage(this), workspace.pageCount() - 1);
        editHomeChip.setText(isDefault ? Tr.t("기본 페이지") : Tr.t("기본 페이지로"));
        editHomeChip.setSelected(isDefault);
        editHomeChip.setBackground(chipBackground(isDefault));
        editHomeChip.setContentDescription(isDefault ? Tr.t("이 페이지가 기본 페이지입니다") : Tr.t("이 페이지를 기본 페이지로 정하기"));
        editDelete.setVisibility(workspace.pageCount() > 1 && !LauncherPrefs.lockLayout(this) ? View.VISIBLE : View.GONE);
    }

    private GradientDrawable chipBackground(boolean filled) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(M3.dp(this, 20));
        if (filled) {
            bg.setColor(0xFFFFFFFF);
        } else {
            bg.setColor(0x33000000);
            bg.setStroke(M3.dp(this, 1.5f), 0xCCFFFFFF);
        }
        return bg;
    }

    private LinearLayout buildEditHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER);
        editHomeChip = new TextView(this);
        editHomeChip.setGravity(Gravity.CENTER_VERTICAL);
        editHomeChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        editHomeChip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        editHomeChip.setPadding(M3.dp(this, 14), 0, M3.dp(this, 16), 0);
        editHomeChip.setCompoundDrawablePadding(M3.dp(this, 8));
        Drawable home = getDrawable(io.github.moooooomin.key2.common.R.drawable.ic_m3_home);
        if (home != null) {
            home = home.mutate();
            home.setBounds(0, 0, M3.dp(this, 18), M3.dp(this, 18));
            editHomeChip.setCompoundDrawablesRelative(home, null, null, null);
        }
        ColorStateList chipColor = new ColorStateList(new int[][] {{android.R.attr.state_selected}, {}},
                new int[] {0xFF1B1C1E, 0xFFFFFFFF});
        editHomeChip.setTextColor(chipColor);
        editHomeChip.setCompoundDrawableTintList(chipColor);
        editHomeChip.setOnClickListener(v -> {
            int page = workspace.currentPage();
            if (page >= workspace.pageCount()) return;
            LauncherPrefs.get(this).edit().putInt(LauncherPrefs.DEFAULT_PAGE, page).apply();
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            updateEditHeader();
        });
        header.addView(editHomeChip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, M3.dp(this, 40)));

        editDelete = new ImageButton(this);
        editDelete.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_delete);
        editDelete.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        GradientDrawable round = new GradientDrawable();
        round.setShape(GradientDrawable.OVAL);
        round.setColor(0x33000000);
        round.setStroke(M3.dp(this, 1.5f), 0xCCFFFFFF);
        editDelete.setBackground(round);
        editDelete.setContentDescription(Tr.t("이 페이지 삭제"));
        editDelete.setOnClickListener(v -> requestDeletePage(workspace.currentPage()));
        LinearLayout.LayoutParams del = new LinearLayout.LayoutParams(M3.dp(this, 40), M3.dp(this, 40));
        del.setMarginStart(M3.dp(this, 12));
        header.addView(editDelete, del);
        return header;
    }

    /** Wallpaper, theme, widgets and home settings, as along the bottom of One UI / Pixel edit mode. */
    private LinearLayout buildEditBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        bar.addView(editAction(io.github.moooooomin.key2.common.R.drawable.ic_m3_image, Tr.t("배경화면"), v ->
                startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), Tr.t("배경화면")))));
        bar.addView(editAction(io.github.moooooomin.key2.common.R.drawable.ic_m3_palette, Tr.t("테마"), v ->
                startActivity(new Intent(this, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_SECTION, SettingsActivity.SECTION_THEME))));
        bar.addView(editAction(io.github.moooooomin.key2.common.R.drawable.ic_m3_grid, Tr.t("위젯"), v -> {
            if (LauncherPrefs.lockLayout(this)) {
                Toast.makeText(this, Tr.t("홈 화면 레이아웃이 잠겨 있습니다 · 설정에서 풀 수 있습니다"), Toast.LENGTH_SHORT).show();
                return;
            }
            exitEditMode(true);
            showWidgetPicker();
        }));
        bar.addView(editAction(io.github.moooooomin.key2.common.R.drawable.ic_m3_settings, Tr.t("홈 화면 설정"), v -> onOpenSettings()));
        return bar;
    }

    private View editAction(int icon, String label, View.OnClickListener click) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(0, M3.dp(this, 6), 0, M3.dp(this, 6));
        TypedValue ripple = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true);
        item.setBackgroundResource(ripple.resourceId);
        ImageView image = new ImageView(this);
        image.setImageResource(icon);
        image.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        int pad = M3.dp(this, 13);
        image.setPadding(pad, pad, pad, pad);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0x40000000);
        circle.setStroke(M3.dp(this, 1), 0x66FFFFFF);
        image.setBackground(circle);
        item.addView(image, new LinearLayout.LayoutParams(M3.dp(this, 50), M3.dp(this, 50)));
        TextView text = new TextView(this);
        text.setText(label);
        styleOnWallpaper(text, 13);
        text.setPadding(0, M3.dp(this, 6), 0, 0);
        item.addView(text);
        item.setContentDescription(label);
        item.setOnClickListener(click);
        item.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return item;
    }

    /** Edit mode "+" card: an empty page after the last one. */
    private void addPage() {
        if (LauncherPrefs.lockLayout(this)) return;
        homeStore.setPageCount(homeStore.pageCount() + 1);
        bindHome();
        workspace.setCurrentPage(homeStore.pageCount() - 1, true);
        updateEditHeader();
    }

    private void requestDeletePage(int page) {
        if (page < 0 || page >= homeStore.pageCount() || homeStore.pageCount() <= 1) return;
        TreeMap<Integer, String> cells = homeStore.cells(page, columns());
        if (cells.isEmpty()) {
            deletePage(page);
            return;
        }
        int apps = 0, widgets = 0, folders = 0;
        for (String item : cells.values()) {
            if (HomeStore.isFolder(item)) folders++;
            else if (HomeStore.isWidget(item) || HomeStore.isClock(item) || HomeStore.isStack(item) || HomeStore.isLost(item)) widgets++;
            else apps++;
        }
        StringBuilder what = new StringBuilder();
        if (apps > 0) what.append(Tr.t("앱 ")).append(apps).append(Tr.t("개"));
        if (folders > 0) what.append(what.length() > 0 ? " · " : "").append(Tr.t("폴더 ")).append(folders).append(Tr.t("개"));
        if (widgets > 0) what.append(what.length() > 0 ? " · " : "").append(Tr.t("위젯 ")).append(widgets).append(Tr.t("개"));
        new MaterialAlertDialogBuilder(this)
                .setTitle(Tr.t("이 페이지를 삭제할까요?"))
                .setMessage(what + Tr.t("가 홈 화면에서 빠집니다. 앱은 앱 서랍에 그대로 남습니다."))
                .setPositiveButton(Tr.t("삭제"), (d, w) -> deletePage(page))
                .setNegativeButton(Tr.t("취소"), null)
                .show();
    }

    private void deletePage(int page) {
        for (String item : homeStore.cells(page, columns()).values()) {
            if (HomeStore.isWidget(item)) {
                widgetHost.deleteAppWidgetId(HomeStore.widgetId(item));
                widgetViews.remove(HomeStore.widgetId(item));
            } else if (HomeStore.isStack(item)) {
                for (int wid : homeStore.stackWidgets(HomeStore.stackId(item))) {
                    widgetHost.deleteAppWidgetId(wid);
                    widgetViews.remove(wid);
                }
                homeStore.deleteStack(HomeStore.stackId(item));
            } else if (HomeStore.isFolder(item)) {
                homeStore.deleteFolder(HomeStore.folderId(item));
            }
        }
        homeStore.deletePage(page, columns());
        LauncherPrefs.get(this).edit()
                .putInt(LauncherPrefs.DEFAULT_PAGE, HomeStore.pageAfterDelete(LauncherPrefs.defaultPage(this), page))
                .apply();
        autoAddedPage = -1;
        bindHome();
        workspace.setCurrentPage(Math.min(page, homeStore.pageCount() - 1), false);
        if (editMode) updateEditHeader();
    }

    @Override
    public void onLaunch(AppRepository.App app, View source) {
        launchApp(app, source);
        drawer.close();
    }

    @Override
    public void onOpenSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    @Override
    public void onOpen() {
        updateWeatherPaused();
    }

    @Override
    public void onClose() {
        updateWeatherPaused();
    }

    // ----- Notification dots -----

    @Override
    public void onDotsChanged() {
        for (int p = 0; p < workspace.pageCount(); p++) {
            HomeGridView grid = workspace.page(p);
            for (int i = 0; i < grid.getChildCount(); i++) {
                View v = grid.getChildAt(i);
                if (!(v instanceof AppCell)) continue;
                AppCell cell = (AppCell) v;
                if (cell.app() != null) {
                    cell.setBadge(dotCount(cell.app()));
                } else if (cell.folder() >= 0) {
                    int count = 0;
                    for (AppRepository.App a : folderApps(cell.folder())) count += dotCount(a);
                    cell.setBadge(count);
                }
            }
        }
        for (int i = 0; i < dock.getChildCount(); i++) {
            View slot = dock.getChildAt(i);
            if (slot instanceof FrameLayout && ((FrameLayout) slot).getChildCount() > 0
                    && ((FrameLayout) slot).getChildAt(0) instanceof AppCell) {
                AppCell cell = (AppCell) ((FrameLayout) slot).getChildAt(0);
                if (cell.app() != null) cell.setBadge(dotCount(cell.app()));
            }
        }
        drawer.refreshDots();
    }

    // ----- Keyboard -----

    private static char letterFor(int keyCode) {
        return keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z ? (char) ('a' + (keyCode - KeyEvent.KEYCODE_A)) : 0;
    }

    private static boolean hasModifier(KeyEvent event) {
        return event.isCtrlPressed() || event.isAltPressed() || event.isMetaPressed() || event.isFunctionPressed();
    }

    /**
     * While the productivity tab is open its notification Hub gets the keys first (J/K, Enter, R,
     * D …), even when nothing in it has focus; otherwise they would reach onKeyDown below.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (productivity != null && productivity.handleKey(event)) return true;
        // Arrows on the home screen move the ring (KeyFocus) before any view with Android's focus
        // (e.g. the search bar) can take them; Enter and Esc too while the ring is showing.
        if (!drawer.isOpen() && !editMode && productivity == null && !hasModifier(event) && keyFocus != null) {
            int code = event.getKeyCode();
            boolean arrow = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                    || code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT;
            boolean ringKey = keyFocus.active() && (code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER
                    || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ESCAPE);
            if (arrow || ringKey) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) keyFocus.onKeyDown(code);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (!drawer.isOpen() && !editMode && productivity == null && !hasModifier(event)) {
            if (keyFocus == null) keyFocus = new KeyFocus(workspace, dock);
            if (keyFocus.onKeyDown(keyCode)) return true;
        }
        char letter = letterFor(keyCode);
        if (editMode && letter != 0) exitEditMode(false);
        // Typing on the home screen searches apps, but not while the productivity tab covers it:
        // the drawer would open hidden behind the panel and swallow the following keys.
        if (drawer.isOpen() || productivity != null || letter == 0 || hasModifier(event)) {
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
            Toast.makeText(this, Character.toUpperCase(letter) + Tr.t(" 길게 누르기 단축키가 없습니다 · 설정 → 글자 단축키에서 지정"), Toast.LENGTH_SHORT).show();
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
        drawer.open(unicode > 0 ? String.valueOf((char) unicode) : String.valueOf(letter), true);
        return true;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (keyFocus != null) keyFocus.clear();
            downRawX = ev.getRawX();
            downRawY = ev.getRawY();
            pendingDrag = null;
            downOnEmpty = !drawer.isOpen() && !editMode && isEmptySpot(ev);
        } else if (action == MotionEvent.ACTION_MOVE && pendingDrag != null
                && Math.hypot(ev.getRawX() - downRawX, ev.getRawY() - downRawY) > M3.dp(this, 14)) {
            Runnable drag = pendingDrag;   // shortcuts were showing: moving the finger drags the icon after all
            pendingDrag = null;
            if (shortcutsPopup != null) shortcutsPopup.closeNow();
            drag.run();
        }
        if (!drawer.isOpen() && !editMode && openFolder == null && popupWidget == null && resizeFrame == null
                && shortcutsPopup == null && productivity == null) {
            gestures.onTouchEvent(ev);
            if (action == MotionEvent.ACTION_UP && !swallowUp && downOnEmpty && !handleTouch) {
                // A quick flick can be seen as slow when frames are late (the weather intro is busy
                // right after Home): a long, mostly vertical swipe on an empty spot counts too.
                float dx = ev.getRawX() - downRawX, dy = ev.getRawY() - downRawY;
                float far = root.getHeight() * 0.2f;
                if (Math.abs(dy) > far && Math.abs(dx) < Math.abs(dy) * 0.6f) {
                    runGesture(dy < 0 ? LauncherPrefs.gestureSwipeUp(this) : LauncherPrefs.gestureSwipeDown(this));
                    swallowUp = true;
                }
            }
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            pendingDrag = null;
        }
        if (swallowUp && ev.getActionMasked() == MotionEvent.ACTION_UP) {
            // A swipe was handled: don't let the icon under the finger take it as a tap.
            swallowUp = false;
            MotionEvent cancel = MotionEvent.obtain(ev);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    // ----- Weather -----

    @Override
    public void onWeather(WeatherState state) {
        lastWeather = state;
        showWeatherLine(state);
        sceneView.setWeather(debugScene != null ? debugScene : state.scene(), !state.isDay);
        sceneView.setSunTimes(state.sunrise, state.sunset);
        sceneView.setRainEnded(state.rainEndedAt());
        applyAir();
    }

    /** Debug builds only: a weather scene forced from adb, for screen recordings; null = the real weather. */
    private WeatherState.Scene debugScene;
    /** Debug builds only: a forced "rain soon" line (null = the real forecast). */
    private WeatherState.Soon debugSoon;

    private static final String[] DEBUG_EXTRAS = {"dbg_scene", "dbg_rainbow", "dbg_petals", "dbg_rain_soon", "dbg_snow_soon"};

    private static boolean hasDebugExtra(Intent intent) {
        for (String e : DEBUG_EXTRAS) if (intent.hasExtra(e)) return true;
        return false;
    }

    /**
     * Debug builds: {@code am start -n …/.LauncherActivity --ei dbg_scene 7} shows that scene
     * (WeatherState.Scene order: 0 맑음 … 5 비, 6 눈, 7 뇌우) and plays the intro; -1 goes back to the
     * real weather. More extras, each kept until changed (combine them in one command if you like):
     * <ul>
     * <li>{@code --ez dbg_rainbow true}: the rainbow after rain, whatever the weather and the rain's
     *     timing (by day only: it fades out after sunset; use dbg_scene 0 or 1 for a clear sky);
     *     {@code false} = the real thing again.</li>
     * <li>{@code --ez dbg_petals true}: spring petals, whatever the date, weather or the "봄 꽃잎"
     *     setting; {@code false} = the real thing again.</li>
     * <li>{@code --ei dbg_rain_soon 70}: the line "1시간 안에 비 소식 (70%)" under the weather line
     *     (only where the weather line is shown); {@code --ei dbg_snow_soon 70} the same for snow
     *     ("곧 눈 소식 (70%)"); 0 = the real forecast again.</li>
     * </ul>
     */
    private void readDebugScene(Intent intent) {
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0
                || intent == null || !hasDebugExtra(intent)) {
            return;
        }
        if (intent.hasExtra("dbg_scene")) {
            int i = intent.getIntExtra("dbg_scene", -1);
            WeatherState.Scene[] all = WeatherState.Scene.values();
            debugScene = i >= 0 && i < all.length ? all[i] : null;
        }
        if (intent.hasExtra("dbg_rainbow")) sceneView.setRainbowForced(intent.getBooleanExtra("dbg_rainbow", false));
        if (intent.hasExtra("dbg_petals")) sceneView.setPetalsForced(intent.getBooleanExtra("dbg_petals", false));
        if (intent.hasExtra("dbg_rain_soon") || intent.hasExtra("dbg_snow_soon")) {
            boolean snow = intent.hasExtra("dbg_snow_soon");
            int chance = intent.getIntExtra(snow ? "dbg_snow_soon" : "dbg_rain_soon", 0);
            debugSoon = chance > 0 ? new WeatherState.Soon(1, Math.min(chance, 100), snow) : null;
        }
        if (lastWeather != null) {
            onWeather(lastWeather);
        } else {
            if (debugScene != null) sceneView.setWeather(debugScene, false);
            showRainSoon();
        }
        sceneView.playIntro();
    }

    /** Hazy sky when the air is bad (setting "대기질 반영"). */
    private void applyAir() {
        boolean air = LauncherPrefs.weatherAir(this) && lastWeather != null;
        sceneView.setAir(air ? lastWeather.haze() : 0f, air ? lastWeather.hazeTint() : 0f);
    }

    private void showWeatherLine(WeatherState state) {
        showRainSoon();
        if (debugScene != null) {
            String[] names = {Tr.t("맑음"), Tr.t("구름 조금"), Tr.t("흐림"), Tr.t("안개"), Tr.t("이슬비"), Tr.t("비"), Tr.t("눈"), Tr.t("뇌우")};
            if (weatherLine != null) weatherLine.setText(String.format(java.util.Locale.KOREA, "%s %d° %s · %d° / %d°", state.place,
                    WeatherState.round(state.temperature), names[debugScene.ordinal()], WeatherState.round(state.max), WeatherState.round(state.min)));
            if (weatherIcon != null) weatherIcon.setImageResource(io.github.moooooomin.key2.common.R.drawable.ic_m3_rain);
            return;
        }
        if (weatherLine != null) weatherLine.setText(state.glance(LauncherPrefs.weatherAir(this)));
        if (weatherIcon != null) weatherIcon.setImageResource(iconFor(state));
    }

    /** The "rain soon" line under the weather line: dry now, but rain or snow likely within two hours. */
    private void showRainSoon() {
        if (rainSoonLine == null) return;
        WeatherState.Soon soon = debugSoon != null ? debugSoon
                : lastWeather != null ? lastWeather.precipitationSoon(System.currentTimeMillis()) : null;
        rainSoonLine.setVisibility(soon == null ? View.GONE : View.VISIBLE);
        if (soon == null) return;
        rainSoonLine.setText(soon.text());
        Drawable d = getDrawable(soon.snow ? io.github.moooooomin.key2.common.R.drawable.ic_m3_snow
                : io.github.moooooomin.key2.common.R.drawable.ic_m3_rain);
        if (d != null) {
            d = d.mutate();
            d.setTint(Color.WHITE);
            d.setBounds(0, 0, M3.dp(this, 16), M3.dp(this, 16));
            rainSoonLine.setCompoundDrawablesRelative(d, null, null, null);
        }
    }

    private static int iconFor(WeatherState state) {
        return weatherIcon(state.scene(), state.isDay);
    }

    static int weatherIcon(WeatherState.Scene scene, boolean day) {
        switch (scene) {
            case CLEAR: case PARTLY:
                return day ? io.github.moooooomin.key2.common.R.drawable.ic_m3_sunny : io.github.moooooomin.key2.common.R.drawable.ic_m3_moon;
            case RAIN: case DRIZZLE:
                return io.github.moooooomin.key2.common.R.drawable.ic_m3_rain;
            case SNOW:
                return io.github.moooooomin.key2.common.R.drawable.ic_m3_snow;
            case THUNDER:
                return io.github.moooooomin.key2.common.R.drawable.ic_m3_bolt;
            default:
                return io.github.moooooomin.key2.common.R.drawable.ic_m3_cloud;
        }
    }

    /** The hours and days ahead (with a way on to Breezy Weather, if it is installed). */
    private void openForecast() {
        startActivity(new Intent(this, ForecastActivity.class));
    }

    // ----- Gestures, wallpaper, glance extras, productivity tab -----

    // ----- The keyboard's touch pad -----

    /** The KEY2 keyboard's touch pad: ~21 units per mm, about 51 x 25 mm. */
    private static final float PAD_SWIPE = 110f;    // about 5 mm up or down for the drawer / notifications
    private static final float PAD_DECIDE = 36f;    // this much travel tells sideways from up/down
    private static final float PAD_TO_SCREEN = 1.6f; // sideways: screen pixels per pad unit
    private static final long PAD_SWIPE_MS = 700;
    private static final int PAD_NONE = 0, PAD_SIDEWAYS = 1, PAD_VERTICAL = 2;
    private float padDownX, padDownY, padLastX;
    private long padDownTime;
    private boolean padTracking;
    private int padMode;
    private android.view.VelocityTracker padVelocity;

    /**
     * Slides on the keyboard reach the home screen as touch pad events when nothing else takes
     * them (the toolkit's default mode). On the home screen a slide sideways moves the pages along
     * with the finger, and left of the first page brings in the Google feed; a clear slide up or
     * down does what a swipe up or down on the screen does (app drawer / notifications, as set in
     * 제스처). Key presses touch the pad too, but only briefly and without travel.
     */
    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        if (ev.isFromSource(InputDevice.SOURCE_TOUCHPAD) || ev.isFromSource(InputDevice.SOURCE_TOUCH_NAVIGATION)) {
            if (keypadSwipe(ev)) return true;
        }
        return super.dispatchGenericMotionEvent(ev);
    }

    private boolean keypadSwipe(MotionEvent ev) {
        boolean home = !drawer.isOpen() && !editMode && openFolder == null && popupWidget == null && resizeFrame == null
                && shortcutsPopup == null && productivity == null && hasWindowFocus();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                padDownX = padLastX = ev.getX();
                padDownY = ev.getY();
                padDownTime = ev.getEventTime();
                padTracking = home;
                padMode = PAD_NONE;
                if (padVelocity != null) padVelocity.recycle();
                padVelocity = android.view.VelocityTracker.obtain();
                padVelocity.addMovement(ev);
                return home;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (padMode == PAD_SIDEWAYS) workspace.padDragEnd(0f);
                padTracking = false;   // two fingers: not a swipe
                return home;
            case MotionEvent.ACTION_MOVE: {
                if (!padTracking) return false;
                padVelocity.addMovement(ev);
                float dx = ev.getX() - padDownX, dy = ev.getY() - padDownY;
                if (padMode == PAD_NONE && Math.hypot(dx, dy) > PAD_DECIDE) {
                    padMode = Math.abs(dx) > Math.abs(dy) ? PAD_SIDEWAYS : PAD_VERTICAL;
                    if (padMode == PAD_SIDEWAYS) {
                        workspace.padDragBegin();
                        padLastX = padDownX;
                    }
                }
                if (padMode == PAD_SIDEWAYS) {
                    workspace.padDragBy((ev.getX() - padLastX) * PAD_TO_SCREEN);
                    padLastX = ev.getX();
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (!padTracking) return false;
                padTracking = false;
                padVelocity.addMovement(ev);
                padVelocity.computeCurrentVelocity(1000);
                if (padMode == PAD_SIDEWAYS) {
                    workspace.padDragEnd(padVelocity.getXVelocity() * PAD_TO_SCREEN);
                    return true;
                }
                float dx = ev.getX() - padDownX, dy = ev.getY() - padDownY;
                if (home && Math.abs(dy) > PAD_SWIPE && Math.abs(dx) < Math.abs(dy) * 0.8f
                        && ev.getEventTime() - padDownTime < PAD_SWIPE_MS) {
                    runGesture(dy < 0 ? LauncherPrefs.gestureSwipeUp(this) : LauncherPrefs.gestureSwipeDown(this));
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                if (padMode == PAD_SIDEWAYS) workspace.padDragEnd(0f);
                padTracking = false;
                return false;
            default:
                return padTracking;
        }
    }

    private void runGesture(int action) {
        switch (action) {
            case HomeActions.SCREEN_OFF:
            case HomeActions.RECENTS:
            case HomeActions.SCREENSHOT:
                HomeActions.viaToolkit(this, action);
                break;
            case HomeActions.NOTIFICATIONS: expandNotifications(); break;
            case HomeActions.QUICK_SETTINGS: expandQuickSettings(); break;
            case HomeActions.DRAWER: openDrawer("", false); break;
            case HomeActions.SEARCH: openDrawer("", true); break;
            case HomeActions.WEATHER:
                startActivity(new Intent(this, io.github.moooooomin.key2launcher.weather.WeatherViewerActivity.class));
                break;
            case HomeActions.EDIT: enterEditMode(); break;
            default: break;
        }
    }

    @Override
    public void onScroll(float fraction) {
        if (!wallpaperScroll || root.getWindowToken() == null) return;
        int pages = workspace.pageCount();
        WallpaperManager wm = WallpaperManager.getInstance(this);
        wm.setWallpaperOffsetSteps(pages > 1 ? 1f / (pages - 1) : 1f, 1f);
        wm.setWallpaperOffsets(root.getWindowToken(), pages > 1 ? fraction : 0.5f, 0.5f);
    }

    /** Next alarm and next event lines in the clock block (and "rain soon", which moves on with the clock). */
    private void refreshGlanceExtra() {
        showRainSoon();
        if (glanceAlarm != null) {
            showGlanceItem(glanceAlarm, LauncherPrefs.clockAlarm(this) ? AtAGlance.nextAlarm(this) : null);
        }
        if (glanceEvent != null) {
            showGlanceItem(glanceEvent, LauncherPrefs.clockEvent(this) ? nextEvent : null);   // (as last read)
            if (LauncherPrefs.clockEvent(this)) readNextEvent();
        }
        if (glanceUpdate != null) {
            showGlanceItem(glanceUpdate, UpdateChecker.notice(this));
        }
    }

    /** Reading the calendar can take a while (the calendar app may have to start), so not on the main thread. */
    private static final ExecutorService calendarReader = Executors.newSingleThreadExecutor();
    private AtAGlance.Item nextEvent;

    private void readNextEvent() {
        Context app = getApplicationContext();
        calendarReader.execute(() -> {
            AtAGlance.Item item = AtAGlance.nextEvent(app);
            handler.post(() -> {
                nextEvent = item;
                if (glanceEvent != null && !isDestroyed()) {
                    showGlanceItem(glanceEvent, LauncherPrefs.clockEvent(this) ? item : null);
                }
            });
        });
    }

    private void showGlanceItem(TextView view, AtAGlance.Item item) {
        view.setVisibility(item == null ? View.GONE : View.VISIBLE);
        if (item == null) return;
        view.setText(item.text);
        view.setOnClickListener(v -> {
            try {
                startActivity(item.open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException | SecurityException e) {
                Toast.makeText(this, Tr.t("열 수 있는 앱이 없습니다"), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private TextView glanceLine(int icon) {
        TextView t = new TextView(this);
        styleOnWallpaper(t, 14);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(M3.dp(this, 6), M3.dp(this, 2), M3.dp(this, 6), M3.dp(this, 2));
        Drawable d = getDrawable(icon);
        if (d != null) {
            d = d.mutate();
            d.setTint(Color.WHITE);
            d.setBounds(0, 0, M3.dp(this, 16), M3.dp(this, 16));
            t.setCompoundDrawablesRelative(d, null, null, null);
            t.setCompoundDrawablePadding(M3.dp(this, 5));
        }
        t.setVisibility(View.GONE);
        return t;
    }

    /** The handle on the right edge: tap or swipe left for the productivity tab. */
    private FrameLayout buildEdgeHandle() {
        FrameLayout box = new FrameLayout(this);
        View pill = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(M3.dp(this, 3));
        g.setColor(0x99FFFFFF);
        pill.setBackground(g);
        pill.setElevation(M3.dp(this, 2));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(M3.dp(this, 5), M3.dp(this, 64), Gravity.END | Gravity.CENTER_VERTICAL);
        lp.setMarginEnd(M3.dp(this, 3));
        box.addView(pill, lp);
        box.setContentDescription(Tr.t("생산성 탭 열기"));
        float[] down = new float[2];
        box.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down[0] = e.getRawX();
                    down[1] = e.getRawY();
                    handleTouch = true;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (handleTouch && down[0] - e.getRawX() > M3.dp(this, 12)) {
                        handleTouch = false;
                        openProductivity();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (handleTouch && Math.hypot(e.getRawX() - down[0], e.getRawY() - down[1]) < M3.dp(this, 10)) openProductivity();
                    handleTouch = false;
                    return true;
                default:
                    handleTouch = false;
                    return true;
            }
        });
        return box;
    }

    private void updateEdgeHandle() {
        if (edgeHandle != null) edgeHandle.setVisibility(LauncherPrefs.productivityTab(this) && !editMode ? View.VISIBLE : View.GONE);
    }

    private void openProductivity() {
        if (productivity != null) return;
        closeOverlays();
        android.graphics.Insets bars = root.getRootWindowInsets() == null ? android.graphics.Insets.NONE
                : root.getRootWindowInsets().getInsets(WindowInsets.Type.systemBars());
        productivity = new ProductivityPanel(this, bars.top, bars.bottom, new ProductivityPanel.Host() {
            @Override
            public void requestPermission(String name, Runnable granted) {
                afterPermission = granted;
                permission.launch(name);
            }

            @Override
            public void onPanelClosed() {
                productivity = null;
                blockHomeFocus(false);
                updateWeatherPaused();
            }
        });
        updateWeatherPaused();
        blockHomeFocus(true);
        root.addView(productivity, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    /** While the productivity panel is open, keys must not end up on the clock or an icon behind it. */
    private void blockHomeFocus(boolean block) {
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (child != productivity && child != drawer && child instanceof ViewGroup) {   // the drawer may open while the panel is still closing
                ((ViewGroup) child).setDescendantFocusability(block ? ViewGroup.FOCUS_BLOCK_DESCENDANTS : ViewGroup.FOCUS_BEFORE_DESCENDANTS);
            }
        }
    }

    /** Opens the quick settings (needs EXPAND_STATUS_BAR, a normal permission). */
    @android.annotation.SuppressLint("WrongConstant")
    private void expandQuickSettings() {
        try {
            Object statusBar = getSystemService("statusbar");
            Class.forName("android.app.StatusBarManager").getMethod("expandSettingsPanel").invoke(statusBar);
        } catch (Exception ignored) {
            expandNotifications();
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
}
