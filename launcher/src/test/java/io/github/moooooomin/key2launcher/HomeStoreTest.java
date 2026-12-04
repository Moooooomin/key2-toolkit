package io.github.moooooomin.key2launcher;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Set;
import java.util.TreeMap;

public class HomeStoreTest {

    @Test
    public void itemStrings() {
        String w = HomeStore.widget(42, 4, 2);
        assertTrue(HomeStore.isWidget(w));
        assertEquals(42, HomeStore.widgetId(w));
        assertEquals(4, HomeStore.spanX(w));
        assertEquals(2, HomeStore.spanY(w));
        assertEquals(5, HomeStore.spanX(HomeStore.clock(5, 2)));
        assertTrue(HomeStore.isApp("com.example/.Main"));
        assertEquals(1, HomeStore.spanY("com.example/.Main"));
    }

    @Test
    public void spansBlockCellsAndNearestFreeSkipsThem() {
        TreeMap<Integer, String> cells = new TreeMap<>();
        cells.put(HomeStore.index(2, 0), HomeStore.clock(5, 2));       // rows 2-3, all 5 columns
        cells.put(HomeStore.index(0, 0), "a/.A");
        Set<Integer> occ = HomeStore.occupied(cells, -1);
        assertTrue(occ.contains(HomeStore.index(3, 4)));
        assertFalse(HomeStore.fits(occ, HomeStore.index(1, 0), 2, 2, 5, 5));   // would overlap the clock
        assertTrue(HomeStore.fits(occ, HomeStore.index(0, 1), 2, 2, 5, 5));
        assertEquals(HomeStore.index(0, 1), HomeStore.nearestFree(occ, HomeStore.index(0, 0), 1, 1, 5, 5));
        assertEquals(-1, HomeStore.nearestFree(occ, 0, 5, 3, 5, 5));
    }

    @Test
    public void defaultPageFollowsDeletedPages() {
        assertEquals(0, HomeStore.pageAfterDelete(0, 2));   // before the deleted page: unchanged
        assertEquals(2, HomeStore.pageAfterDelete(3, 1));   // after it: one step left
        assertEquals(1, HomeStore.pageAfterDelete(2, 2));   // the deleted page itself: the one before
        assertEquals(0, HomeStore.pageAfterDelete(0, 0));   // first page deleted: the new first page
    }

    @Test
    public void shortcutAndStackItems() {
        String sc = HomeStore.shortcut("com.android.chrome", "new|tab=1:x");
        assertTrue(HomeStore.isShortcut(sc));
        assertFalse(HomeStore.isApp(sc));
        assertFalse(sc.contains("|") || sc.contains("="));          // safe inside the "index=item|…" list
        assertEquals("com.android.chrome", HomeStore.shortcutPackage(sc));
        assertEquals("new|tab=1:x", HomeStore.shortcutId(sc));
        assertEquals(1, HomeStore.spanX(sc));
        String st = HomeStore.stack(7, 4, 2);
        assertTrue(HomeStore.isStack(st));
        assertFalse(HomeStore.isApp(st));
        assertEquals(7, HomeStore.stackId(st));
        assertEquals(4, HomeStore.spanX(st));
        assertEquals(2, HomeStore.spanY(st));
        assertEquals(HomeStore.stack(7, 3, 3), HomeStore.resized(st, 3, 3));
        assertEquals(HomeStore.widget(5, 2, 1), HomeStore.resized(HomeStore.widget(5, 4, 2), 2, 1));
    }

    @Test
    public void anchorCoveringFindsSpanningItems() {
        TreeMap<Integer, String> cells = new TreeMap<>();
        cells.put(HomeStore.index(1, 1), HomeStore.widget(3, 2, 2));   // rows 1-2, columns 1-2
        cells.put(HomeStore.index(0, 0), "a/.A");
        assertEquals(HomeStore.index(1, 1), HomeStore.anchorCovering(cells, HomeStore.index(2, 2)));
        assertEquals(HomeStore.index(0, 0), HomeStore.anchorCovering(cells, HomeStore.index(0, 0)));
        assertEquals(-1, HomeStore.anchorCovering(cells, HomeStore.index(0, 3)));
    }
}
