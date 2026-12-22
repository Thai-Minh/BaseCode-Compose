package com.looper.base.widget.worldclock

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Nothing in the World Clock widgets ticks by itself (the hands are a bitmap, the times plain Text), so
 * every placed widget is redrawn at each minute ([WorldClockMinuteReceiver]), and right away when the
 * device time zone/time changes ([TimeChangedReceiver]) or the cities change. A 12-hour refresh is the
 * fallback if the minute alarm chain ever breaks. The cities are saved in AppDataStore.
 */
object WorldClockWidgetUpdater {

    /** The widgets have room for at most this many cities. */
    const val MAX_CITIES = 4

    private const val PERIODIC_WORK_NAME = "world_clock_widget_refresh"

    private const val MINUTE_MILLIS = 60_000L

    // Without exact-alarm access the alarm may come this late; the minute hand then lags as much.
    private const val MINUTE_TICK_WINDOW_MILLIS = 5_000L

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
        scheduleMinuteTick(context)
    }

    fun onWidgetEnabled(context: Context) {
        schedulePeriodicRefresh(context)
        scheduleMinuteTick(context)
    }

    fun onWidgetDisabled(context: Context) {
        if (!hasWidgets(context)) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        }
        scheduleMinuteTick(context)
    }

    suspend fun updateNow(context: Context) {
        tick.value = SystemClock.elapsedRealtime()
        try {
            WorldClockWidget.updatePlacedWidgets(context)
        } catch (e: Exception) {
            Log.w("WorldClockWidgetUpdater", "World clock widget update failed", e)
        }
        scheduleMinuteTick(context)
    }

    /**
     * Sets the alarm for the next turn of a minute while a World Clock widget is placed, cancels it otherwise.
     * RTC, not RTC_WAKEUP: nothing is redrawn while the screen is off, and the missed alarm fires as
     * soon as the device wakes up.
     */
    fun scheduleMinuteTick(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val intent = PendingIntent.getBroadcast(
            appContext,
            0,
            Intent(appContext, WorldClockMinuteReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (!hasWidgets(appContext)) {
            alarmManager.cancel(intent)
            return
        }
        val nextMinute = (System.currentTimeMillis() / MINUTE_MILLIS + 1) * MINUTE_MILLIS
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExact(AlarmManager.RTC, nextMinute, intent)
        } else {
            alarmManager.setWindow(AlarmManager.RTC, nextMinute, MINUTE_TICK_WINDOW_MILLIS, intent)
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

/** Turn of a minute while a World Clock widget is placed: move its hands and times. */
class WorldClockMinuteReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                WorldClockWidgetUpdater.updateNow(context)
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