package io.github.moooooomin.key2launcher.shots;

import static org.robolectric.Shadows.shadowOf;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2launcher.onboarding.OnboardingActivity;

/** Renders every tutorial page at a few moments of its animation (one row per page). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class TutorialShotTest {

    @Test
    public void pages() throws Exception {
        OnboardingActivity activity = Robolectric.buildActivity(OnboardingActivity.class).setup().get();
        Method show = OnboardingActivity.class.getDeclaredMethod("show", int.class);
        show.setAccessible(true);
        View decor = activity.getWindow().getDecorView();
        long[][] moments = {{1050, 3000}, {1120, 6400}, {1500, 3200}, {900, 3800}, {1000, 2600}, {2200, 6300}, {2110, 4800, 7300}, {2000, 6000}, {2400, 4600}, {3000, 6500}, {800, 800}};
        List<Bitmap> rows = new ArrayList<>();
        for (int page = 0; page < moments.length; page++) {
            show.invoke(activity, page);
            List<Bitmap> frames = new ArrayList<>();
            long done = 0;
            for (long at : moments[page]) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(Math.max(16, at - done)));
                done = at;
                frames.add(Bitmap.createScaledBitmap(Shots.draw(decor, 0xFFFFFFFF), decor.getWidth() / 2, decor.getHeight() / 2, true));
            }
            Bitmap row = Bitmap.createBitmap(frames.size() * (frames.get(0).getWidth() + 12), frames.get(0).getHeight(), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(row);
            c.drawColor(0xFFFFFFFF);
            for (int i = 0; i < frames.size(); i++) c.drawBitmap(frames.get(i), i * (frames.get(0).getWidth() + 12), 0, null);
            rows.add(row);
        }
        Shots.save(Shots.stack(rows.subList(0, 4), 12, 0xFFFFFFFF), "tutorial_1.png");
        Shots.save(Shots.stack(rows.subList(4, 8), 12, 0xFFFFFFFF), "tutorial_2.png");
        Shots.save(Shots.stack(rows.subList(8, 11), 12, 0xFFFFFFFF), "tutorial_3.png");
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
        android.content.SharedPreferences prefs = io.github.moooooomin.key2launcher.LauncherPrefs.get(app);
        prefs.edit().putBoolean(io.github.moooooomin.key2launcher.LauncherPrefs.ONBOARDING_DONE, true).apply();
        Robolectric.buildActivity(io.github.moooooomin.key2launcher.LauncherActivity.class).setup();
        android.content.Intent opened = shadowOf(app).getNextStartedActivity();
        org.junit.Assert.assertNotNull(opened);
        org.junit.Assert.assertTrue(opened.getBooleanExtra(OnboardingActivity.EXTRA_NEWS, false));

        OnboardingActivity guide = Robolectric.buildActivity(OnboardingActivity.class, opened).setup().get();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2600));
        Shots.save(Shots.draw(guide.getWindow().getDecorView(), 0xFFFFFFFF), "news.png");
        for (int i = 0; i < 4; i++) {
            org.junit.Assert.assertFalse(guide.isFinishing());
            guide.onKeyUp(android.view.KeyEvent.KEYCODE_ENTER, new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER));
        }
        org.junit.Assert.assertTrue(guide.isFinishing());
        while (shadowOf(app).getNextStartedActivity() != null) { }

        Robolectric.buildActivity(io.github.moooooomin.key2launcher.LauncherActivity.class).setup();
        org.junit.Assert.assertNull(shadowOf(app).getNextStartedActivity());
    }

    /** Someone new sees the whole tutorial, and not the news after it. */
    @Test
    public void noNewsAfterTheTutorial() throws Exception {
        OnboardingActivity guide = Robolectric.buildActivity(OnboardingActivity.class).setup().get();
        Method finish = OnboardingActivity.class.getDeclaredMethod("finishTutorial");
        finish.setAccessible(true);
        finish.invoke(guide);
        android.app.Application app = org.robolectric.RuntimeEnvironment.getApplication();
        while (shadowOf(app).getNextStartedActivity() != null) { }
        Robolectric.buildActivity(io.github.moooooomin.key2launcher.LauncherActivity.class).setup();
        org.junit.Assert.assertNull(shadowOf(app).getNextStartedActivity());
    }

    /** The last step of the first-run setup, with the note about the extra features. */
    @Test
    public void setupLastStep() throws Exception {
        android.content.Intent intent = new android.content.Intent(org.robolectric.RuntimeEnvironment.getApplication(),
                io.github.moooooomin.key2launcher.SettingsActivity.class)
                .putExtra(io.github.moooooomin.key2launcher.SettingsActivity.EXTRA_SETUP, true);
        io.github.moooooomin.key2launcher.SettingsActivity activity = org.robolectric.Robolectric
                .buildActivity(io.github.moooooomin.key2launcher.SettingsActivity.class, intent).setup().get();
        java.lang.reflect.Method show = activity.getClass().getDeclaredMethod("showStep", int.class);
        show.setAccessible(true);
        show.invoke(activity, 4);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.view.View root = activity.getWindow().getDecorView();
        java.util.List<android.widget.ScrollView> scrolls = Shots.find(root, android.widget.ScrollView.class);
        if (!scrolls.isEmpty()) scrolls.get(0).fullScroll(android.view.View.FOCUS_DOWN);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        Shots.save(Shots.draw(root, 0xFFFFFFFF), "setup_last.png");
    }
}
