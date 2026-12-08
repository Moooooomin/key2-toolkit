package io.github.moooooomin.key2toolkit.shots;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;

import io.github.moooooomin.key2toolkit.onboarding.DemoView;

/**
 * Frames for promo GIFs: one loop of each feature animation (the phone alone, on white) as PNG
 * frames in build/promo/scene_NN/. Skipped unless asked for:
 * ./gradlew :toolkit:testDebugUnitTest --tests '*PromoFramesTest' -Ppromo=10 (frames per second).
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class PromoFramesTest {

    private static final int W = 360, H = 745;

    @Test
    public void frames() throws Exception {
        String promo = System.getProperty("key2.promo", "");
        Assume.assumeTrue("promo frames not asked for", !promo.isEmpty());
        if (!"en".equals(System.getProperty("key2.lang"))) org.robolectric.RuntimeEnvironment.setQualifiers("+ko");
        int fps = Integer.parseInt(promo);
        java.lang.reflect.Field secondsField = DemoView.class.getDeclaredField("SECONDS");
        secondsField.setAccessible(true);
        float[] seconds = (float[]) secondsField.get(null);
        Activity activity = Robolectric.buildActivity(io.github.moooooomin.key2toolkit.onboarding.OnboardingActivity.class).setup().get();
        for (int scene = 0; scene < seconds.length; scene++) {
            DemoView demo = new DemoView(activity, new int[] {scene}, false);
            demo.setServiceLabel(activity.getString(io.github.moooooomin.key2toolkit.R.string.service_label));
            demo.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            demo.layout(0, 0, W, H);
            File dir = new File(String.format(java.util.Locale.ROOT, "build/promo/scene_%02d", scene));
            dir.mkdirs();
            File[] old = dir.listFiles();
            if (old != null) for (File f : old) f.delete();
            long total = Math.round(seconds[scene] * 1000);
            int count = Math.max(1, Math.round(seconds[scene] * fps));
            demo.setScenes(new int[] {scene});   // the loop starts now: frame k is at k / count of it
            long now = 0;
            Bitmap frame = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(frame);
            for (int k = 0; k < count; k++) {
                long target = Math.round((double) k * total / count);
                if (target > now) org.robolectric.shadows.ShadowSystemClock.advanceBy(Duration.ofMillis(target - now));   // (idleFor skipped the first step)
                now = target;
                c.drawColor(0xFFFFFFFF);
                demo.draw(c);
                try (FileOutputStream out = new FileOutputStream(new File(dir, String.format(java.util.Locale.ROOT, "%03d.png", k)))) {
                    frame.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
            }
        }
    }

    /** The toolkit's main screen, all of it, as build/promo/main.png (its list of features). */
    @Test
    public void mainScreen() throws Exception {
        Assume.assumeTrue("promo frames not asked for", !System.getProperty("key2.promo", "").isEmpty());
        if (!"en".equals(System.getProperty("key2.lang"))) org.robolectric.RuntimeEnvironment.setQualifiers("+ko");
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        io.github.moooooomin.key2toolkit.ToolkitPrefs.get(app).edit().putBoolean(io.github.moooooomin.key2toolkit.ToolkitPrefs.ONBOARDING_DONE, true).apply();
        Activity activity = Robolectric.buildActivity(io.github.moooooomin.key2toolkit.MainActivity.class).setup().get();
        View decor = activity.getWindow().getDecorView();
        View content = find(decor, androidx.core.widget.NestedScrollView.class).getChildAt(0);
        content.measure(View.MeasureSpec.makeMeasureSpec(decor.getWidth(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        content.layout(0, 0, content.getMeasuredWidth(), content.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(content.getWidth(), content.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        content.draw(c);
        new File("build/promo").mkdirs();
        try (FileOutputStream out = new FileOutputStream("build/promo/main.png")) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static <T extends View> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof android.view.ViewGroup) {
            for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) {
                T found = find(((android.view.ViewGroup) v).getChildAt(i), type);
                if (found != null) return found;
            }
        }
        return null;
    }
}
