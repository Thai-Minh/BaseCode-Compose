package com.looper.base.widget.worldclock

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.looper.base.base.storage.updateWorldClockZones
import com.looper.base.base.storage.worldClockZones
import com.looper.base.widget.schedule.ScheduleWidgetUpdater
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * The clocks themselves tick on their own (TextClock). Only the "+2h" labels need a redraw: when the
 * device time zone/time changes ([TimeChangedReceiver]), when cities change, and every 12 hours for
 * daylight-saving switches. The cities are saved in AppDataStore.
 */
object WorldClockWidgetUpdater {

    /** The widgets have room for at most this many cities. */
    const val MAX_CITIES = 4

    private const val PERIODIC_WORK_NAME = "world_clock_widget_refresh"

    val tick: StateFlow<Long>
        field = MutableStateFlow(0L)

    // A List, not a Set: Set equality ignores order, so StateFlow would drop a reordering.
    // Duplicates are removed by setZones() and when reading AppDataStore.
    val zones: StateFlow<List<String>?>
        field = MutableStateFlow<List<String>?>(null)

    /** Reads the saved cities from AppDataStore, once per process. */
    suspend fun ensureZonesLoaded() {
        if (zones.value != null) return
        val saved = worldClockZones.firstOrNull() ?: return
        // A list set by setZones() in the meantime is newer than the store: keep it.
        zones.compareAndSet(null, saved)
    }

    /** Saves the cities picked in the app and redraws the widgets. */
    suspend fun setZones(context: Context, zoneIds: List<String>) {
        val newZones = zoneIds.distinct().take(MAX_CITIES)
        zones.value = newZones
        updateWorldClockZones(newZones)
        updateNow(context)
    }

    fun onAppCreate(context: Context) {
        if (hasWidgets(context)) schedulePeriodicRefresh(context)
    }

    fun onWidgetEnabled(context: Context) = schedulePeriodicRefresh(context)

    fun onWidgetDisabled(context: Context) {
        if (!hasWidgets(context)) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }

    suspend fun updateNow(context: Context) {
        tick.value = SystemClock.elapsedRealtime()
        try {
            WorldClockWidget.updatePlacedWidgets(context)
        } catch (e: Exception) {
            Log.w("WorldClockWidgetUpdater", "World clock widget update failed", e)
        }
    }

    fun hasWidgets(context: Context): Boolean = WorldClockWidget.hasWidgets(context)

    private fun schedulePeriodicRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<WorldClockRefreshWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}

class WorldClockRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (WorldClockWidgetUpdater.hasWidgets(applicationContext)) {
            WorldClockWidgetUpdater.updateNow(applicationContext)
        }
        return Result.success()
    }
}

/**
 * ACTION_TIMEZONE_CHANGED / TIME_SET are exempt from the manifest-broadcast restrictions. Every widget
 * whose content depends on the wall clock is refreshed here.
 */
class TimeChangedReceiver : BroadcastReceiver() {

    @SuppressLint("UnsafeProtectedBroadcastReceiver")
    override fun onReceive(context: Context, intent: Intent) {
        val worldClock = WorldClockWidgetUpdater.hasWidgets(context)
        val schedule = ScheduleWidgetUpdater.hasWidgets(context)
        if (!worldClock && !schedule) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (worldClock) WorldClockWidgetUpdater.updateNow(context)
                if (schedule) ScheduleWidgetUpdater.refreshNow(context)
            } finally {
                pending.finish()
            }
        }
    }
}

/** Tap on a World Clock widget: recompute the labels. Needs a public no-arg constructor. */
class RefreshWorldClockAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WorldClockWidgetUpdater.updateNow(context)
    }
}