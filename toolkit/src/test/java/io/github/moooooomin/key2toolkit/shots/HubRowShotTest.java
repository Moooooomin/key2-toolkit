package io.github.moooooomin.key2toolkit.shots;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.widget.NestedScrollView;

import com.google.android.material.materialswitch.MaterialSwitch;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

import io.github.moooooomin.key2toolkit.MainActivity;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2toolkit.hub.HubStore;

/** The toolkit home and the '키보드 허브' screen's switch (off by default); renders build/shots/toolkit_main_hub.png. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class HubRowShotTest {

    private static <T extends View> void collect(View v, Class<T> type, List<T> out) {
        if (type.isInstance(v)) out.add(type.cast(v));
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), type, out);
        }
    }

    @Test
    public void hubSwitch() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        ToolkitPrefs.get(app).edit().putBoolean(ToolkitPrefs.ONBOARDING_DONE, true).apply();
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        shadowOf(Looper.getMainLooper()).idle();
        View decor = activity.getWindow().getDecorView();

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
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, "toolkit_main_hub.png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }

        // The home screen has no switches: the Hub's switch is on its own screen, with its animation.
        List<MaterialSwitch> switches = new ArrayList<>();
        collect(decor, MaterialSwitch.class, switches);
        assertEquals(0, switches.size());

        io.github.moooooomin.key2toolkit.hub.HubActivity hubScreen =
                Robolectric.buildActivity(io.github.moooooomin.key2toolkit.hub.HubActivity.class).setup().get();
        shadowOf(Looper.getMainLooper()).idle();
        collect(hubScreen.getWindow().getDecorView(), MaterialSwitch.class, switches);
        assertEquals(1, switches.size());
        MaterialSwitch hub = switches.get(0);
        assertFalse(hub.isChecked());
        assertFalse(HubStore.enabled(app));

        // Turning it on without notification access goes to the access page.
        hub.setChecked(true);
        assertTrue(HubStore.enabled(app));
        Intent next = shadowOf(app).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS, next.getAction());
        hub.setChecked(false);
        assertFalse(HubStore.enabled(app));
    }
}
