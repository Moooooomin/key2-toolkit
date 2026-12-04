package io.github.moooooomin.key2launcher;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import java.util.Map;

/**
 * Read-only view of the launcher's letter shortcuts for the KEY2 toolkit (Speed key + letter).
 * Protected by a signature permission: only apps signed with the same key can read it.
 * Rows: {@code key} ("L_a" = long press of A, "S_a" = short press) and {@code json}.
 */
public class ShortcutProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        MatrixCursor out = new MatrixCursor(new String[] {"key", "json"});
        SharedPreferences prefs = getContext().getSharedPreferences("letter_shortcuts", android.content.Context.MODE_PRIVATE);
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getValue() instanceof String) out.addRow(new Object[] {e.getKey(), e.getValue()});
        }
        return out;
    }

    @Override public String getType(Uri uri) { return "vnd.android.cursor.dir/vnd.key2.shortcut"; }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException("read only"); }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { throw new UnsupportedOperationException("read only"); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { throw new UnsupportedOperationException("read only"); }
}
