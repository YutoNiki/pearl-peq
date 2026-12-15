package com.blackpearl.eq.audio

import android.service.notification.NotificationListenerService

/**
 * Required by Android to query active MediaSessions via MediaSessionManager.getActiveSessions().
 */
class MediaNotificationListener : NotificationListenerService()
