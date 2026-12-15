package io.github.akiraaa47sketch.launcher.media

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.akiraaa47sketch.launcher.island.LiveNotifications

/**
 * The notification access of the launcher. Android only lets apps with it read the
 * active media sessions, which the music card needs; the island also reads the
 * notifications that last (calls, timers, directions) from here.
 */
class MediaListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        val all = runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()
        LiveNotifications.reset(this, all)
    }

    override fun onListenerDisconnected() = LiveNotifications.clear()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) LiveNotifications.posted(this, sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null) LiveNotifications.removed(sbn.key)
    }
}
