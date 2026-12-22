package io.github.moooooomin.key2toolkit.hub;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.RemoteInput;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService.Ranking;
import android.service.notification.NotificationListenerService.RankingMap;
import android.service.notification.StatusBarNotification;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.app.NotificationCompat;
import androidx.core.app.Person;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import io.github.moooooomin.key2.common.hub.HubContract;
import io.github.moooooomin.key2toolkit.ToolkitPrefs;
import io.github.moooooomin.key2.common.Tr;

/**
 * The keyboard Hub: the notifications a person would want in an inbox, for the KEY2 launcher's
 * productivity tab (through {@link HubProvider}) and for other features of the toolkit.
 *
 * <p>Opt-in: nothing is read unless the user turned '키보드 허브' on ({@link #enabled}). The items
 * live only in memory in the toolkit process and are dropped when the switch goes off or the
 * notification listener disconnects; nothing is written to storage, and the toolkit has no
 * internet permission. Fed by {@code dots.DotListenerService} on every posted / removed / ranking
 * update.
 *
 * <p>Left out: ongoing or non-clearable notifications, foreground-service notices, media players,
 * group summaries whose children are there (the children are shown instead), the toolkit's and
 * the launcher's own, paused apps and minimized (importance "min") ones.
 */
public final class HubStore {

    /** Preference in {@link ToolkitPrefs}: the '키보드 허브' switch, off by default. */
    public static final String PREF_ENABLED = "keyboard_hub";
    /** At most this many items, newest first. */
    public static final int MAX_ITEMS = 50;

    static final String LAUNCHER = "io.github.moooooomin.key2launcher";
    /** Shown as the sender of the user's own messages. */
    static final String SELF = Tr.t("나");
    private static final int MAX_TITLE = 200, MAX_TEXT = 1000;
    /** A time this far past the post time is an event time (a reminder's), not when it happened. */
    private static final long FUTURE_SLACK = 60_000L;

    /** What the notification listener does for the store ({@code DotListenerService}). */
    public interface Source {
        /** Reads the current notifications again and passes them to {@link #update}. */
        void requery();

        /** Clears one notification (NotificationListenerService#cancelNotification). */
        void cancel(String key);
    }

    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static final Map<String, String> labels = new HashMap<>();
    private static final Object lock = new Object();
    private static volatile List<HubItem> items = Collections.emptyList();
    private static volatile Source source;
    private static boolean lastEnabled, lastConnected;

    private HubStore() {
    }

    // ----- API -----

    /**
     * The current items, newest first, at most {@link #MAX_ITEMS}. Empty unless the switch is on and
     * the listener is connected. Unmodifiable snapshot; safe from any thread.
     */
    @NonNull
    public static List<HubItem> items() {
        return items;
    }

    /** True when the user turned '키보드 허브' on in the toolkit. */
    public static boolean enabled(Context context) {
        return ToolkitPrefs.get(context).getBoolean(PREF_ENABLED, false);
    }

    /** The switch (main thread). Turning it off forgets every item at once. */
    public static void setEnabled(Context context, boolean on) {
        ToolkitPrefs.get(context).edit().putBoolean(PREF_ENABLED, on).apply();
        Source s = source;
        if (on && s != null) {
            s.requery();
        }
        publish(context, on && s != null ? items : Collections.emptyList());
    }

    /** True while the toolkit's notification listener is connected (notification access is granted). */
    public static boolean connected() {
        return source != null;
    }

    /** {@code r} runs on the main thread when the items change (also when the switch or the connection changes). */
    public static void addListener(Runnable r) {
        if (!listeners.contains(r)) listeners.add(r);
    }

    public static void removeListener(Runnable r) {
        listeners.remove(r);
    }

    /**
     * Clears one of the Hub's notifications through the listener. False when the key is not in the
     * Hub or the listener is gone. Any thread.
     */
    public static boolean dismiss(String key) {
        Source s = source;
        if (s == null || key == null || find(key) == null) return false;
        try {
            s.cancel(key);
        } catch (RuntimeException e) {
            return false;
        }
        // Gone from the list right away, so a reload just after this doesn't show it again; the
        // listener's removal callback confirms it a moment later.
        synchronized (lock) {
            List<HubItem> next = new ArrayList<>(items);
            next.removeIf(i -> i.key.equals(key));
            items = Collections.unmodifiableList(next);
        }
        main.post(HubStore::runListeners);
        return true;
    }

    @Nullable
    static HubItem find(String key) {
        for (HubItem i : items) {
            if (i.key.equals(key)) return i;
        }
        return null;
    }

    // ----- Fed by the notification listener (update: its worker thread) -----

    /** The listener connected; it calls {@link #update} right after. */
    public static void attach(Source s) {
        source = s;
    }

    /** The listener disconnected or was destroyed: no access, no items. */
    public static void detach(Context context) {
        source = null;
        publish(context, Collections.emptyList());
    }

    /** The current notifications and their ranking (either may be null when the listener isn't ready). */
    public static void update(Context context, @Nullable StatusBarNotification[] active, @Nullable RankingMap ranking) {
        boolean on = source != null && enabled(context);
        publish(context, on ? collect(context, active, ranking) : Collections.<HubItem>emptyList());
    }

    private static void publish(Context context, List<HubItem> next) {
        boolean enabled, connected;
        synchronized (lock) {
            // Looked at in here: the listener reads on its own thread, and must not bring items back
            // after the switch went off (or the listener left) meanwhile.
            enabled = enabled(context);
            connected = source != null;
            if (!enabled || !connected) next = Collections.emptyList();
            if (enabled == lastEnabled && connected == lastConnected && same(items, next)) return;
            items = Collections.unmodifiableList(new ArrayList<>(next));
            lastEnabled = enabled;
            lastConnected = connected;
        }
        context.getApplicationContext().getContentResolver().notifyChange(HubContract.URI, null);
        if (Looper.myLooper() == Looper.getMainLooper()) runListeners(); else main.post(HubStore::runListeners);
    }

    private static void runListeners() {
        for (Runnable r : listeners) r.run();
    }

    private static boolean same(List<HubItem> a, List<HubItem> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).sameAs(b.get(i))) return false;
        }
        return true;
    }

    @VisibleForTesting
    static void reset() {
        synchronized (lock) {
            items = Collections.emptyList();
            source = null;
            lastEnabled = false;
            lastConnected = false;
        }
        listeners.clear();
        synchronized (labels) {
            labels.clear();
        }
    }

    // ----- Reading notifications -----

    /** The inbox items among {@code active}, newest first, at most {@link #MAX_ITEMS}. */
    @NonNull
    static List<HubItem> collect(Context context, @Nullable StatusBarNotification[] active, @Nullable RankingMap ranking) {
        List<HubItem> out = new ArrayList<>();
        if (active == null) return out;
        String own = context.getPackageName();
        List<StatusBarNotification> kept = new ArrayList<>();
        Set<String> groupsWithChildren = new HashSet<>();
        Ranking r = new Ranking();
        for (StatusBarNotification sbn : active) {
            if (sbn == null || !inboxWorthy(sbn, own)) continue;
            if (ranking != null && ranking.getRanking(sbn.getKey(), r) && hiddenByRanking(r)) continue;
            kept.add(sbn);
            if (!isSummary(sbn)) groupsWithChildren.add(sbn.getGroupKey());
        }
        for (StatusBarNotification sbn : kept) {
            if (isSummary(sbn) && groupsWithChildren.contains(sbn.getGroupKey())) continue;   // its children are shown
            try {
                HubItem item = extract(context, sbn);
                if (item != null) out.add(item);
            } catch (RuntimeException e) {
                // An app's malformed extras: leave that one out.
            }
        }
        out.sort((a, b) -> Long.compare(b.when, a.when));
        return out.size() > MAX_ITEMS ? new ArrayList<>(out.subList(0, MAX_ITEMS)) : out;
    }

    private static boolean inboxWorthy(StatusBarNotification sbn, String own) {
        Notification n = sbn.getNotification();
        if (n == null || sbn.isOngoing() || !sbn.isClearable()) return false;
        if ((n.flags & Notification.FLAG_FOREGROUND_SERVICE) != 0) return false;   // "… is running" (dismissible on Android 14+)
        String pkg = sbn.getPackageName();
        if (own.equals(pkg) || LAUNCHER.equals(pkg)) return false;
        // Media players (paused ones can be cleared, but they aren't messages).
        return !Notification.CATEGORY_TRANSPORT.equals(n.category)
                && (n.extras == null || !n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION));
    }

    private static boolean hiddenByRanking(Ranking r) {
        if (r.isSuspended()) return true;   // the app is paused
        int importance = r.getImportance();
        return importance != NotificationManager.IMPORTANCE_UNSPECIFIED && importance <= NotificationManager.IMPORTANCE_MIN;
    }

    private static boolean isSummary(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        return (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0 && n.getGroup() != null;
    }

    /** One notification as an inbox item, or null when it has neither title nor text. */
    @Nullable
    static HubItem extract(Context context, StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        Bundle x = n.extras != null ? n.extras : new Bundle();
        String title = text(x.getCharSequence(Notification.EXTRA_TITLE));
        if (title.isEmpty()) title = text(x.getCharSequence(Notification.EXTRA_TITLE_BIG));
        String body;
        boolean group = false;
        long post = sbn.getPostTime();
        long when = n.when > 0 && n.when <= post + FUTURE_SLACK ? n.when : post;

        NotificationCompat.MessagingStyle style = messaging(n);
        List<NotificationCompat.MessagingStyle.Message> messages = style == null ? null : style.getMessages();
        if (style != null && messages != null && !messages.isEmpty()) {
            NotificationCompat.MessagingStyle.Message last = messages.get(messages.size() - 1);
            group = style.isGroupConversation();
            String conversation = text(style.getConversationTitle());
            if (!conversation.isEmpty()) title = conversation;
            Person person = last.getPerson();
            boolean self = person == null || samePerson(person, style.getUser());
            String sender = self ? SELF : text(person.getName());
            if (title.isEmpty() && !self) title = sender;
            String said = text(last.getText());
            if (said.isEmpty() && last.getDataMimeType() != null) {
                said = last.getDataMimeType().startsWith("image/") ? Tr.t("사진") : Tr.t("파일");
            }
            boolean withSender = !sender.isEmpty() && (group || !sender.equals(title));
            body = !withSender ? said : said.isEmpty() ? sender : sender + ": " + said;
            long t = last.getTimestamp();
            if (t > 0 && t <= post + FUTURE_SLACK) when = t;
        } else {
            body = text(x.getCharSequence(Notification.EXTRA_BIG_TEXT));
            if (body.isEmpty()) body = text(x.getCharSequence(Notification.EXTRA_TEXT));
            if (body.isEmpty()) body = lines(x.getCharSequenceArray(Notification.EXTRA_TEXT_LINES));
        }
        if (title.isEmpty() && body.isEmpty()) return null;

        Notification.Action reply = replyAction(n);
        RemoteInput input = reply == null ? null : freeForm(reply);
        String replyLabel = input == null ? "" : text(input.getLabel());
        return new HubItem(sbn.getKey(), sbn.getPackageName(), label(context, sbn.getPackageName()),
                clip(title, MAX_TITLE), clip(body, MAX_TEXT), when, n.contentIntent,
                input == null ? null : reply.actionIntent, input == null ? null : input.getResultKey(),
                replyLabel.isEmpty() ? null : replyLabel, group, (n.flags & Notification.FLAG_AUTO_CANCEL) != 0);
    }

    @Nullable
    private static NotificationCompat.MessagingStyle messaging(Notification n) {
        try {
            return NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n);
        } catch (RuntimeException e) {
            return null;   // a malformed bundle from some app: read it as a plain notification
        }
    }

    /** Some apps pass the user's own Person for their messages instead of none. */
    private static boolean samePerson(Person a, @Nullable Person user) {
        if (user == null) return false;
        if (a.getKey() != null || user.getKey() != null) return a.getKey() != null && a.getKey().equals(user.getKey());
        return a.getName() != null && user.getName() != null && a.getName().toString().equals(user.getName().toString());
    }

    /** The action that takes a free-form reply: one marked "reply" first, else the first that takes typed text. */
    @Nullable
    static Notification.Action replyAction(Notification n) {
        List<Notification.Action> all = new ArrayList<>();
        if (n.actions != null) Collections.addAll(all, n.actions);
        try {
            all.addAll(new Notification.WearableExtender(n).getActions());   // older apps put the reply only here
        } catch (RuntimeException ignored) {
            // malformed extras
        }
        Notification.Action first = null;
        for (Notification.Action a : all) {
            if (a == null || a.isContextual() || freeForm(a) == null) continue;
            if (a.getSemanticAction() == Notification.Action.SEMANTIC_ACTION_REPLY) return a;
            if (first == null) first = a;
        }
        return first;
    }

    @Nullable
    private static RemoteInput freeForm(Notification.Action a) {
        RemoteInput[] inputs = a.getRemoteInputs();
        if (inputs == null || a.actionIntent == null) return null;
        for (RemoteInput in : inputs) {
            if (in != null && in.getAllowFreeFormInput() && in.getResultKey() != null) return in;
        }
        return null;
    }

    /** The app's name; cached (the package name if this app can't see it). */
    static String label(Context context, String pkg) {
        synchronized (labels) {
            String cached = labels.get(pkg);
            if (cached != null) return cached;
        }
        String label;
        try {
            PackageManager pm = context.getPackageManager();
            label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            label = pkg;
        }
        synchronized (labels) {
            labels.put(pkg, label);
        }
        return label;
    }

    private static String text(@Nullable CharSequence s) {
        return s == null ? "" : s.toString().trim();
    }

    private static String lines(@Nullable CharSequence[] lines) {
        if (lines == null) return "";
        StringBuilder b = new StringBuilder();
        for (CharSequence l : lines) {
            String t = text(l);
            if (t.isEmpty()) continue;
            if (b.length() > 0) b.append('\n');
            b.append(t);
        }
        return b.toString();
    }

    static String clip(String s, int max) {
        if (s.length() <= max) return s;
        int end = max - 1;
        if (Character.isHighSurrogate(s.charAt(end - 1))) end--;
        return s.substring(0, end) + "…";
    }
}
