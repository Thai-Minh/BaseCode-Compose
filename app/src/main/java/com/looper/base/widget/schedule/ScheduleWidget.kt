package com.looper.base.widget.schedule

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.looper.base.widget.core.MyAppWidgetReceiver
import com.looper.base.widget.core.WidgetSize
import com.looper.base.widget.core.MyAppWidgetDefinition

/** Schedule widget: only the 4x2 and 4x3 sizes exist (an agenda needs the width). */
object ScheduleWidget : MyAppWidgetDefinition() {

    override val receivers = mapOf(
        WidgetSize.Medium to ScheduleWidgetReceiver4x2::class.java,
        WidgetSize.Large to ScheduleWidgetReceiver4x3::class.java,
    )

    override suspend fun prepare(context: Context) {
        ScheduleWidgetUpdater.load(context)
    }

    @Composable
    override fun Content(size: WidgetSize) {
        val state by ScheduleWidgetUpdater.state.collectAsState()
        ScheduleWidgetContent(widgetSize = size, state = state)
    }

    override fun onEnabled(context: Context) = ScheduleWidgetUpdater.onWidgetEnabled(context)

    override fun onDisabled(context: Context) = ScheduleWidgetUpdater.onWidgetDisabled(context)
}

class ScheduleWidgetReceiver4x2 : MyAppWidgetReceiver(ScheduleWidget, WidgetSize.Medium)

class ScheduleWidgetReceiver4x3 : MyAppWidgetReceiver(ScheduleWidget, WidgetSize.Large)
