package io.github.moooooomin.key2toolkit.clip;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ClipStoreTest {

    @Before
    public void empty() {
        ClipStore.clear();
    }

    @Test
    public void newestFirstWithoutRepeatsOrSecrets() {
        ClipStore.add("a", false);
        ClipStore.add("b", false);
        ClipStore.add("a", false);
        ClipStore.add("password", true);
        ClipStore.add("  \n", false);
        assertEquals(Arrays.asList("a", "b"), ClipStore.all());
        for (int i = 0; i < 100; i++) ClipStore.add("n" + i, false);
        assertEquals(ClipStore.MAX, ClipStore.all().size());
        assertEquals("n99", ClipStore.all().get(0));
    }

    @Test
    public void offByDefaultAndTurningItOffForgets() {
        Context c = RuntimeEnvironment.getApplication();
        assertFalse(ClipStore.enabled(c));
        ClipStore.setEnabled(c, true);
        ClipStore.add("a", false);
        ClipStore.setEnabled(c, false);
        assertTrue(ClipStore.all().isEmpty());
    }
}
