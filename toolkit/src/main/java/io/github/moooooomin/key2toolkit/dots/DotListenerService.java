package io.github.moooooomin.key2toolkit.dots;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.moooooomin.key2toolkit.hub.HubStore;

/**
 * Notification dots for the KEY2 launcher, and the keyboard Hub when the user turns it on.
 *
 * <p>Dots: only the package names of apps that have clearable notifications (and allow badges) and
 * how many, in memory; no notification content.
 *
 * <p>Notification titles and text are read only when '키보드 허브' is on (off by default, see
 * {@link HubStore}): then the inbox-worthy notifications are kept in memory in this process for the
 * launcher's Hub, never written to storage, and dropped when the switch goes off. The toolkit has
 * no internet permission.
 *
 * <p>This lives in the toolkit, not the launcher: Play Protect blocks sideloaded apps that declare a
 * notification listener, and the toolkit already needs the same kind of access for its accessibility
 * features. The launcher reads the results through {@link DotsProvider} and {@code hub.HubProvider}.
 */
public class DotListenerService extends NotificationListenerService {

    private final HubStore.Source hubSource = new HubStore.Source() {
        @Override
        public void requery() {
            refreshSoon();
        }

        @Override
        public void cancel(String key) {
            cancelNotification(key);
        }
    };

    /**
     * Changes within this time are read together. Reading fetches every notification from the system,
     * so it happens on a worker thread: the main thread also answers the key events of the toolkit's
     * accessibility services, and a slow answer there delays typing in every app.
     */
    private static final long GATHER_MS = 150;

    private HandlerThread thread;
    private Handler worker;
    private volatile boolean connected;
    private final AtomicBoolean pending = new AtomicBoolean();

    @Override
    public void onCreate() {
        super.onCreate();
        thread = new HandlerThread("notifications", Process.THREAD_PRIORITY_BACKGROUND);
        thread.start();
        worker = new Handler(thread.getLooper());
    }

    @Override
    public void onListenerConnected() {
        connected = true;
        HubStore.attach(hubSource);
        refreshSoon();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn, RankingMap rankingMap) {
        changed(sbn);
        io.github.moooooomin.key2toolkit.glance.Glance.posted(this, sbn, rankingMap);   // does nothing unless turned on
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn, RankingMap rankingMap) { changed(sbn); }
    @Override public void onNotificationRankingUpdate(RankingMap rankingMap) { refreshSoon(); }

    /** The toolkit's own KR/EN notification comes and goes with the keyboard; it is never counted or listed. */
    private void changed(StatusBarNotification sbn) {
        if (sbn != null && getPackageName().equals(sbn.getPackageName())) return;
        refreshSoon();
    }

    /** One read for everything that changes in the next moment (not put off by further changes). */
    private void refreshSoon() {
        if (worker == null || !pending.compareAndSet(false, true)) return;
        worker.postDelayed(() -> {
            pending.set(false);   // before reading: a change from here on gets its own read
            if (connected) refresh();
        }, GATHER_MS);
    }

    @Override
    public void onListenerDisconnected() {
        connected = false;
        HubStore.detach(this);
        worker.post(() -> {
            if (!connected) DotsProvider.update(this, new HashMap<>());   // after a read still under way
        });
    }

    @Override
    public void onDestroy() {
        connected = false;
        HubStore.detach(this);
        thread.quitSafely();
        super.onDestroy();
    }

    /** Worker thread. */
    private void refresh() {
        StatusBarNotification[] all = null;
        RankingMap ranking = null;
        try {
            all = getActiveNotifications();
            ranking = getCurrentRanking();
        } catch (RuntimeException ignored) {
            // Not connected yet.
        }
        Map<String, Integer> out = new HashMap<>();
        try {
            Ranking r = new Ranking();
            if (all != null) {
                for (StatusBarNotification sbn : all) {
                    if (sbn.isOngoing() || !sbn.isClearable()) continue;
                    if (ranking != null && ranking.getRanking(sbn.getKey(), r) && !r.canShowBadge()) continue;
                    if ((sbn.getNotification().flags & android.app.Notification.FLAG_GROUP_SUMMARY) != 0) continue;   // counted by its children
                    int n = Math.max(1, sbn.getNotification().number);
                    out.merge(sbn.getPackageName(), n, Integer::sum);
                }
            }
        } catch (RuntimeException ignored) {
            // A malformed notification: keep what was counted.
        }
        DotsProvider.update(this, out);
        HubStore.update(this, all, ranking);   // reads nothing unless '키보드 허브' is on
    }
}
