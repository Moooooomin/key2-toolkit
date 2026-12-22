package io.github.moooooomin.key2toolkit.keys;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Speed + letter answers from memory; the Speed key going down reads the launcher's shortcuts again. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class SharedShortcutsTest {

    public static class FakeLauncher extends ContentProvider {
        static volatile String app = "com.example.one";
        static volatile int queries;

        @Override public boolean onCreate() { return true; }
        @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
            MatrixCursor c = new MatrixCursor(new String[] {"key", "json"});
            c.addRow(new Object[] {"S_y", "{\"type\":\"APP\",\"value\":\"short/.Main\",\"label\":\"\"}"});
            c.addRow(new Object[] {"L_y", "{\"type\":\"APP\",\"value\":\"" + app + "/.Main\",\"label\":\"\"}"});
            queries++;
            return c;
        }
        @Override public String getType(Uri u) { return null; }
        @Override public Uri insert(Uri u, ContentValues v) { return null; }
        @Override public int delete(Uri u, String s, String[] a) { return 0; }
        @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
    }

    @Test
    public void lettersDontAskTheLauncher() throws Exception {
        Application context = RuntimeEnvironment.getApplication();
        Robolectric.setupContentProvider(FakeLauncher.class, "io.github.moooooomin.key2launcher.shortcuts");

        assertEquals("com.example.one/.Main", SharedShortcuts.lookup(context, 'y').value);   // the long press wins
        assertNull(SharedShortcuts.lookup(context, 'z'));
        assertEquals(1, FakeLauncher.queries);

        FakeLauncher.app = "com.example.two";   // changed in the launcher
        SharedShortcuts.refresh(context);       // Speed goes down
        for (int i = 0; i < 100 && !SharedShortcuts.lookup(context, 'y').value.startsWith("com.example.two"); i++) Thread.sleep(20);
        assertEquals("com.example.two/.Main", SharedShortcuts.lookup(context, 'y').value);
        assertEquals(2, FakeLauncher.queries);
    }
}
