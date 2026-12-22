package com.looper.base.widget.worldclock

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.looper.base.widget.core.MyAppWidgetReceiver
import com.looper.base.widget.core.WidgetSize
import com.looper.base.widget.core.MyAppWidgetDefinition

/** World clock widget, every size. */
object WorldClockWidget : MyAppWidgetDefinition() {

    override val receivers = mapOf(
        WidgetSize.Small to WorldClockWidgetReceiver2x2::class.java,
        WidgetSize.Medium to WorldClockWidgetReceiver4x2::class.java,
        WidgetSize.Large to WorldClockWidgetReceiver4x4::class.java,
    )

    override suspend fun prepare(context: Context) {
        WorldClockWidgetUpdater.ensureZonesLoaded()
        WorldClockWidgetUpdater.scheduleMinuteTick(context)
    }

    @Composable
    override fun Content(size: WidgetSize) {
        val zones by WorldClockWidgetUpdater.zones.collectAsState()
        val tick by WorldClockWidgetUpdater.tick.collectAsState()
        val cities = remember(zones) { zones.orEmpty().map { WorldCityCatalog.cityOf(it) } }
        WorldClockWidgetContent(
            widgetSize = size,
            cities = cities,
            // Reading `tick` recomposes the labels on every update request.
            nowMillis = System.currentTimeMillis().also { tick.hashCode() },
        )
    }

    override fun onEnabled(context: Context) = WorldClockWidgetUpdater.onWidgetEnabled(context)

    override fun onDisabled(context: Context) = WorldClockWidgetUpdater.onWidgetDisabled(context)
}

class WorldClockWidgetReceiver2x2 : MyAppWidgetReceiver(WorldClockWidget, WidgetSize.Small)

class WorldClockWidgetReceiver4x2 : MyAppWidgetReceiver(WorldClockWidget, WidgetSize.Medium)

class WorldClockWidgetReceiver4x4 : MyAppWidgetReceiver(WorldClockWidget, WidgetSize.Large)
