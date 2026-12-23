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
        for (int page = 0; page < 11; page++) {
            idle(2600);
            save(decor, "toolkit_tutorial_" + page + ".png");
            activity.onKeyUp(KeyEvent.KEYCODE_DPAD_RIGHT, new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT));
        }
    }

    /** The first key press gives the focus to the button that goes on, so Enter never skips the guide. */
    @Test
    public void enterGoesOn() {
        OnboardingActivity guide = Robolectric.buildActivity(OnboardingActivity.class).setup().get();
        java.util.ArrayList<View> found = new java.util.ArrayList<>();
        guide.getWindow().getDecorView().findViewsWithText(found, "다음", View.FIND_VIEWS_WITH_TEXT);
        org.junit.Assert.assertEquals(1, found.size());
        org.junit.Assert.assertTrue(found.get(0).isFocusedByDefault());
    }

    /** After an update the guide shows the new pages only, once. */
    @Test
    public void newsAfterAnUpdate() throws Exception {
        android.app.Application app = org.robolectric.RuntimeEnvironment.getApplication();
        io.github.moooooomin.key2toolkit.ToolkitPrefs.get(app).edit()
                .putBoolean(io.github.moooooomin.key2toolkit.ToolkitPrefs.ONBOARDING_DONE, true).apply();
        Robolectric.buildActivity(io.github.moooooomin.key2toolkit.MainActivity.class).setup();
        android.content.Intent opened = shadowOf(app).getNextStartedActivity();
        org.junit.Assert.assertNotNull(opened);
        org.junit.Assert.assertTrue(opened.getBooleanExtra(OnboardingActivity.EXTRA_NEWS, false));
        OnboardingActivity guide = Robolectric.buildActivity(OnboardingActivity.class, opened).setup().get();
        idle(2600);
        save(guide.getWindow().getDecorView(), "toolkit_news.png");
        for (int i = 0; i < 3; i++) {
            org.junit.Assert.assertFalse(guide.isFinishing());
            guide.onKeyUp(KeyEvent.KEYCODE_DPAD_RIGHT, new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT));
        }
        org.junit.Assert.assertTrue(guide.isFinishing());
        while (shadowOf(app).getNextStartedActivity() != null) { }
        Robolectric.buildActivity(io.github.moooooomin.key2toolkit.MainActivity.class).setup();
        org.junit.Assert.assertNull(shadowOf(app).getNextStartedActivity());
    }

    /** The newer features' scenes, each at six moments, as one sheet per scene (looked at by hand). */
    @Test
    public void newerFeatureScenes() throws Exception {
        OnboardingActivity activity = Robolectric.buildActivity(OnboardingActivity.class).setup().get();
        int[] scenes = {io.github.moooooomin.key2toolkit.onboarding.DemoView.APP_KEYS, io.github.moooooomin.key2toolkit.onboarding.DemoView.PC_LAYER,
                io.github.moooooomin.key2toolkit.onboarding.DemoView.STICKY, io.github.moooooomin.key2toolkit.onboarding.DemoView.SELECT,
                io.github.moooooomin.key2toolkit.onboarding.DemoView.PEEK, io.github.moooooomin.key2toolkit.onboarding.DemoView.SHADE,
                io.github.moooooomin.key2toolkit.onboarding.DemoView.HUB, io.github.moooooomin.key2toolkit.onboarding.DemoView.REMAP};
        float[] seconds = {6.4f, 6f, 6f, 5f, 5f, 5.4f, 6.4f, 4.6f};
        float[] at = {0.18f, 0.3f, 0.45f, 0.6f, 0.75f, 0.9f};
        int w = 300, h = 621;
        for (int i = 0; i < scenes.length; i++) {
            io.github.moooooomin.key2toolkit.onboarding.DemoView demo =
                    new io.github.moooooomin.key2toolkit.onboarding.DemoView(activity, new int[] {scenes[i]}, false);
            demo.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            demo.layout(0, 0, w, h);
            Bitmap sheet = Bitmap.createBitmap(w * at.length, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(sheet);
            c.drawColor(0xFF111111);
            demo.setScenes(new int[] {scenes[i]});
            long now = 0;
            for (int k = 0; k < at.length; k++) {
                long target = (long) (at[k] * seconds[i] * 1000);
                idle(target - now);
                now = target;
                c.save();
                c.translate(k * w, 0);
                demo.draw(c);
                c.restore();
            }
            File dir = new File("build/shots");
            dir.mkdirs();
            try (FileOutputStream out = new FileOutputStream(new File(dir, "scene_" + scenes[i] + ".png"))) {
                sheet.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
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
