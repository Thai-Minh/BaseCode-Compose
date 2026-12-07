package com.looper.base.widget.weather

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.looper.base.widget.core.MyAppWidgetReceiver
import com.looper.base.widget.core.WidgetSize
import com.looper.base.widget.core.MyAppWidgetDefinition

/** Weather widget, every size. */
object WeatherWidget : MyAppWidgetDefinition() {

    override val receivers = mapOf(
        WidgetSize.Small to WeatherWidgetReceiver2x2::class.java,
        WidgetSize.Medium to WeatherWidgetReceiver4x2::class.java,
        WidgetSize.Large to WeatherWidgetReceiver4x3::class.java,
    )

    override suspend fun prepare(context: Context) = WeatherWidgetUpdater.ensureLoaded()

    @Composable
    override fun Content(size: WidgetSize) {
        val state by WeatherWidgetUpdater.state.collectAsState()
        WeatherWidgetContent(widgetSize = size, state = state)
    }

    override fun onEnabled(context: Context) = WeatherWidgetUpdater.onWidgetEnabled(context)

    override fun onDisabled(context: Context) = WeatherWidgetUpdater.onWidgetDisabled(context)
}

class WeatherWidgetReceiver2x2 : MyAppWidgetReceiver(WeatherWidget, WidgetSize.Small)

class WeatherWidgetReceiver4x2 : MyAppWidgetReceiver(WeatherWidget, WidgetSize.Medium)

class WeatherWidgetReceiver4x3 : MyAppWidgetReceiver(WeatherWidget, WidgetSize.Large)
