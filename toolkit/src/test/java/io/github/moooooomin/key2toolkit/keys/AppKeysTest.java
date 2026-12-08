package io.github.moooooomin.key2toolkit.keys;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.KeyEvent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.moooooomin.key2toolkit.ToolkitPrefs;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class AppKeysTest {

    private Context c;

    @Before
    public void setUp() {
        c = RuntimeEnvironment.getApplication();
        ToolkitPrefs.get(c).edit().clear().commit();
        AppKeys.reset();
    }

    @Test
    public void defaultsAreTheBlackBerryStyleKeys() {
        Map<Integer, String> single = AppKeys.effectiveMap(c, "com.android.chrome", AppKeys.SINGLE);
        assertEquals(AppKeys.SCROLL_PAGE_DOWN, single.get(KeyEvent.KEYCODE_SPACE));
        assertEquals(AppKeys.SCROLL_PAGE_UP, single.get(KeyEvent.KEYCODE_SPACE | AppKeys.SHIFT));
        assertEquals(AppKeys.SCROLL_TOP, single.get(KeyEvent.KEYCODE_T));
        assertEquals(AppKeys.SCROLL_BOTTOM, single.get(KeyEvent.KEYCODE_B));
        Map<Integer, String> pc = AppKeys.effectiveMap(c, "com.android.chrome", AppKeys.PC);
        assertEquals(KeyEvent.KEYCODE_ESCAPE, AppKeys.pcKeyCode(pc.get(KeyEvent.KEYCODE_Q)));
        assertEquals(KeyEvent.KEYCODE_DPAD_UP, AppKeys.pcKeyCode(pc.get(KeyEvent.KEYCODE_W)));
        assertEquals(KeyEvent.KEYCODE_SYM, AppKeys.layerKey(c));
    }

    @Test
    public void singleKeysAreOffInTheLauncherAndTerminals() {
        assertTrue(AppKeys.activeIn(c, "com.android.chrome", AppKeys.SINGLE));
        assertFalse(AppKeys.activeIn(c, "io.github.moooooomin.key2launcher", AppKeys.SINGLE));
        assertFalse(AppKeys.activeIn(c, "com.termux", AppKeys.SINGLE));
        assertTrue(AppKeys.activeIn(c, "com.termux", AppKeys.PC));   // Esc etc. still useful there
        assertFalse(AppKeys.activeIn(c, null, AppKeys.SINGLE));
    }

    @Test
    public void anAppCanTurnLayersOnOrOffAndHaveItsOwnKeys() {
        AppKeys.setActiveIn(c, "com.termux", AppKeys.SINGLE, true);
        assertTrue(AppKeys.activeIn(c, "com.termux", AppKeys.SINGLE));
        AppKeys.setActiveIn(c, "com.android.chrome", AppKeys.PC, false);
        assertFalse(AppKeys.activeIn(c, "com.android.chrome", AppKeys.PC));

        assertNull(AppKeys.map(c, "com.android.chrome", AppKeys.SINGLE));
        Map<Integer, String> own = new LinkedHashMap<>();
        own.put(KeyEvent.KEYCODE_J, AppKeys.SCROLL_DOWN);
        AppKeys.setMap(c, "com.android.chrome", AppKeys.SINGLE, own);
        AppKeys.reset();   // read back from storage
        Map<Integer, String> mine = AppKeys.effectiveMap(c, "com.android.chrome", AppKeys.SINGLE);
        assertEquals(AppKeys.SCROLL_DOWN, mine.get(KeyEvent.KEYCODE_J));
        assertNull(mine.get(KeyEvent.KEYCODE_SPACE));
        // Other apps keep the keys of all apps.
        assertEquals(AppKeys.SCROLL_PAGE_DOWN, AppKeys.effectiveMap(c, "org.mozilla.firefox", AppKeys.SINGLE).get(KeyEvent.KEYCODE_SPACE));

        AppKeys.removeApp(c, "com.android.chrome");
        assertTrue(AppKeys.activeIn(c, "com.android.chrome", AppKeys.PC));
        assertNull(AppKeys.map(c, "com.android.chrome", AppKeys.SINGLE));
    }

    @Test
    public void turningALayerOffForAllAppsKeepsAppsThatSaidOn() {
        AppKeys.setEnabled(c, AppKeys.SINGLE, false);
        assertFalse(AppKeys.activeIn(c, "com.android.chrome", AppKeys.SINGLE));
        AppKeys.setActiveIn(c, "com.android.chrome", AppKeys.SINGLE, true);
        assertTrue(AppKeys.activeIn(c, "com.android.chrome", AppKeys.SINGLE));
    }

    @Test
    public void namesReadWell() {
        assertEquals("Shift + Space", AppKeys.keyName(KeyEvent.KEYCODE_SPACE | AppKeys.SHIFT));
        assertEquals("T", AppKeys.keyName(KeyEvent.KEYCODE_T));
        assertEquals("F5", AppKeys.pcKeyName(KeyEvent.KEYCODE_F5));
        assertEquals("한 화면 아래로", AppKeys.actionName(AppKeys.SCROLL_PAGE_DOWN));
    }

    @Test
    public void remapsAreStored() {
        KeyTweaks.setRemap(c, 228, KeyTweaks.TO_SHIFT);   // any key code, e.g. the KEY2's $ key
        assertEquals(KeyTweaks.TO_SHIFT, KeyTweaks.remaps(c).get(228));
        KeyTweaks.setRemap(c, 228, null);
        assertNull(KeyTweaks.remaps(c).get(228));
        assertTrue(KeyTweaks.protectedKey(KeyEvent.KEYCODE_BACK));
        assertTrue(KeyTweaks.protectedKey(KeyEvent.KEYCODE_SHIFT_LEFT));
    }
}
