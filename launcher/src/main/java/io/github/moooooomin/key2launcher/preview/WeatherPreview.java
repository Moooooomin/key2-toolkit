package io.github.moooooomin.key2launcher.preview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipDrawable;
import com.google.android.material.chip.ChipGroup;

import java.util.function.IntConsumer;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2launcher.weather.WeatherController;
import io.github.moooooomin.key2launcher.weather.WeatherSceneView;
import io.github.moooooomin.key2launcher.weather.WeatherState;
import io.github.moooooomin.key2.common.Tr;

/**
 * The home screen's weather, small: the real renderer laid out at the screen's full size and shrunk
 * into a phone-shaped frame, so it looks like the home screen. It starts on the weather now (time of
 * day and air quality included) and follows the display mode, wiper and quality settings; chips try
 * other weather, times and air. The intro replays every few seconds.
 */
public final class WeatherPreview extends LinearLayout {

    private static final String[] NAMES = {Tr.t("지금 날씨"), Tr.t("맑음"), Tr.t("구름 조금"), Tr.t("흐림"), Tr.t("안개"), Tr.t("이슬비"), Tr.t("비"), Tr.t("눈"), Tr.t("뇌우")};
    private static final WeatherState.Scene[] SCENES = {null, WeatherState.Scene.CLEAR, WeatherState.Scene.PARTLY,
            WeatherState.Scene.CLOUDY, WeatherState.Scene.FOG, WeatherState.Scene.DRIZZLE, WeatherState.Scene.RAIN,
            WeatherState.Scene.SNOW, WeatherState.Scene.THUNDER};
    private static final long LOOP_MS = 7500;

    private final WeatherSceneView scene;
    private final TextView off;
    private final WeatherState now;
    private int sceneIndex, timeOfDay, air;   // 0 = now; time 1 낮 2 노을 3 밤; air 1 맑은 공기 2 미세먼지 3 황사
    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            scene.playIntro();
            postDelayed(this, LOOP_MS);
        }
    };

    public WeatherPreview(Context context) {
        super(context);
        setOrientation(VERTICAL);
        now = new WeatherController(context).cached();

        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int screenW = Math.min(dm.widthPixels, dm.heightPixels), screenH = Math.max(dm.widthPixels, dm.heightPixels);
        int frameH = M3.dp(context, 300);
        int frameW = Math.round(frameH * screenW / (float) screenH);
        float scale = frameH / (float) screenH;

        FrameLayout phone = new FrameLayout(context);
        float radius = M3.dp(context, 18);
        phone.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        phone.setClipToOutline(true);
        // The screen at full size, shrunk: same proportions, rain and cloud sizes as the home screen.
        FrameLayout screen = new FrameLayout(context);
        screen.setPivotX(0);
        screen.setPivotY(0);
        screen.setScaleX(scale);
        screen.setScaleY(scale);
        screen.addView(new Wallpaper(context), new FrameLayout.LayoutParams(screenW, screenH));
        scene = new WeatherSceneView(context);
        screen.addView(scene, new FrameLayout.LayoutParams(screenW, screenH));
        TextView clock = new TextView(context);
        clock.setText("10:00");
        clock.setTextColor(Color.WHITE);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 76);
        clock.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clock.setShadowLayer(M3.dp(context, 8), 0, M3.dp(context, 1), 0xCC000000);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        clp.topMargin = M3.dp(context, 70);
        screen.addView(clock, clp);
        phone.addView(screen, new FrameLayout.LayoutParams(screenW, screenH));

        off = new TextView(context);
        off.setText(Tr.t("날씨 애니메이션이 꺼져 있습니다"));
        off.setTextColor(Color.WHITE);
        off.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        off.setPadding(M3.dp(context, 12), M3.dp(context, 6), M3.dp(context, 12), M3.dp(context, 6));
        off.setBackgroundColor(0x99000000);
        phone.addView(off, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        FrameLayout bezel = new FrameLayout(context);
        GradientDrawable body = new GradientDrawable();
        body.setColor(0xFF1B1C1E);
        body.setCornerRadius(radius + M3.dp(context, 5));
        bezel.setBackground(body);
        int pad = M3.dp(context, 5);
        bezel.setPadding(pad, pad, pad, pad);
        bezel.addView(phone, new FrameLayout.LayoutParams(frameW, frameH));
        LayoutParams blp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        addView(bezel, blp);

        TextView caption = new TextView(context);
        caption.setText(now != null ? Tr.t("지금: ") + now.glance(LauncherPrefs.weatherAir(context)) : Tr.t("미리보기 · 예시 배경화면"));
        caption.setTextColor(M3.color(context, com.google.android.material.R.attr.colorOnSurfaceVariant));
        caption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(0, M3.dp(context, 6), 0, 0);
        addView(caption, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addChipRow(context, group(context, NAMES, i -> {
            sceneIndex = i;
            refresh();
        }));
        ChipGroup extra = new ChipGroup(context);
        extra.setSingleLine(true);
        extra.setChipSpacingHorizontal(M3.dp(context, 8));
        extra.addView(group(context, new String[] {Tr.t("지금 시각"), Tr.t("낮"), Tr.t("노을"), Tr.t("밤")}, i -> {
            timeOfDay = i;
            refresh();
        }));
        extra.addView(group(context, new String[] {Tr.t("지금 대기"), Tr.t("맑은 공기"), Tr.t("미세먼지"), Tr.t("황사")}, i -> {
            air = i;
            refresh();
        }));
        addChipRow(context, extra);
        refresh();
    }

    private void addChipRow(Context context, View row) {
        HorizontalScrollView scroller = new HorizontalScrollView(context);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.addView(row);
        LayoutParams slp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = M3.dp(context, 6);
        addView(scroller, slp);
    }

    private static ChipGroup group(Context context, String[] labels, IntConsumer onPick) {
        ChipGroup g = new ChipGroup(context);
        g.setSingleSelection(true);
        g.setSelectionRequired(true);
        g.setSingleLine(true);
        for (int i = 0; i < labels.length; i++) {
            Chip c = new Chip(context);
            c.setChipDrawable(ChipDrawable.createFromAttributes(context, null, 0,
                    com.google.android.material.R.style.Widget_Material3_Chip_Filter));
            c.setText(labels[i]);
            c.setCheckable(true);
            c.setId(View.generateViewId());
            c.setChecked(i == 0);
            int index = i;
            c.setOnCheckedChangeListener((b, checked) -> {
                if (checked) onPick.accept(index);
            });
            g.addView(c);
        }
        return g;
    }

    /** Re-reads the weather settings and the chips. */
    public void refresh() {
        Context ctx = getContext();
        boolean enabled = LauncherPrefs.weatherEnabled(ctx);
        scene.setVisibility(enabled ? VISIBLE : INVISIBLE);
        off.setVisibility(enabled ? GONE : VISIBLE);
        long t = System.currentTimeMillis();
        WeatherState.Scene chosen = SCENES[sceneIndex] != null ? SCENES[sceneIndex] : now != null ? now.scene() : WeatherState.Scene.CLOUDY;
        boolean nightNow = now != null && now.skyNow(t)[0] > 0.5f;
        scene.setWeather(chosen, timeOfDay == 3 || (timeOfDay == 0 && nightNow));
        if (now != null) scene.setSunTimes(now.sunrise, now.sunset);
        scene.setSkyOverride(timeOfDay == 0 ? (now == null ? 0f : Float.NaN) : timeOfDay == 3 ? 1f : 0f,
                timeOfDay == 0 ? (now == null ? 0f : Float.NaN) : timeOfDay == 2 ? 1f : 0f);
        boolean realAir = air == 0 && now != null && LauncherPrefs.weatherAir(ctx);
        scene.setAir(realAir ? now.haze() : air == 2 ? 0.7f : air == 3 ? 0.85f : 0f, realAir ? now.hazeTint() : air == 3 ? 1f : 0f);
        scene.setMode(LauncherPrefs.weatherMode(ctx));
        scene.setBriefKeepsEffects(LauncherPrefs.briefKeepEffects(ctx));
        scene.setWiper(LauncherPrefs.weatherWiper(ctx));
        scene.setBreath(LauncherPrefs.weatherBreath(ctx));
        scene.setPetals(LauncherPrefs.weatherPetals(ctx));
        scene.setRainEnded(SCENES[sceneIndex] == null && now != null ? now.rainEndedAt() : 0L);
        scene.setQuality(LauncherPrefs.weatherQualityScale(ctx));
        removeCallbacks(loop);
        if (isAttachedToWindow()) post(loop); else scene.playIntro();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        refresh();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(loop);
        super.onDetachedFromWindow();
    }

    /** The sample wallpaper behind the weather (a dusk sky over hills, as in the other pictures). */
    private static final class Wallpaper extends PhonePreview {
        Wallpaper(Context context) {
            super(context, 0);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
        }

        @Override
        protected void onDraw(Canvas c) {
            k = Math.max(getWidth() / PHONE_W, getHeight() / PHONE_H);
            ox = 0;
            oy = 0;
            wallpaper(c);
        }
    }
}
