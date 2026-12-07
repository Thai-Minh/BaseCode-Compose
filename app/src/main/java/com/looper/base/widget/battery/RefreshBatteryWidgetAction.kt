package com.looper.base.widget.battery

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

/** Tap on a battery widget: re-read the battery and redraw. Must keep a public no-arg constructor. */
class RefreshBatteryWidgetAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        BatteryWidgetUpdater.refreshNow(context)
    }
}
