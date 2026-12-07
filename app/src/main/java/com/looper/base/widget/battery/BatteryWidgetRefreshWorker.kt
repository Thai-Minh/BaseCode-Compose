package com.looper.base.widget.battery

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Used by both the periodic refresh and the "device started charging" trigger. */
class BatteryWidgetRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (BatteryWidgetUpdater.hasWidgets(applicationContext)) {
            BatteryWidgetUpdater.refreshNow(applicationContext)
        }
        return Result.success()
    }
}
