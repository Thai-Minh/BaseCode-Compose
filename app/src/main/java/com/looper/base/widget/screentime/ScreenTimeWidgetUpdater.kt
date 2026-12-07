package com.looper.base.widget.screentime

import android.content.Context
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.looper.base.base.storage.updateScreenTimeGoalMinutes
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Usage stats have no change callback, so Screen Time widgets refresh every 15 minutes (WorkManager
 * minimum), on app start, on tap, when the goal changes and right after usage access is granted.
 * The daily goal is saved in AppDataStore.
 */
object ScreenTimeWidgetUpdater {

    private const val TAG = "ScreenTimeUpdater"
    private const val PERIODIC_WORK_NAME = "screen_time_widget_refresh"

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, error ->
            Log.w(TAG, "Screen time widget update failed", error)
        },
    )

    fun onAppCreate(context: Context) {
        if (!hasWidgets(context)) return
        schedulePeriodicRefresh(context)
        refreshAsync(context)
    }

    fun onWidgetEnabled(context: Context) = schedulePeriodicRefresh(context)

    fun onWidgetDisabled(context: Context) {
        if (!hasWidgets(context)) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }

    /** Saves the daily goal picked in the app and redraws the widgets. */
    fun setGoalMinutes(context: Context, minutes: Int) {
        updateScreenTimeGoalMinutes(minutes)
        // The store write is asynchronous: pass the new goal so the refresh can't read the old one.
        val appContext = context.applicationContext
        scope.launch { refreshNow(appContext, newGoalMinutes = minutes) }
    }

    fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch { refreshNow(appContext) }
    }

    /** [newGoalMinutes]: a goal just picked, which may not be in AppDataStore yet. */
    suspend fun refreshNow(context: Context, newGoalMinutes: Int? = null) {
        val appContext = context.applicationContext
        ScreenTimeMonitor.refresh(appContext, newGoalMinutes)
        if (hasWidgets(appContext)) {
            ScreenTimeWidget.updatePlacedWidgets(appContext)
        }
    }

    fun hasWidgets(context: Context): Boolean = ScreenTimeWidget.hasWidgets(context)

    private fun schedulePeriodicRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<ScreenTimeRefreshWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}

class ScreenTimeRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (ScreenTimeWidgetUpdater.hasWidgets(applicationContext)) {
            ScreenTimeWidgetUpdater.refreshNow(applicationContext)
        }
        return Result.success()
    }
}

/** Tap on a Screen Time widget that has access: recompute now. Needs a public no-arg constructor. */
class RefreshScreenTimeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        ScreenTimeWidgetUpdater.refreshNow(context)
    }
}
