package io.github.moooooomin.key2toolkit.hub;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;

import io.github.moooooomin.key2.common.hub.HubContract;

/**
 * The keyboard Hub for the KEY2 launcher (same signing key only: read and write need the signature
 * permission {@link HubContract#PERMISSION}, and {@link #call} checks it again because the framework
 * doesn't for call()). See {@link HubContract} for the methods and keys. Observers of
 * {@link HubContract#URI} are told when the items, the switch or the listener connection change.
 */
public class HubProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        return true;
    }

    @Nullable
    @Override
    public Bundle call(@NonNull String method, @Nullable String arg, @Nullable Bundle extras) {
        Context context = getContext();
        if (context == null) return null;
        context.enforceCallingOrSelfPermission(HubContract.PERMISSION, "KEY2 apps only");
        if (HubContract.METHOD_LIST.equals(method)) {
            return list(context);
        }
        if (HubContract.METHOD_DISMISS.equals(method)) {
            Bundle out = new Bundle();
            out.putBoolean(HubContract.OK, arg != null && HubStore.dismiss(arg));
            return out;
        }
        return null;
    }

    static Bundle list(Context context) {
        boolean enabled = HubStore.enabled(context);
        Bundle out = new Bundle();
        out.putInt(HubContract.VERSION, HubContract.CURRENT_VERSION);
        out.putBoolean(HubContract.ENABLED, enabled);
        out.putBoolean(HubContract.ACCESS, HubStore.connected());
        ArrayList<Bundle> items = new ArrayList<>();
        if (enabled) {
            for (HubItem item : HubStore.items()) items.add(item.toBundle());
        }
        out.putParcelableArrayList(HubContract.ITEMS, items);
        return out;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        return null;   // everything goes through call()
    }

    @Nullable @Override public String getType(@NonNull Uri uri) { return null; }
    @Nullable @Override public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) { return null; }
    @Override public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) { return 0; }
    @Override public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection, @Nullable String[] selectionArgs) { return 0; }
}
