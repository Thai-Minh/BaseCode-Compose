package com.looper.base.widget.battery

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

/**
 * Keeps the battery widgets fresh. Apps can't receive battery broadcasts from the manifest
 * (Android 8.0+), so several sources are combined:
 * - a live ACTION_BATTERY_CHANGED receiver while the app process is alive,
 * - a periodic WorkManager refresh every 15 minutes (the minimum interval),
 * - a one-off job constrained to "charging", so the widget flips to "Charging" right after plugging in,
 * - tapping the widget ([RefreshBatteryWidgetAction]).
 */
object BatteryWidgetUpdater {

    private const val TAG = "BatteryWidgetUpdater"
    private const val PERIODIC_WORK_NAME = "battery_widget_periodic_refresh"
    private const val CHARGING_WORK_NAME = "battery_widget_charging_trigger"
    private val UPDATE_DEBOUNCE = 500.milliseconds
    private const val REFRESH_INTERVAL_MINUTES = 15L

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, error ->
            Log.w(TAG, "Battery widget update failed", error)
        },
    )
    private var pendingUpdate: Job? = null

    /** Called on every process start (Application.onCreate). */
    fun onAppCreate(context: Context) {
        if (hasWidgets(context)) onWidgetsPresent(context)
    }

    fun onWidgetEnabled(context: Context) = onWidgetsPresent(context)

    fun onWidgetDisabled(context: Context) {
        // onDisabled fires per receiver: keep refreshing while another battery size is still placed.
        if (hasWidgets(context)) return

        WorkManager.getInstance(context).apply {
            cancelUniqueWork(PERIODIC_WORK_NAME)
            cancelUniqueWork(CHARGING_WORK_NAME)
        }
        BatteryMonitor.stopListening(context)
    }

    /** Reads the battery now and redraws every battery widget. */
    suspend fun refreshNow(context: Context) {
        val appContext = context.applicationContext
        BatteryMonitor.refresh(appContext, force = true)
        updateAll(appContext)
        scheduleChargingTriggerIfUnplugged(appContext)
    }

    fun hasWidgets(context: Context): Boolean = BatteryWidget.hasWidgets(context)

    private fun onWidgetsPresent(context: Context) {
        val appContext = context.applicationContext
        schedulePeriodicRefresh(appContext)
        // The sticky broadcast arrives right after registering, which also triggers the first redraw.
        BatteryMonitor.startListening(appContext) { requestUpdate(appContext) }
    }

    private suspend fun updateAll(context: Context) {
        BatteryWidget.updatePlacedWidgets(context)
    }

    /** Coalesces bursts of battery broadcasts into a single redraw. */
    @Synchronized
    private fun requestUpdate(context: Context) {
        pendingUpdate?.cancel()
        pendingUpdate = scope.launch {
            delay(UPDATE_DEBOUNCE)
            updateAll(context)
            scheduleChargingTriggerIfUnplugged(context)
        }
    }

    private fun schedulePeriodicRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<BatteryWidgetRefreshWorker>(
            REFRESH_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    /**
     * Queues a one-off refresh that only runs once the device is charging. It is re-armed every time
     * we observe the phone unplugged.
     */
    private fun scheduleChargingTriggerIfUnplugged(context: Context) {
        if (BatteryMonitor.info.value.powerSource != BatteryPowerSource.None) return

        val request = OneTimeWorkRequestBuilder<BatteryWidgetRefreshWorker>()
            .setConstraints(Constraints.Builder().setRequiresCharging(true).build())
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            CHARGING_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
