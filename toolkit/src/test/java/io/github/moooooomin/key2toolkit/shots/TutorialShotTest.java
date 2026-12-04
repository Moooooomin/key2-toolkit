package io.github.moooooomin.key2toolkit.shots;

import static org.robolectric.Shadows.shadowOf;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;

import io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity;
import io.github.moooooomin.key2toolkit.touchpad.TouchpadActivity;

/** Renders the toolkit tutorial pages and the touch pad settings to build/shots (looked at by hand). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class TutorialShotTest {

    private static void save(View view, String name) throws Exception {
        Bitmap b = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(b));
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static void idle(long ms) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    @Test
    public void tutorialPages() throws Exception {
        OnboardingActivity activity = Robolectric.buildActivity(OnboardingActivity.class).setup().get();
        View decor = activity.getWindow().getDecorView();
        for (int page = 0; page < 7; page++) {
            idle(2600);
            save(decor, "toolkit_tutorial_" + page + ".png");
            activity.onKeyUp(KeyEvent.KEYCODE_DPAD_RIGHT, new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT));
        }
    }

    @Test
    public void touchpadScenes() throws Exception {
        TouchpadActivity activity = Robolectric.buildActivity(TouchpadActivity.class).setup().get();
        View decor = activity.getWindow().getDecorView();
        // Each scene plays twice before the next: sample the middle of the first play of each.
        long[] at = {3300, 9000, 13000, 20500};
        long now = 0;
        for (int i = 0; i < at.length; i++) {
            idle(at[i] - now);
            now = at[i];
            save(decor, "toolkit_touchpad_" + i + ".png");
        }
    }
}
