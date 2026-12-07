package com.looper.base.widget.music

import android.content.Context
import android.service.notification.NotificationListenerService
import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Redraws the music widgets. Updates come from [MusicNotificationListener] (player callbacks),
 * the widget's own buttons and app start. No periodic job is needed: nothing changes without a callback.
 */
object MusicWidgetUpdater {

    private const val TAG = "MusicWidgetUpdater"
    private val THROTTLE = 300.milliseconds

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, error ->
            Log.w(TAG, "Music widget update failed", error)
        },
    )
    private var pendingUpdate: Job? = null

    /** Called on every process start (Application.onCreate). */
    fun onAppCreate(context: Context) {
        if (!hasWidgets(context)) return
        val appContext = context.applicationContext
        // Some OEMs don't rebind the listener after the process was killed; ask for it explicitly.
        if (MusicMonitor.hasAccess(appContext)) {
            NotificationListenerService.requestRebind(MusicMonitor.listenerComponent(appContext))
        }
        requestUpdate(appContext)
    }

    fun onWidgetEnabled(context: Context) = requestUpdate(context)

    /**
     * Throttled rather than debounced: some players report a new PlaybackState every second, and a
     * debounce would then never fire.
     */
    @Synchronized
    fun requestUpdate(context: Context) {
        if (pendingUpdate?.isActive == true) return
        val appContext = context.applicationContext
        pendingUpdate = scope.launch {
            delay(THROTTLE)
            if (MusicMonitor.refresh(appContext) && hasWidgets(appContext)) {
                updateAll(appContext)
            }
        }
    }

    /** Re-reads the player and redraws every music widget, even if nothing changed. */
    suspend fun refreshNow(context: Context) {
        val appContext = context.applicationContext
        MusicMonitor.refresh(appContext)
        updateAll(appContext)
    }

    fun hasWidgets(context: Context): Boolean = MusicWidget.hasWidgets(context)

    private suspend fun updateAll(context: Context) {
        MusicWidget.updatePlacedWidgets(context)
    }
}
