package io.github.moooooomin.key2launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.provider.Settings;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

import io.github.moooooomin.key2.common.search.SettingsPages;

/** Settings pages are found by the words people type, not only by their exact name. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class SettingsPagesTest {

    private static void first(String query, String action) {
        List<SettingsPages.Page> found = SettingsPages.find(query, 3);
        assertTrue(query, !found.isEmpty());
        assertEquals(query, action, found.get(0).action);
    }

    @Test
    public void otherWordsWorkToo() {
        first("wifi", Settings.ACTION_WIFI_SETTINGS);
        first("wi-fi", Settings.ACTION_WIFI_SETTINGS);
        first("와이파이", Settings.ACTION_WIFI_SETTINGS);
        first("ㅇㅇㅍㅇ", Settings.ACTION_WIFI_SETTINGS);
        first("blue", Settings.ACTION_BLUETOOTH_SETTINGS);
    }

    @Test
    public void nothingForOtherWords() {
        assertEquals(0, SettingsPages.find("zzzz", 3).size());
    }
}
