package io.github.moooooomin.key2launcher.hub;

import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.core.os.BundleCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.moooooomin.key2.common.hub.HubContract;
import io.github.moooooomin.key2launcher.NotificationDots;
import io.github.moooooomin.key2.common.Tr;

/**
 * The keyboard Hub's data, from the KEY2 toolkit (see {@link HubContract}). The toolkit holds the
 * notifications, only while its '키보드 허브' switch is on; the launcher lists them and opens,
 * answers and clears them itself (it is in the foreground, so Android lets it start the apps).
 * Works with the toolkit missing or older: {@link #load} then says so instead of failing.
 */
public final class HubClient {

    /** Where the two APKs are published (same link as the README). */
    static final String RELEASES = "https://github.com/Moooooomin/key2-toolkit/releases/latest";

    public enum State {
        /** The KEY2 toolkit isn't installed. */
        NO_TOOLKIT,
        /** Installed but older than the Hub. */
        OLD_TOOLKIT,
        /** Installed, but it didn't answer (signed with another key, or it just stopped). */
        UNREACHABLE,
        /** '키보드 허브' is off in the toolkit. */
        OFF,
        /** The toolkit's notification access isn't granted, or its listener isn't connected yet. */
        NO_ACCESS,
        READY
    }

    /** One notification. */
    public static final class Entry {
        @NonNull public final String key;
        @NonNull public final String pkg;
        @NonNull public final String appLabel;
        @NonNull public final String title;
        @NonNull public final String text;
        public final long when;
        @Nullable public final PendingIntent contentIntent;
        @Nullable public final PendingIntent replyIntent;
        @Nullable public final String replyKey;
        @Nullable public final String replyLabel;
        public final boolean groupConversation;
        public final boolean autoCancel;

        Entry(@NonNull String key, @NonNull String pkg, @NonNull String appLabel, @NonNull String title, @NonNull String text,
              long when, @Nullable PendingIntent contentIntent, @Nullable PendingIntent replyIntent, @Nullable String replyKey,
              @Nullable String replyLabel, boolean groupConversation, boolean autoCancel) {
            this.key = key;
            this.pkg = pkg;
            this.appLabel = appLabel;
            this.title = title;
            this.text = text;
            this.when = when;
            this.contentIntent = contentIntent;
            this.replyIntent = replyIntent;
            this.replyKey = replyKey;
            this.replyLabel = replyLabel;
            this.groupConversation = groupConversation;
            this.autoCancel = autoCancel;
        }

        public boolean canReply() {
            return replyIntent != null && replyKey != null;
        }
    }

    /** What the toolkit said, at one moment. */
    public static final class Snapshot {
        @NonNull public final State state;
        /** Newest first; empty unless {@link State#READY}. */
        @NonNull public final List<Entry> entries;
        /** Notification access is granted (for {@link State#NO_ACCESS}: granted, the listener is just not connected yet). */
        public final boolean permitted;

        Snapshot(@NonNull State state, @NonNull List<Entry> entries, boolean permitted) {
            this.state = state;
            this.entries = Collections.unmodifiableList(entries);
            this.permitted = permitted;
        }

        /** The same without one entry (cleared). */
        Snapshot without(String key) {
            List<Entry> rest = new ArrayList<>(entries);
            rest.removeIf(e -> e.key.equals(key));
            return new Snapshot(state, rest, permitted);
        }
    }

    private static final Map<String, Drawable.ConstantState> icons = new HashMap<>();

    private HubClient() {
    }

    /** Asks the toolkit (a call into another app). Not on the main thread. */
    @WorkerThread
    @NonNull
    public static Snapshot load(Context context) {
        Bundle result;
        try {
            result = context.getContentResolver().call(HubContract.URI, HubContract.METHOD_LIST, null, null);
        } catch (SecurityException e) {
            return new Snapshot(State.UNREACHABLE, new ArrayList<>(), false);   // a toolkit signed with another key
        } catch (RuntimeException e) {
            result = null;   // no such provider (older toolkit or none)
        }
        if (result == null) {
            State state = !installed(context) ? State.NO_TOOLKIT
                    : context.getPackageManager().resolveContentProvider(HubContract.AUTHORITY, 0) == null ? State.OLD_TOOLKIT
                    : State.UNREACHABLE;
            return new Snapshot(state, new ArrayList<>(), false);
        }
        boolean permitted = NotificationDots.permitted(context);
        if (!result.getBoolean(HubContract.ENABLED)) return new Snapshot(State.OFF, new ArrayList<>(), permitted);
        if (!result.getBoolean(HubContract.ACCESS)) return new Snapshot(State.NO_ACCESS, new ArrayList<>(), permitted);
        List<Entry> entries = new ArrayList<>();
        ArrayList<Bundle> items = BundleCompat.getParcelableArrayList(result, HubContract.ITEMS, Bundle.class);
        if (items != null) {
            for (Bundle b : items) {
                Entry e = parse(b);
                if (e != null) entries.add(e);
            }
        }
        for (Entry e : entries) cacheIcon(context, e.pkg);
        return new Snapshot(State.READY, entries, true);
    }

    /** One item of the toolkit's "list" result, or null if it has no key. */
    @Nullable
    static Entry parse(@Nullable Bundle b) {
        if (b == null) return null;
        String key = b.getString(HubContract.KEY);
        if (key == null) return null;
        String pkg = b.getString(HubContract.PACKAGE, "");
        PendingIntent reply = BundleCompat.getParcelable(b, HubContract.REPLY_INTENT, PendingIntent.class);
        String replyKey = b.getString(HubContract.REPLY_KEY);
        boolean canReply = reply != null && replyKey != null;
        return new Entry(key, pkg, b.getString(HubContract.APP_LABEL, pkg), b.getString(HubContract.TITLE, ""),
                b.getString(HubContract.TEXT, ""), b.getLong(HubContract.WHEN),
                BundleCompat.getParcelable(b, HubContract.CONTENT_INTENT, PendingIntent.class),
                canReply ? reply : null, canReply ? replyKey : null, b.getString(HubContract.REPLY_LABEL),
                b.getBoolean(HubContract.GROUP_CONVERSATION), b.getBoolean(HubContract.AUTO_CANCEL));
    }

    /** Clears a notification through the toolkit. Not on the main thread. */
    @WorkerThread
    public static boolean dismiss(Context context, String key) {
        try {
            Bundle result = context.getContentResolver().call(HubContract.URI, HubContract.METHOD_DISMISS, key, null);
            return result != null && result.getBoolean(HubContract.OK);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Opens what tapping the notification would open (else the app). False if nothing could be opened. */
    public static boolean open(Context context, Entry e) {
        if (e.contentIntent != null) {
            try {
                e.contentIntent.send(context, 0, null, null, null, null, foregroundStart());
                return true;
            } catch (PendingIntent.CanceledException ignored) {
                // The app took it back: open the app instead.
            }
        }
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(e.pkg);
        if (launch == null) return false;
        try {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException | SecurityException ex) {
            return false;
        }
    }

    /** Sends typed text through the notification's reply action, as the notification shade would. */
    public static boolean reply(Context context, Entry e, CharSequence text) {
        if (e.replyIntent == null || e.replyKey == null) return false;
        Intent fillIn = new Intent();
        Bundle results = new Bundle();
        results.putCharSequence(e.replyKey, text);
        RemoteInput.addResultsToIntent(new RemoteInput[] {new RemoteInput.Builder(e.replyKey).build()}, fillIn, results);
        RemoteInput.setResultsSource(fillIn, RemoteInput.SOURCE_FREE_FORM_INPUT);
        try {
            e.replyIntent.send(context, 0, fillIn, null, null, null, foregroundStart());
            return true;
        } catch (PendingIntent.CanceledException ex) {
            return false;
        }
    }

    /**
     * Android 14+ (the launcher targets 35): a PendingIntent sent by an app may start an activity
     * with the sender's rights only if the sender opts in. The launcher is in the foreground when
     * the user opens or answers from the Hub, so it lends that right to the notification's app.
     */
    @Nullable
    static Bundle foregroundStart() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null;
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
        return options.toBundle();
    }

    // ----- Icons -----

    private static void cacheIcon(Context context, String pkg) {
        synchronized (icons) {
            if (icons.containsKey(pkg)) return;
            if (icons.size() > 64) icons.clear();
        }
        Drawable.ConstantState state = loadIcon(context, pkg).getConstantState();
        synchronized (icons) {
            icons.put(pkg, state);
        }
    }

    /** The app's icon (cached by {@link #load}); a fresh drawable for each view. */
    @NonNull
    static Drawable icon(Context context, String pkg) {
        Drawable.ConstantState state;
        synchronized (icons) {
            state = icons.get(pkg);
        }
        return state != null ? state.newDrawable().mutate() : loadIcon(context, pkg);
    }

    @NonNull
    private static Drawable loadIcon(Context context, String pkg) {
        PackageManager pm = context.getPackageManager();
        Drawable d = null;
        try {
            d = pm.getApplicationIcon(pkg);
        } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
            // an app the launcher can't see
        }
        return d != null ? d : pm.getDefaultActivityIcon();
    }

    // ----- Elsewhere -----

    static boolean installed(Context context) {
        try {
            context.getPackageManager().getPackageInfo(NotificationDots.TOOLKIT, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** The toolkit's own screen (where '키보드 허브' is switched on). */
    static boolean openToolkit(Context context) {
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(NotificationDots.TOOLKIT);
        return launch != null && start(context, launch);
    }

    /** Android's notification access page for the toolkit's listener. */
    static boolean openAccess(Context context) {
        Intent detail = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, NotificationDots.LISTENER.flattenToString());
        return start(context, detail) || start(context, new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
    }

    static boolean openReleases(Context context) {
        return start(context, new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES)));
    }

    private static boolean start(Context context, Intent intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    /** "방금", "5분 전", "3시간 전" (today), "어제", "3월 2일", "2025. 3. 2.". */
    @NonNull
    public static String relativeTime(long when, long now) {
        long ago = now - when;
        if (ago < 60_000L) return Tr.t("방금");
        if (ago < 3_600_000L) return (ago / 60_000L) + Tr.t("분 전");
        Calendar then = Calendar.getInstance(), today = Calendar.getInstance();
        then.setTimeInMillis(when);
        today.setTimeInMillis(now);
        if (sameDay(then, today)) return (ago / 3_600_000L) + Tr.t("시간 전");
        Calendar yesterday = (Calendar) today.clone();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(then, yesterday)) return Tr.t("어제");
        String pattern = then.get(Calendar.YEAR) == today.get(Calendar.YEAR) ? Tr.t("M월 d일") : "yyyy. M. d.";
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(when));
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
