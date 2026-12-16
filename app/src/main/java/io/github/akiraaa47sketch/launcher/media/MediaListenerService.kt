package io.github.akiraaa47sketch.launcher.media

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.akiraaa47sketch.launcher.island.LiveNotifications

/**
 * The notification access of the launcher. Android only lets apps with it read the
 * active media sessions, which the music card needs; the island also reads the
 * notifications from here (calls, timers, directions, messages), and the icons their marks.
 */
class MediaListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        val all = runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()
        LiveNotifications.reset(this, all, runCatching { currentRanking }.getOrNull())
    }

    override fun onListenerDisconnected() = LiveNotifications.clear()

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        if (sbn != null) LiveNotifications.posted(this, sbn, rankingMap)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        if (sbn != null) LiveNotifications.removed(sbn.key)
    }
}
