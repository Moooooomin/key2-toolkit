package io.github.moooooomin.key2toolkit.shots;

import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.widget.NestedScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2toolkit.onboarding.DemoView;

/**
 * Every feature screen starts with its animation: renders each screen's whole content and the newer
 * scenes as sheets of six moments to build/shots (looked at by hand), and checks each screen has one.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class FeatureScreensShotTest {

    private static final Class<?>[] SCREENS = {
        io.github.moooooomin.key2toolkit.ime.IndicatorActivity.class,
        io.github.moooooomin.key2toolkit.lang.LangKeyActivity.class,
        io.github.moooooomin.key2toolkit.keys.SpeedKeyActivity.class,
        io.github.moooooomin.key2toolkit.keys.AppKeysActivity.class,
        io.github.moooooomin.key2toolkit.keys.KeyTweaksActivity.class,
        io.github.moooooomin.key2toolkit.shade.PrivacyShadeActivity.class,
        io.github.moooooomin.key2toolkit.command.CommandHelpActivity.class,
        io.github.moooooomin.key2toolkit.text.SnippetsActivity.class,
        io.github.moooooomin.key2toolkit.dots.DotsActivity.class,
        io.github.moooooomin.key2toolkit.hub.HubActivity.class,
        io.github.moooooomin.key2toolkit.touchpad.TouchpadActivity.class,
        io.github.moooooomin.key2toolkit.macro.MacrosActivity.class,
        io.github.moooooomin.key2toolkit.clip.ClipHistoryActivity.class,
        io.github.moooooomin.key2toolkit.glance.GlanceActivity.class,
    };

    private static <T extends View> void collect(View v, Class<T> type, List<T> out) {
        if (type.isInstance(v)) out.add(type.cast(v));
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), type, out);
        }
    }

    private static void write(Bitmap b, String name) throws Exception {
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    /** Settings' own texts (the service names) in the language the tests run in. */
    @org.junit.Before
    public void language() {
        if (!"en".equals(System.getProperty("key2.lang"))) org.robolectric.RuntimeEnvironment.setQualifiers("+ko");
    }

    private static void idle(long ms) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void everyScreenStartsWithItsAnimation() throws Exception {
        for (Class<?> cls : SCREENS) {
            Activity activity = Robolectric.buildActivity((Class<? extends Activity>) cls).setup().get();
            idle(1800);
            View decor = activity.getWindow().getDecorView();
            List<DemoView> demos = new ArrayList<>();
            collect(decor, DemoView.class, demos);
            assertTrue(cls.getSimpleName() + " has no animation", !demos.isEmpty());

            List<NestedScrollView> scrolls = new ArrayList<>();
            collect(decor, NestedScrollView.class, scrolls);
            View content = scrolls.get(0).getChildAt(0);
            content.measure(View.MeasureSpec.makeMeasureSpec(decor.getWidth(), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            content.layout(0, 0, content.getMeasuredWidth(), content.getMeasuredHeight());
            Bitmap b = Bitmap.createBitmap(content.getWidth(), content.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.drawColor(0xFFFFFFFF);
            content.draw(c);
            write(b, "screen_" + cls.getSimpleName() + ".png");
        }
    }

    /** The scenes added for the screens that had none, each at six moments. */
    @Test
    public void newScenes() throws Exception {
        Activity activity = Robolectric.buildActivity(io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity.class).setup().get();
        int[] scenes = {DemoView.INDICATOR, DemoView.LANG_KEY, DemoView.CALC, DemoView.CONTACT, DemoView.ACCESSIBILITY,
                DemoView.SNIPPET, DemoView.RESTRICTED, DemoView.COMMAND, DemoView.SHADE_PAD, DemoView.SHADE,
                DemoView.MACRO, DemoView.CLIP, DemoView.GLANCE, DemoView.TOKENS, DemoView.SHADE_AUTO};
        float[] seconds = {7f, 6.4f, 5.2f, 5.8f, 8.5f, 4.8f, 6f, 5.4f, 6.4f, 5.4f, 6f, 6f, 5.4f, 5.6f, 5.6f};
        float[][] at = {
            {0.12f, 0.3f, 0.5f, 0.6f, 0.85f, 0.95f},
            {0.1f, 0.32f, 0.46f, 0.6f, 0.75f, 0.9f},
            {0.2f, 0.42f, 0.5f, 0.6f, 0.75f, 0.9f},
            {0.2f, 0.4f, 0.55f, 0.62f, 0.78f, 0.9f},
            {0.15f, 0.4f, 0.55f, 0.7f, 0.77f, 0.9f},
            {0.2f, 0.4f, 0.5f, 0.65f, 0.8f, 0.95f},
            {0.08f, 0.2f, 0.45f, 0.55f, 0.62f, 0.85f},
            {0.2f, 0.4f, 0.5f, 0.65f, 0.8f, 0.92f},
            {0.1f, 0.3f, 0.45f, 0.6f, 0.7f, 0.85f},
            {0.12f, 0.18f, 0.5f, 0.66f, 0.84f, 0.9f},
            {0.05f, 0.2f, 0.4f, 0.6f, 0.8f, 0.97f},
            {0.05f, 0.15f, 0.35f, 0.5f, 0.66f, 0.85f},
            {0.1f, 0.23f, 0.4f, 0.6f, 0.84f, 0.95f},
            {0.05f, 0.25f, 0.45f, 0.58f, 0.76f, 0.95f},
            {0.1f, 0.2f, 0.3f, 0.5f, 0.83f, 0.95f},
        };
        int w = 300, h = 621;
        for (int i = 0; i < scenes.length; i++) {
            DemoView demo = new DemoView(activity, new int[] {scenes[i]}, false);
            demo.setServiceLabel(activity.getString(io.github.moooooomin.key2toolkit.R.string.service_label));
            demo.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            demo.layout(0, 0, w, h);
            Bitmap sheet = Bitmap.createBitmap(w * at[i].length, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(sheet);
            c.drawColor(0xFF111111);
            demo.setScenes(new int[] {scenes[i]});
            long now = 0;
            for (int k = 0; k < at[i].length; k++) {
                long target = (long) (at[i][k] * seconds[i] * 1000);
                idle(target - now);
                now = target;
                c.save();
                c.translate(k * w, 0);
                demo.draw(c);
                c.restore();
            }
            write(sheet, "scene_" + scenes[i] + ".png");
        }
    }
}
