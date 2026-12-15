package io.github.akiraaa47sketch.launcher.media

import android.service.notification.NotificationListenerService

/**
 * Does nothing by itself: Android only lets apps with notification access read
 * the active media sessions, which the music widget needs.
 */
class MediaListenerService : NotificationListenerService()
