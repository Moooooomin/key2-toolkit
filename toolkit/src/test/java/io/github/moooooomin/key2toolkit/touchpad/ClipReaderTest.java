package io.github.moooooomin.key2toolkit.touchpad;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

/** The clipboard service's parameters in each Android version. */
public class ClipReaderTest {

    private static final String SHELL = "com.android.shell";

    @Test
    public void fillsEachVersionsParameters() {
        Object listener = new Object();
        assertArrayEquals("Android 11", new Object[] {SHELL, 0}, ClipReader.arguments(new Class<?>[] {String.class, int.class}, null));
        assertArrayEquals("Android 13", new Object[] {SHELL, null, 0},
                ClipReader.arguments(new Class<?>[] {String.class, String.class, int.class}, null));
        assertArrayEquals("Android 14", new Object[] {SHELL, null, 0, 0},
                ClipReader.arguments(new Class<?>[] {String.class, String.class, int.class, int.class}, null));
        assertArrayEquals("listener", new Object[] {listener, SHELL, null, 0, 0},
                ClipReader.arguments(new Class<?>[] {Object.class, String.class, String.class, int.class, int.class}, listener));
    }
}
