package com.looper.base.widget.core

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent

/**
 * Everything that makes one widget category: its sizes, how to load and draw it, and its lifecycle hooks.
 * Each category is a single `object` extending this; data fetching stays in the category's updater.
 */
abstract class MyAppWidgetDefinition {

    /**
     * One receiver per size, each declared in the manifest: the launcher takes the initial span of a
     * widget from the receiver's `appwidget-provider` XML. Only the sizes listed here exist.
     */
    abstract val receivers: Map<WidgetSize, Class<out GlanceAppWidgetReceiver>>

    /** Special access the widgets need to show real data, if any. */
    open val requiredAccess: WidgetAccess? = null

    /** Loads what the first frame needs, before the composition starts. */
    open suspend fun prepare(context: Context) {}

    /** The widget UI. Already wrapped in GlanceTheme. */
    @Composable
    abstract fun Content(size: WidgetSize)

    /** First widget of one of the sizes placed (fires once per receiver). */
    open fun onEnabled(context: Context) {}

    /** Last widget of one of the sizes removed (fires once per receiver: check [hasWidgets]). */
    open fun onDisabled(context: Context) {}

    fun createWidget(size: WidgetSize): GlanceAppWidget = MyAppWidget(this, size)

    /** Null when the category has no widget of that size. */
    fun provider(size: WidgetSize): WidgetProvider? =
        receivers[size]?.let { receiver -> WidgetProvider(receiver) { createWidget(size) } }

    /** Whether at least one widget of this category, any size, is on the Home screen. */
    fun hasWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return receivers.values.any { receiver ->
            manager.getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty()
        }
    }


    /**
     * Redraws every placed widget of this category, each with the widget of its own size.
     *
     * Don't use Glance's `GlanceAppWidget.updateAll` instead: it finds widgets by class, and every
     * category and size shares [MyAppWidget].
     */
    suspend fun updatePlacedWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val glanceManager = GlanceAppWidgetManager(context)
        receivers.forEach { (size, receiver) ->
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, receiver))
            if (ids.isEmpty()) return@forEach
            val widget = createWidget(size)
            ids.forEach { id -> widget.update(context, glanceManager.getGlanceIdBy(id)) }
        }
    }
}

/**
 * The only GlanceAppWidget of the app: draws [definition] at [size].
 *
 * Responsive rather than Exact: some launchers report sizes bigger than the widget really gets, and with
 * Exact they then fall back to the smallest layout. With breakpoints the launcher picks the largest
 * layout that actually fits.
 */
class MyAppWidget(
    private val definition: MyAppWidgetDefinition,
    private val size: WidgetSize,
) : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(size.breakpoints.toSet())

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        definition.prepare(context)

        provideContent {
            GlanceTheme {
                definition.Content(size)
            }
        }
    }
}

/** Base receiver: one subclass per size and category, declared in the manifest. */
abstract class MyAppWidgetReceiver(
    private val definition: MyAppWidgetDefinition,
    size: WidgetSize,
) : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = definition.createWidget(size)

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        definition.onEnabled(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        definition.onDisabled(context)
    }
}
