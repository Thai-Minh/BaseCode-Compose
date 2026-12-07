package com.looper.base.widget.battery

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.looper.base.widget.core.MyAppWidgetReceiver
import com.looper.base.widget.core.WidgetSize
import com.looper.base.widget.core.MyAppWidgetDefinition

/** Battery widget, every size. */
object BatteryWidget : MyAppWidgetDefinition() {

    override val receivers = mapOf(
        WidgetSize.Small to BatteryWidgetReceiver2x2::class.java,
        WidgetSize.Medium to BatteryWidgetReceiver4x2::class.java,
        WidgetSize.Large to BatteryWidgetReceiver4x3::class.java,
    )

    override suspend fun prepare(context: Context) {
        BatteryMonitor.refresh(context)
    }

    @Composable
    override fun Content(size: WidgetSize) {
        val info by BatteryMonitor.info.collectAsState()
        BatteryWidgetContent(widgetSize = size, info = info)
    }

    override fun onEnabled(context: Context) = BatteryWidgetUpdater.onWidgetEnabled(context)

    override fun onDisabled(context: Context) = BatteryWidgetUpdater.onWidgetDisabled(context)
}

class BatteryWidgetReceiver2x2 : MyAppWidgetReceiver(BatteryWidget, WidgetSize.Small)

class BatteryWidgetReceiver4x2 : MyAppWidgetReceiver(BatteryWidget, WidgetSize.Medium)

class BatteryWidgetReceiver4x3 : MyAppWidgetReceiver(BatteryWidget, WidgetSize.Large)
