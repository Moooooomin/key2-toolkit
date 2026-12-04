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
        long[][] moments = {{1200, 3000}, {1500, 3200}, {900, 3800}, {1000, 2600}, {2200, 6300}, {1300, 4600}, {2000, 6000}, {800, 800}};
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
