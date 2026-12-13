package vn.ab.dashnative.music

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Empty permission-gate stub, mirrors android/app/.../services/NotificationListener.java
 * in the Capacitor app exactly. Its only job is to exist as an enabled
 * NotificationListenerService component -- MediaSessionManager.getActiveSessions()
 * authorizes callers using this component name once the user grants access in Settings.
 * It never reads notification content itself.
 */
class PlaybackAccessListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {}
    override fun onNotificationRemoved(sbn: StatusBarNotification?) {}
}
