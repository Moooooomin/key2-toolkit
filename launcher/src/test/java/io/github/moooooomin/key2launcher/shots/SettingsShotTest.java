package io.github.moooooomin.key2launcher.shots;

import static org.junit.Assert.assertFalse;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Looper;
import android.view.View;

import androidx.core.widget.NestedScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2.common.ui.M3;
import io.github.moooooomin.key2launcher.LauncherPrefs;
import io.github.moooooomin.key2launcher.SettingsActivity;

/** Renders the settings screen and its preview pictures (KEY2 size: 411 x 617 dp at 420 dpi). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class SettingsShotTest {

    private static final String[] PREVIEWS = {"홈 화면 미리보기", "시계 블록 미리보기", "홈 화면 검색창 미리보기",
            "앱 서랍 미리보기", "테마 미리보기", "글자 키 단축키 미리보기", "날씨 표시 미리보기"};

    private SettingsActivity open() {
        SettingsActivity activity = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        shadowOf(Looper.getMainLooper()).idle();
        return activity;
    }

    private void renderPreviews(SettingsActivity activity, String name) throws Exception {
        View decor = activity.getWindow().getDecorView();
        int surface = M3.color(activity, com.google.android.material.R.attr.colorSurface);
        List<Bitmap> parts = new ArrayList<>();
        for (String d : PREVIEWS) {
            List<View> found = Shots.byDescription(decor, d);
            assertFalse("missing preview " + d, found.isEmpty());
            View v = found.get(0);
            parts.add(Shots.drawTall(v, v.getWidth() > 0 ? v.getWidth() : decor.getWidth(), surface));
        }
        Shots.save(Shots.stack(parts, 24, surface), name);
    }

    @Test
    public void fullScreenAndPreviews() throws Exception {
        SettingsActivity activity = open();
        View decor = activity.getWindow().getDecorView();
        Shots.save(Shots.draw(decor, 0), "settings_top.png");
        NestedScrollView scroll = Shots.find(decor, NestedScrollView.class).get(0);
        int surface = M3.color(activity, com.google.android.material.R.attr.colorSurface);
        Shots.save(Shots.drawTall(scroll.getChildAt(0), decor.getWidth(), surface), "settings_full.png");
        renderPreviews(activity, "previews_default.png");
    }

    @Test
    public void previewsFollowTheSettings() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        SharedPreferences.Editor e = LauncherPrefs.get(app).edit();
        e.putInt(LauncherPrefs.GRID_COLUMNS, 4).putInt(LauncherPrefs.ICON_SIZE, 2).putBoolean(LauncherPrefs.LABELS_HOME, false)
                .putBoolean(LauncherPrefs.NOTIFICATION_DOTS, true).putInt(LauncherPrefs.SEARCH_POSITION, 1)
                .putInt(LauncherPrefs.SEARCH_STYLE, 1).putInt(LauncherPrefs.CLOCK_SIZE, 2).putBoolean(LauncherPrefs.CLOCK_DATE, false)
                .putBoolean(LauncherPrefs.DRAWER_SECTIONS, false).putBoolean(LauncherPrefs.DRAWER_FREQUENT, false)
                .putBoolean(LauncherPrefs.THEMED_ICONS, true).putBoolean(LauncherPrefs.DRAWER_SEARCH_FOCUS, true)
                .putInt(LauncherPrefs.WEATHER_MODE, 0).putBoolean(LauncherPrefs.SHORT_PRESS_SHORTCUTS, true).apply();
        renderPreviews(open(), "previews_variant.png");
    }

    @Test
    @Config(qualifiers = "+night")
    public void darkThemeWithSixColumnsAndHiddenSearch() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        LauncherPrefs.get(app).edit().putInt(LauncherPrefs.GRID_COLUMNS, 6).putInt(LauncherPrefs.ICON_SIZE, 0)
                .putInt(LauncherPrefs.SEARCH_POSITION, 2).putInt(LauncherPrefs.CLOCK_SIZE, 0)
                .putBoolean(LauncherPrefs.POPUP_WIDGETS, false).putInt(LauncherPrefs.WEATHER_MODE, 1).apply();
        renderPreviews(open(), "previews_dark.png");
    }
}
