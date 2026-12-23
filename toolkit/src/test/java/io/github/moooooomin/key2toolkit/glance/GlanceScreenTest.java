package io.github.moooooomin.key2toolkit.glance;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import io.github.moooooomin.key2toolkit.dots.DotsProvider;

/** The glance screen shows every icon whole. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w411dp-h617dp-port-420dpi")
public class GlanceScreenTest {

    private int icons;

    private void inside(View v) {
        ViewGroup parent = (ViewGroup) v.getParent();
        if (v instanceof ImageView) {
            icons++;
            assertTrue("cut off", v.getHeight() > 0 && v.getTop() >= 0 && v.getBottom() <= parent.getHeight());
        }
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) inside(((ViewGroup) v).getChildAt(i));
    }

    @Test
    public void noIconIsCutOff() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Map<String, Integer> waiting = new HashMap<>();
        for (String p : new String[] {"a", "b", "c"}) waiting.put(p, 1);
        Method update = DotsProvider.class.getDeclaredMethod("update", Context.class, Map.class);
        update.setAccessible(true);
        update.invoke(null, c, waiting);
        GlanceScreenActivity a = Robolectric.buildActivity(GlanceScreenActivity.class,
                new Intent(c, GlanceScreenActivity.class).putExtra(GlanceScreenActivity.EXTRA_PACKAGE, c.getPackageName())).setup().get();
        inside(((ViewGroup) a.findViewById(android.R.id.content)).getChildAt(0));
        assertEquals(4, icons);
        update.invoke(null, c, new HashMap<String, Integer>());
    }
}
