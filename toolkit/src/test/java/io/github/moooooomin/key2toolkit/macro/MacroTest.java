package io.github.moooooomin.key2toolkit.macro;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.moooooomin.key2toolkit.keys.AppKeys;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class MacroTest {

    private final Context c = RuntimeEnvironment.getApplication();
    private final List<String> log = new ArrayList<>();
    private boolean noField;
    private int stopped;

    private final MacroRunner runner = new MacroRunner(new Handler(Looper.getMainLooper()), new MacroRunner.Host() {
        @Override public boolean type(String text) { log.add("type " + text); return !noField; }
        @Override public boolean chord(int meta, int key) { log.add("chord " + ((meta & KeyEvent.META_CTRL_ON) != 0) + " " + key); return true; }
        @Override public boolean open(String pkg) { log.add("open " + pkg); return true; }
        @Override public boolean perform(String action) { log.add("do " + action); return true; }
    }, () -> stopped++);

    private static void pass(long ms) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    @Test
    public void stepsRunInOrderWithTheirPauses() {
        runner.run(Arrays.asList("text:a:b", "wait:2000", MacroStore.ctrl(KeyEvent.KEYCODE_A), "app:x.y", AppKeys.HOME));
        assertEquals(Arrays.asList("type a:b"), log);
        pass(1900);
        assertEquals("still waiting", 1, log.size());
        pass(600);
        assertEquals(Arrays.asList("type a:b", "chord true " + KeyEvent.KEYCODE_A, "open x.y"), log);
        pass(2000);
        assertEquals("do " + AppKeys.HOME, log.get(3));
        assertFalse(runner.running());
        assertEquals(0, stopped);
    }

    @Test
    public void aKeyOrAFailedStepStopsIt() {
        runner.run(Arrays.asList("wait:1000", "text:never"));
        runner.cancel();
        pass(5000);
        assertTrue(log.isEmpty());
        assertEquals("stopped on purpose: nothing to say", 0, stopped);

        noField = true;
        runner.run(Arrays.asList("text:hi", AppKeys.HOME));
        pass(5000);
        assertEquals("no Enter or Home after a text that didn't go in", Arrays.asList("type hi"), log);
        assertEquals(1, stopped);
    }

    /** A macro inside a macro could run for ever. */
    @Test
    public void aMacroStartsNoOther() {
        runner.run(Arrays.asList(MacroStore.action("me"), "text:x"));
        pass(5000);
        assertEquals(Arrays.asList("type x"), log);
    }

    @Test
    public void savedAndDescribed() {
        Map<String, List<String>> all = new LinkedHashMap<>();
        all.put("인사: \"안녕\"", Arrays.asList("text:줄 1\n줄 2", "wait:500", "wait:2000", MacroStore.ctrl(KeyEvent.KEYCODE_V), "app:a.b"));
        MacroStore.save(c, all);
        assertEquals(all, MacroStore.all(c));
        List<String> words = new ArrayList<>();
        for (String s : all.values().iterator().next()) words.add(MacroStore.describe(s, p -> "앱(" + p + ")"));
        assertEquals("0.5초 기다리기", words.get(1));
        assertEquals("2초 기다리기", words.get(2));
        assertEquals("Ctrl + V", words.get(3));
        assertTrue(words.get(4), words.get(4).endsWith("앱(a.b)"));
        assertTrue(MacroStore.needsShizuku(MacroStore.ctrl(KeyEvent.KEYCODE_V)));
        assertFalse(MacroStore.needsShizuku("text:key:1"));
    }

    @Test
    public void itsKeyFollowsTheNameAndGoesWithIt() {
        Map<Integer, String> keys = new LinkedHashMap<>(AppKeys.map(c, null, AppKeys.PC));
        int before = keys.size();
        keys.put(KeyEvent.KEYCODE_H, MacroStore.action("a"));
        AppKeys.setMap(c, null, AppKeys.PC, keys);
        AppKeys.replaceAction(c, MacroStore.action("a"), MacroStore.action("b"));
        assertEquals("b", MacroStore.nameOf(AppKeys.map(c, null, AppKeys.PC).get(KeyEvent.KEYCODE_H)));
        AppKeys.replaceAction(c, MacroStore.action("b"), null);
        assertNull(AppKeys.map(c, null, AppKeys.PC).get(KeyEvent.KEYCODE_H));
        assertEquals("the other keys stay", before, AppKeys.map(c, null, AppKeys.PC).size());
        assertNull(MacroStore.nameOf(AppKeys.HOME));
    }
}
