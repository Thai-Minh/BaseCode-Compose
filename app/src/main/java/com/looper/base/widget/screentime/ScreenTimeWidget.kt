package com.looper.base.widget.screentime

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.looper.base.widget.core.MyAppWidgetReceiver
import com.looper.base.widget.core.WidgetAccess
import com.looper.base.widget.core.WidgetSize
import com.looper.base.widget.core.MyAppWidgetDefinition

/** Screen time widget, every size. */
object ScreenTimeWidget : MyAppWidgetDefinition() {

    override val receivers = mapOf(
        WidgetSize.Small to ScreenTimeWidgetReceiver2x2::class.java,
        WidgetSize.Medium to ScreenTimeWidgetReceiver4x2::class.java,
        WidgetSize.Large to ScreenTimeWidgetReceiver4x3::class.java,
    )

    override val requiredAccess = WidgetAccess.UsageStats

    override suspend fun prepare(context: Context) {
        ScreenTimeMonitor.refreshIfStale(context)
    }

    @Composable
    override fun Content(size: WidgetSize) {
        val state by ScreenTimeMonitor.state.collectAsState()
        ScreenTimeWidgetContent(widgetSize = size, state = state)
    }

    override fun onEnabled(context: Context) = ScreenTimeWidgetUpdater.onWidgetEnabled(context)

    override fun onDisabled(context: Context) = ScreenTimeWidgetUpdater.onWidgetDisabled(context)
}

class ScreenTimeWidgetReceiver2x2 : MyAppWidgetReceiver(ScreenTimeWidget, WidgetSize.Small)

class ScreenTimeWidgetReceiver4x2 : MyAppWidgetReceiver(ScreenTimeWidget, WidgetSize.Medium)

class ScreenTimeWidgetReceiver4x3 : MyAppWidgetReceiver(ScreenTimeWidget, WidgetSize.Large)
