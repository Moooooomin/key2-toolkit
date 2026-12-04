package io.github.moooooomin.key2launcher.shots;

import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;

import io.github.moooooomin.key2launcher.weather.WeatherViewerActivity;

/** Renders "날씨 보기" with its controls (the weather itself is the PC fallback drawing here). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class ViewerShotTest {

    @Test
    public void viewerWithControls() throws Exception {
        WeatherViewerActivity activity = Robolectric.buildActivity(WeatherViewerActivity.class).setup().get();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
        View decor = activity.getWindow().getDecorView();
        Shots.save(Shots.draw(decor, 0xFF000000), "viewer.png");
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(6000));   // controls hide by themselves
        Shots.save(Shots.draw(decor, 0xFF000000), "viewer_clean.png");
    }
}
