package com.looper.base.widget.schedule

import android.content.Context
import android.provider.CalendarContract
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Keeps the Schedule widgets in sync:
 * - a job triggered by Calendar Provider changes (new/edited events, sync), re-armed after each run,
 * - a one-off job at the next "boundary" (an event starts or ends, midnight) so "Next" and "Now" move on time,
 * - an hourly fallback, app start, and device time/time-zone changes (TimeChangedReceiver).
 */
object ScheduleWidgetUpdater {

    private const val TAG = "ScheduleWidgetUpdater"
    private const val PERIODIC_WORK_NAME = "schedule_widget_refresh"
    private const val BOUNDARY_WORK_NAME = "schedule_widget_boundary"
    private const val CALENDAR_TRIGGER_WORK_NAME = "schedule_widget_calendar_change"

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, error ->
            Log.w(TAG, "Schedule widget update failed", error)
        },
    )

    private val _state = MutableStateFlow(ScheduleState.NoPermission)
    val state: StateFlow<ScheduleState> = _state.asStateFlow()

    fun onAppCreate(context: Context) {
        if (!hasWidgets(context)) return
        scheduleBackgroundWork(context)
        refreshAsync(context)
    }

    fun onWidgetEnabled(context: Context) = scheduleBackgroundWork(context)

    fun onWidgetDisabled(context: Context) {
        if (hasWidgets(context)) return
        WorkManager.getInstance(context).apply {
            cancelUniqueWork(PERIODIC_WORK_NAME)
            cancelUniqueWork(BOUNDARY_WORK_NAME)
            cancelUniqueWork(CALENDAR_TRIGGER_WORK_NAME)
        }
    }

    fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch { refreshNow(appContext) }
    }

    suspend fun refreshNow(context: Context) {
        val appContext = context.applicationContext
        val newState = load(appContext)
        if (hasWidgets(appContext)) {
            scheduleBoundary(appContext, newState.nextBoundaryMillis)
            ScheduleWidget.updatePlacedWidgets(appContext)
        }
    }

    /** Reads the calendar off the main thread and publishes the result. */
    suspend fun load(context: Context): ScheduleState = withContext(Dispatchers.IO) {
        ScheduleState.compute(context.applicationContext).also { _state.value = it }
    }

    fun hasWidgets(context: Context): Boolean = ScheduleWidget.hasWidgets(context)

    private fun scheduleBackgroundWork(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ScheduleRefreshWorker>(1, TimeUnit.HOURS).build(),
        )
        armCalendarTrigger(context, ExistingWorkPolicy.KEEP)
    }

    /**
     * One-off work that only runs when the Calendar Provider reports a change. Content-URI triggers
     * can't be periodic, so the worker re-arms it with APPEND_OR_REPLACE (it is still running then).
     */
    fun armCalendarTrigger(context: Context, policy: ExistingWorkPolicy) {
        val request = OneTimeWorkRequestBuilder<ScheduleCalendarChangeWorker>()
            .setConstraints(
                Constraints.Builder()
                    .addContentUriTrigger(CalendarContract.CONTENT_URI, true)
                    // Coalesce the burst of changes a sync produces.
                    .setTriggerContentUpdateDelay(2, TimeUnit.SECONDS)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(CALENDAR_TRIGGER_WORK_NAME, policy, request)
    }

    private fun scheduleBoundary(context: Context, boundaryMillis: Long?) {
        val workManager = WorkManager.getInstance(context)
        if (boundaryMillis == null) {
            workManager.cancelUniqueWork(BOUNDARY_WORK_NAME)
            return
        }
        // A few seconds late so the event has really started/ended when we read the calendar.
        val delay = (boundaryMillis - System.currentTimeMillis()).coerceAtLeast(0L) + 5_000L
        val request = OneTimeWorkRequestBuilder<ScheduleRefreshWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(BOUNDARY_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}

/** Periodic fallback and "next boundary" refresh. */
class ScheduleRefreshWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (ScheduleWidgetUpdater.hasWidgets(applicationContext)) {
            ScheduleWidgetUpdater.refreshNow(applicationContext)
        }
        return Result.success()
    }
}

/** Runs when calendar data changes, then waits for the next change. */
class ScheduleCalendarChangeWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (!ScheduleWidgetUpdater.hasWidgets(applicationContext)) return Result.success()
        ScheduleWidgetUpdater.refreshNow(applicationContext)
        ScheduleWidgetUpdater.armCalendarTrigger(applicationContext, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}
