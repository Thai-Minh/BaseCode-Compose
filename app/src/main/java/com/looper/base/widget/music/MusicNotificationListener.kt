package com.looper.base.widget.music

import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService

/**
 * Enabled by the user in Settings > Notification access. We never read notifications: being an enabled
 * listener is only what grants access to MediaSessionManager.getActiveSessions. While connected, the
 * system keeps this service bound, so player changes reach the widgets almost immediately.
 */
class MusicNotificationListener : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private var sessionManager: MediaSessionManager? = null
    private val controllers = mutableListOf<MediaController>()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
        watch(sessions.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = notifyChanged()
        override fun onMetadataChanged(metadata: MediaMetadata?) = notifyChanged()
        override fun onSessionDestroyed() = notifyChanged()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        sessionManager = manager
        val component = MusicMonitor.listenerComponent(this)
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
            watch(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            // Access was revoked in between.
            notifyChanged()
        }
    }

    override fun onListenerDisconnected() {
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        sessionManager = null
        watch(emptyList())
        super.onListenerDisconnected()
    }

    private fun watch(sessions: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(controllerCallback) }
        controllers.clear()
        sessions.forEach { controller ->
            controller.registerCallback(controllerCallback, handler)
            controllers += controller
        }
        notifyChanged()
    }

    private fun notifyChanged() = MusicWidgetUpdater.requestUpdate(this)
}
