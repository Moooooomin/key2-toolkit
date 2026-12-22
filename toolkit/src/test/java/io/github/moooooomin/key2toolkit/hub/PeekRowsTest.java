package io.github.moooooomin.key2toolkit.hub;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

import io.github.moooooomin.key2toolkit.keys.KeyShortcutService;
import io.github.moooooomin.key2toolkit.peek.PeekOverlay;

/** Peek shows over the lock screen: there it must not give away titles or text. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class PeekRowsTest {

    private static HubItem item(String pkg, String title, long when) {
        return new HubItem(pkg + when, pkg, "앱 " + pkg, title, "비밀 내용", when, null, null, null, null, false, false);
    }

    private final List<HubItem> items = Arrays.asList(item("chat", "엄마", 30), item("mail", "은행", 20), item("chat", "친구", 10));

    @Test
    public void lockedShowsOnlyAppsAndCounts() {
        List<PeekOverlay.Row> rows = KeyShortcutService.peekRows(items, true);
        assertEquals(2, rows.size());
        assertEquals("앱 chat", rows.get(0).app);
        assertEquals("알림 2개", rows.get(0).text);
        assertEquals("알림 1개", rows.get(1).text);
        for (PeekOverlay.Row r : rows) assertNull(r.title);
    }

    @Test
    public void unlockedShowsThemAll() {
        List<PeekOverlay.Row> rows = KeyShortcutService.peekRows(items, false);
        assertEquals(3, rows.size());
        assertEquals("엄마", rows.get(0).title);
        assertEquals("비밀 내용", rows.get(0).text);
    }
}
