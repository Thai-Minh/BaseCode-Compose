package com.looper.base.widget.core

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.looper.base.widget.battery.BatteryWidget
import com.looper.base.widget.image.ImageWidget
import com.looper.base.widget.music.MusicWidget
import com.looper.base.widget.schedule.ScheduleWidget
import com.looper.base.widget.screentime.ScreenTimeWidget
import com.looper.base.widget.weather.WeatherWidget
import com.looper.base.widget.worldclock.WorldClockWidget

/**
 * A widget the gallery can pin: the receiver declared in the manifest, plus a factory for the widget
 * that renders the preview shown in the launcher's "Add to Home screen" dialog.
 */
class WidgetProvider(
    val receiver: Class<out GlanceAppWidgetReceiver>,
    val createWidget: () -> GlanceAppWidget,
)

/** Single source of truth mapping a category to its widgets. */
object WidgetRegistry {

    /** Categories missing here are shown as "Coming soon" in the gallery. */
    private val definitions: Map<WidgetCategory, MyAppWidgetDefinition> = mapOf(
        WidgetCategory.Battery to BatteryWidget,
        WidgetCategory.MusicPlayer to MusicWidget,
        WidgetCategory.WorldClock to WorldClockWidget,
        WidgetCategory.ScreenTime to ScreenTimeWidget,
        WidgetCategory.Weather to WeatherWidget,
        WidgetCategory.Schedule to ScheduleWidget,
        WidgetCategory.Image to ImageWidget,
    )

    fun definitionFor(category: WidgetCategory): MyAppWidgetDefinition? = definitions[category]

    /** Null when the category isn't implemented or has no widget of that size. */
    fun providerFor(category: WidgetCategory, size: WidgetSize): WidgetProvider? =
        definitions[category]?.provider(size)

    fun isAvailable(category: WidgetCategory): Boolean =
        WidgetSize.entries.any { size -> providerFor(category, size) != null }

    /** Special access the category's widgets need to show real data, if any. */
    fun requiredAccess(category: WidgetCategory): WidgetAccess? = definitions[category]?.requiredAccess
}
