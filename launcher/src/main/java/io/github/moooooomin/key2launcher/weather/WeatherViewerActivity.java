package io.github.moooooomin.key2launcher.weather;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipDrawable;
import com.google.android.material.chip.ChipGroup;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.function.IntConsumer;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * "날씨 보기": the effect the home screen plays when you arrive (heavy weather for a few seconds,
 * the wiper in the rain, the sky) on its own, full screen. Tap to play it again; it can also repeat
 * by itself. Chips try other weather, times of day and air quality; it can draw over the wallpaper
 * like the home screen's "배경 + 효과". Keys: Space / Enter play again, ← → change the weather.
 */
public class WeatherViewerActivity extends AppCompatActivity implements WeatherController.Listener {

    private static final long LOOP_MS = 8000, PANEL_MS = 4500;
    private static final String[] SCENE_NAMES = {Tr.t("지금 날씨"), Tr.t("맑음"), Tr.t("구름 조금"), Tr.t("흐림"), Tr.t("안개"), Tr.t("이슬비"), Tr.t("비"), Tr.t("눈"), Tr.t("뇌우")};
    private static final WeatherState.Scene[] SCENES = {null, WeatherState.Scene.CLEAR, WeatherState.Scene.PARTLY,
            WeatherState.Scene.CLOUDY, WeatherState.Scene.FOG, WeatherState.Scene.DRIZZLE, WeatherState.Scene.RAIN,
            WeatherState.Scene.SNOW, WeatherState.Scene.THUNDER};
    private static final String[] TIMES = {Tr.t("지금 시각"), Tr.t("낮"), Tr.t("노을"), Tr.t("밤")};
    private static final String[] AIRS = {Tr.t("지금 대기"), Tr.t("맑은 공기"), Tr.t("미세먼지"), Tr.t("황사")};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WeatherSceneView scene;
    private WeatherController controller;
    private WeatherState state;
    private FrameLayout root;
    private LinearLayout info;
    private LinearLayout panel;
    private TextView title;
    private TextView detail;
    private ChipGroup sceneGroup;
    private int sceneIndex, timeChoice, airChoice;
    private boolean repeat = true;
    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            scene.playIntro();
            handler.postDelayed(this, LOOP_MS);
        }
    };
    private final Runnable hidePanel = () -> setPanelVisible(false);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setDecorFitsSystemWindows(false);
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        scene = new WeatherSceneView(this);
        scene.setMode(WeatherSceneView.MODE_SKY);
        scene.setWiper(true);
        scene.setScrimsEnabled(false);
        // Same cost as the home screen (the quality setting), at most 30 frames a second: the
        // whole-screen effect is heavy for the KEY2's GPU at a higher resolution.
        float quality = LauncherPrefs.weatherQualityScale(this);
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            quality = getIntent().getFloatExtra("dbg_quality", quality);   // debug builds: am start --ef dbg_quality 0.25
            sceneIndex = Math.max(0, Math.min(SCENES.length - 1, getIntent().getIntExtra("dbg_scene", 0)));
            if (getIntent().getBooleanExtra("dbg_wallpaper", false)) scene.setMode(WeatherSceneView.MODE_EFFECTS);
            if (!getIntent().getBooleanExtra("dbg_wiper", true)) scene.setWiper(false);
            scene.setRainbowForced(getIntent().getBooleanExtra("dbg_rainbow", false));   // --ez dbg_rainbow true
            scene.setPetalsForced(getIntent().getBooleanExtra("dbg_petals", false));     // --ez dbg_petals true
            repeat = getIntent().getBooleanExtra("dbg_repeat", true);
        }
        scene.setQuality(quality);
        scene.setMaxFps(30);
        scene.setPetals(LauncherPrefs.weatherPetals(this));
        root.addView(scene, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        title = text(30, Typeface.create("sans-serif-light", Typeface.NORMAL));
        detail = text(14, Typeface.DEFAULT);
        detail.setAlpha(0.9f);
        info.addView(title);
        info.addView(detail);
        root.addView(info, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        panel = buildPanel();
        root.addView(panel, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        root.setOnClickListener(v -> {
            replay();
            setPanelVisible(true);
        });
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            int pad = M3.dp(this, 20);
            info.setPadding(bars.left + pad, bars.top + M3.dp(this, 28), bars.right + pad, 0);
            panel.setPadding(bars.left + M3.dp(this, 12), M3.dp(this, 40), bars.right + M3.dp(this, 12), bars.bottom + M3.dp(this, 12));
            return insets;
        });
        setContentView(root);
        WindowInsetsController bars = window.getInsetsController();
        if (bars != null) {
            bars.hide(WindowInsets.Type.systemBars());
            bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }

        controller = new WeatherController(this);
        controller.setListener(this);
        state = controller.cached();
        apply();
    }

    @Override
    protected void onResume() {
        super.onResume();
        controller.refreshIfStale();
        replay();
        setPanelVisible(true);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(loop);
        handler.removeCallbacks(hidePanel);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        controller.setListener(null);
        super.onDestroy();
    }

    @Override
    public void onWeather(WeatherState s) {
        state = s;
        apply();
    }

    // ----- what to show -----

    private void apply() {
        long now = System.currentTimeMillis();
        WeatherState.Scene chosen = SCENES[sceneIndex] != null ? SCENES[sceneIndex]
                : state != null ? state.scene() : WeatherState.Scene.CLOUDY;
        boolean nightNow = state != null && state.skyNow(now)[0] > 0.5f;
        scene.setWeather(chosen, timeChoice == 3 || (timeChoice == 0 && nightNow));
        if (state != null) scene.setSunTimes(state.sunrise, state.sunset);
        scene.setRainEnded(sceneIndex == 0 && state != null ? state.rainEndedAt() : 0L);   // a rainbow only with the real weather
        scene.setSkyOverride(timeChoice == 0 ? Float.NaN : timeChoice == 3 ? 1f : 0f,
                timeChoice == 0 ? Float.NaN : timeChoice == 2 ? 1f : 0f);
        float haze = airChoice == 0 ? (state != null ? state.haze() : 0f) : airChoice == 2 ? 0.7f : airChoice == 3 ? 0.85f : 0f;
        float tint = airChoice == 0 ? (state != null ? state.hazeTint() : 0f) : airChoice == 3 ? 1f : 0f;
        scene.setAir(haze, tint);

        boolean live = sceneIndex == 0 && timeChoice == 0 && airChoice == 0;
        if (live && state != null) {
            title.setText(String.format(Locale.KOREA, "%s %d° %s", state.place, WeatherState.round(state.temperature),
                    WeatherState.describe(state.code)));
            StringBuilder d = new StringBuilder(String.format(Locale.KOREA, Tr.t("최고 %d° · 최저 %d°"),
                    WeatherState.round(state.max), WeatherState.round(state.min)));
            if (!state.airDetail().isEmpty()) d.append("\n").append(state.airDetail());
            if (state.sunrise > 0 && state.sunset > 0) {
                SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.KOREA);
                d.append(Tr.t("\n일출 ")).append(hm.format(new Date(state.sunrise))).append(Tr.t(" · 일몰 ")).append(hm.format(new Date(state.sunset)));
            }
            detail.setText(d);
        } else if (live) {
            title.setText(Tr.t("날씨 정보 없음"));
            detail.setText(Tr.t("인터넷에 연결되면 지금 날씨를 가져옵니다"));
        } else {
            StringBuilder t = new StringBuilder();
            if (sceneIndex != 0) t.append(SCENE_NAMES[sceneIndex]);
            if (timeChoice != 0) t.append(t.length() > 0 ? " · " : "").append(TIMES[timeChoice]);
            if (airChoice != 0) t.append(t.length() > 0 ? " · " : "").append(AIRS[airChoice]);
            title.setText(t);
            detail.setText(state != null ? Tr.t("지금: ") + state.glance(true) : Tr.t("미리보기"));
        }
    }

    private void replay() {
        scene.playIntro();
        handler.removeCallbacks(loop);
        if (repeat) handler.postDelayed(loop, LOOP_MS);
    }

    private void setOnWallpaper(boolean on) {
        Window window = getWindow();
        if (on) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            root.setBackgroundColor(Color.TRANSPARENT);
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            root.setBackgroundColor(Color.BLACK);
        }
        scene.setMode(on ? WeatherSceneView.MODE_EFFECTS : WeatherSceneView.MODE_SKY);
        replay();
    }

    // ----- controls -----

    private LinearLayout buildPanel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[] {0xD9000000, 0x00000000}));
        p.setClickable(true);   // touches on the controls don't replay the scene

        sceneGroup = group(SCENE_NAMES, 0, i -> {
            sceneIndex = i;
            apply();
            replay();
        });
        row(p, sceneGroup);
        ChipGroup second = new ChipGroup(this);
        second.setSingleLine(true);
        second.setChipSpacingHorizontal(M3.dp(this, 8));
        second.addView(group(TIMES, 0, i -> {
            timeChoice = i;
            apply();
        }));
        second.addView(group(AIRS, 0, i -> {
            airChoice = i;
            apply();
        }));
        row(p, second);
        ChipGroup third = new ChipGroup(this);
        third.setSingleLine(true);
        third.setChipSpacingHorizontal(M3.dp(this, 8));
        third.addView(group(new String[] {Tr.t("하늘"), Tr.t("배경화면 위")}, 0, i -> setOnWallpaper(i == 1)));
        Chip loopChip = chip(Tr.t("자동 반복"), true);
        loopChip.setChecked(true);
        loopChip.setOnCheckedChangeListener((b, checked) -> {
            repeat = checked;
            poke();
            replay();
        });
        third.addView(loopChip);
        Chip again = chip(Tr.t("다시 보기"), false);
        again.setOnClickListener(v -> {
            poke();
            replay();
        });
        third.addView(again);
        row(p, third);

        TextView hint = text(12, Typeface.DEFAULT);
        hint.setAlpha(0.75f);
        hint.setText(Tr.t("화면을 누르면 다시 재생 · Space 다시 재생 · ← → 날씨 바꾸기"));
        hint.setPadding(M3.dp(this, 4), M3.dp(this, 8), 0, 0);
        p.addView(hint);
        return p;
    }

    private void row(LinearLayout parent, View content) {
        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.addView(content);
        parent.addView(scroller, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private ChipGroup group(String[] labels, int checked, IntConsumer onPick) {
        ChipGroup g = new ChipGroup(this);
        g.setSingleSelection(true);
        g.setSelectionRequired(true);
        g.setSingleLine(true);
        for (int i = 0; i < labels.length; i++) {
            Chip c = chip(labels[i], true);
            c.setId(View.generateViewId());
            c.setChecked(i == checked);
            int index = i;
            c.setOnCheckedChangeListener((b, on) -> {
                if (on) {
                    poke();
                    onPick.accept(index);
                }
            });
            g.addView(c);
        }
        return g;
    }

    private Chip chip(String label, boolean checkable) {
        Chip c = new Chip(this);
        c.setChipDrawable(ChipDrawable.createFromAttributes(this, null, 0,
                checkable ? com.google.android.material.R.style.Widget_Material3_Chip_Filter
                        : com.google.android.material.R.style.Widget_Material3_Chip_Assist));
        c.setText(label);
        c.setCheckable(checkable);
        return c;
    }

    private TextView text(float sp, Typeface face) {
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(face);
        t.setShadowLayer(M3.dp(this, 6), 0, M3.dp(this, 1), 0xCC000000);
        return t;
    }

    /** Keeps the controls up a little longer after they are used. */
    private void poke() {
        setPanelVisible(true);
    }

    private void setPanelVisible(boolean visible) {
        handler.removeCallbacks(hidePanel);
        panel.animate().alpha(visible ? 1f : 0f).setDuration(220).withEndAction(() -> {
            if (panel.getAlpha() == 0f) panel.setVisibility(View.INVISIBLE);
        }).start();
        info.animate().alpha(visible ? 1f : 0f).setDuration(220).start();
        if (visible) {
            panel.setVisibility(View.VISIBLE);
            handler.postDelayed(hidePanel, PANEL_MS);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                replay();
                setPanelVisible(true);
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT: {
                int next = (sceneIndex + (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : SCENES.length - 1)) % SCENES.length;
                ((Chip) sceneGroup.getChildAt(next)).setChecked(true);
                return true;
            }
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
