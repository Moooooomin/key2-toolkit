package io.github.moooooomin.key2launcher.hub;

import android.app.PendingIntent;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.moooooomin.key2.common.hub.HubContract;

/** Stands in for the KEY2 toolkit's Hub provider in tests (register it with Robolectric.setupContentProvider). */
public class FakeHubProvider extends ContentProvider {

    public static volatile boolean enabled = true;
    public static volatile boolean access = true;
    public static final List<String> dismissed = Collections.synchronizedList(new ArrayList<>());
    private static final List<Bundle> items = new ArrayList<>();

    public static void reset() {
        enabled = true;
        access = true;
        dismissed.clear();
        synchronized (items) {
            items.clear();
        }
    }

    public static void add(Bundle item) {
        synchronized (items) {
            items.add(item);
        }
    }

    /** One item as the toolkit's HubItem.toBundle() writes it. */
    public static Bundle item(String key, String pkg, String app, String title, String text, long when,
                              @Nullable PendingIntent open, @Nullable PendingIntent reply, @Nullable String replyKey,
                              boolean group, boolean autoCancel) {
        Bundle b = new Bundle();
        b.putString(HubContract.KEY, key);
        b.putString(HubContract.PACKAGE, pkg);
        b.putString(HubContract.APP_LABEL, app);
        b.putString(HubContract.TITLE, title);
        b.putString(HubContract.TEXT, text);
        b.putLong(HubContract.WHEN, when);
        if (open != null) b.putParcelable(HubContract.CONTENT_INTENT, open);
        if (reply != null) b.putParcelable(HubContract.REPLY_INTENT, reply);
        if (replyKey != null) b.putString(HubContract.REPLY_KEY, replyKey);
        b.putBoolean(HubContract.GROUP_CONVERSATION, group);
        b.putBoolean(HubContract.AUTO_CANCEL, autoCancel);
        return b;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Nullable
    @Override
    public Bundle call(@NonNull String method, @Nullable String arg, @Nullable Bundle extras) {
        Bundle out = new Bundle();
        if (HubContract.METHOD_LIST.equals(method)) {
            out.putInt(HubContract.VERSION, HubContract.CURRENT_VERSION);
            out.putBoolean(HubContract.ENABLED, enabled);
            out.putBoolean(HubContract.ACCESS, access);
            ArrayList<Bundle> list = new ArrayList<>();
            if (enabled && access) {
                synchronized (items) {
                    list.addAll(items);
                }
            }
            out.putParcelableArrayList(HubContract.ITEMS, list);
            return out;
        }
        if (HubContract.METHOD_DISMISS.equals(method)) {
            boolean found;
            synchronized (items) {
                found = items.removeIf(b -> b.getString(HubContract.KEY, "").equals(arg));
            }
            if (found) {
                dismissed.add(arg);
                if (getContext() != null) getContext().getContentResolver().notifyChange(HubContract.URI, null);
            }
            out.putBoolean(HubContract.OK, found);
            return out;
        }
        return null;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        return null;
    }

    @Nullable @Override public String getType(@NonNull Uri uri) { return null; }
    @Nullable @Override public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) { return null; }
    @Override public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) { return 0; }
    @Override public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection, @Nullable String[] selectionArgs) { return 0; }
}
