package io.github.moooooomin.key2launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class BackupTest {

    @Test
    public void roundTripKeepsLayoutAndSettingsButNotWidgets() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        HomeStore store = new HomeStore(c);
        TreeMap<Integer, String> cells = new TreeMap<>();
        cells.put(HomeStore.index(0, 0), "com.a/.Main");
        cells.put(HomeStore.index(1, 0), HomeStore.widget(9, 2, 2));
        cells.put(HomeStore.index(3, 0), HomeStore.shortcut("com.b", "s1"));
        store.save(0, cells);
        store.setDockSlot(1, "com.c/.Main");
        Set<String> known = new HashSet<>();
        known.add("com.a/.Main");
        store.setKnownApps(known);
        LauncherPrefs.get(c).edit().putInt(LauncherPrefs.GRID_COLUMNS, 4).putBoolean(LauncherPrefs.LABELS_HOME, false)
                .putFloat(LauncherPrefs.CITY_LAT, 35.1f).apply();
        new AppOverrides(c).setLabel("com.a/.Main", "에이");

        JSONObject backup = new JSONObject(Backup.export(c).toString());   // through text, as in the file

        LauncherPrefs.get(c).edit().clear().apply();
        store.save(0, new TreeMap<>());
        new AppOverrides(c).clear("com.a/.Main");

        int dropped = Backup.restore(c, backup);
        assertEquals(1, dropped);
        TreeMap<Integer, String> back = new HomeStore(c).cells(0, 5);
        assertEquals("com.a/.Main", back.get(HomeStore.index(0, 0)));
        assertEquals(HomeStore.shortcut("com.b", "s1"), back.get(HomeStore.index(3, 0)));
        assertFalse(back.containsKey(HomeStore.index(1, 0)));            // the widget is left out
        assertEquals("com.c/.Main", new HomeStore(c).dock().get(1));
        assertTrue(new HomeStore(c).knownApps().contains("com.a/.Main"));
        assertEquals(4, LauncherPrefs.gridColumns(c));
        assertFalse(LauncherPrefs.labelsHome(c));
        assertEquals(35.1, LauncherPrefs.cityLat(c), 0.01);
        assertEquals("에이", new AppOverrides(c).label("com.a/.Main"));
    }

    @Test(expected = org.json.JSONException.class)
    public void refusesOtherFiles() throws Exception {
        Backup.restore(RuntimeEnvironment.getApplication(), new JSONObject().put("app", "something else"));
    }
}
