package io.github.moooooomin.key2toolkit.dots;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import java.util.HashMap;
import java.util.Map;

/**
 * Which apps have notifications, for the KEY2 launcher (same signing key only: the read permission
 * is a signature permission). Columns {@code package} and {@code count} (how many notifications).
 * Observers of {@link #URI} are told when they change.
 */
public class DotsProvider extends ContentProvider {

    public static final String AUTHORITY = "io.github.moooooomin.key2toolkit.dots";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);

    private static final Map<String, Integer> packages = new HashMap<>();

    static void update(Context context, Map<String, Integer> current) {
        synchronized (packages) {
            if (packages.equals(current)) return;
            packages.clear();
            packages.putAll(current);
        }
        context.getContentResolver().notifyChange(URI, null);
    }

    /** Package to number of notifications, as of now. */
    public static Map<String, Integer> counts() {
        synchronized (packages) {
            return new HashMap<>(packages);
        }
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(new String[] {"package", "count"});
        synchronized (packages) {
            for (Map.Entry<String, Integer> e : packages.entrySet()) cursor.addRow(new Object[] {e.getKey(), e.getValue()});
        }
        return cursor;
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
