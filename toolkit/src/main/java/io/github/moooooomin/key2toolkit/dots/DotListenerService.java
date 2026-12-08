package io.github.moooooomin.key2toolkit.dots;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.HashMap;
import java.util.Map;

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
            refresh();
        }

        @Override
        public void cancel(String key) {
            cancelNotification(key);
        }
    };

    @Override
    public void onListenerConnected() {
        HubStore.attach(hubSource);
        refresh();
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn, RankingMap rankingMap) { refresh(); }
    @Override public void onNotificationRemoved(StatusBarNotification sbn, RankingMap rankingMap) { refresh(); }
    @Override public void onNotificationRankingUpdate(RankingMap rankingMap) { refresh(); }

    @Override
    public void onListenerDisconnected() {
        DotsProvider.update(this, new HashMap<>());
        HubStore.detach(this);
    }

    @Override
    public void onDestroy() {
        HubStore.detach(this);
        super.onDestroy();
    }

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
