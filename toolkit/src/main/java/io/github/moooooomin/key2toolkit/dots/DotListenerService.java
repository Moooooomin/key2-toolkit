package io.github.moooooomin.key2toolkit.dots;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.HashMap;
import java.util.Map;

/**
 * Notification dots for the KEY2 launcher. Only the package names of apps that have clearable
 * notifications (and allow badges) are kept, in memory; no notification content is read or stored.
 *
 * <p>This lives in the toolkit, not the launcher: Play Protect blocks sideloaded apps that declare a
 * notification listener, and the toolkit already needs the same kind of access for its accessibility
 * features. The launcher reads the result through {@link DotsProvider}.
 */
public class DotListenerService extends NotificationListenerService {

    @Override public void onListenerConnected() { refresh(); }
    @Override public void onNotificationPosted(StatusBarNotification sbn, RankingMap rankingMap) { refresh(); }
    @Override public void onNotificationRemoved(StatusBarNotification sbn, RankingMap rankingMap) { refresh(); }
    @Override public void onNotificationRankingUpdate(RankingMap rankingMap) { refresh(); }
    @Override public void onListenerDisconnected() { DotsProvider.update(this, new HashMap<>()); }

    private void refresh() {
        Map<String, Integer> out = new HashMap<>();
        try {
            StatusBarNotification[] all = getActiveNotifications();
            RankingMap ranking = getCurrentRanking();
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
            // Not connected yet.
        }
        DotsProvider.update(this, out);
    }
}
