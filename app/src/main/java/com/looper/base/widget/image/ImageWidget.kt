package com.looper.base.widget.image

import android.content.Context
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.glance.GlanceId
import androidx.glance.LocalContext
import androidx.glance.LocalGlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.looper.base.widget.core.MyAppWidgetDefinition
import com.looper.base.widget.core.MyAppWidgetReceiver
import com.looper.base.widget.core.WidgetSize

/**
 * Image widget: photos the user picked and cropped in the editor, shown in turn. Unlike the other
 * categories each placed widget has its own configuration, attached when the pin is confirmed.
 */
object ImageWidget : MyAppWidgetDefinition() {

    override val receivers = mapOf(
        WidgetSize.Small to ImageWidgetReceiver2x2::class.java,
        WidgetSize.Medium to ImageWidgetReceiver4x2::class.java,
        WidgetSize.Large to ImageWidgetReceiver4x4::class.java,
    )

    override suspend fun prepare(context: Context, glanceId: GlanceId) {
        val appWidgetId = appWidgetIdOf(context, glanceId) ?: return
        ImageWidgetStore.load(context, appWidgetId)
    }

    override suspend fun preparePreview(context: Context, config: Bundle) {
        ImageWidgetStore.setPreview(context, config)
    }

    override suspend fun onPinned(context: Context, appWidgetId: Int, config: Bundle) {
        ImageWidgetStore.install(context, appWidgetId, config)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        ImageWidgetStore.delete(context, appWidgetIds)
    }

    @Composable
    override fun Content(size: WidgetSize) {
        val context = LocalContext.current
        val glanceId = LocalGlanceId.current
        val appWidgetId = remember(glanceId) { appWidgetIdOf(context, glanceId) }
        val widgets by ImageWidgetStore.widgets.collectAsState()
        val preview by ImageWidgetStore.preview.collectAsState()

        // No real id: this is the launcher's "Add to Home screen" preview.
        ImageWidgetContent(data = if (appWidgetId == null) preview else widgets[appWidgetId])
    }

    /** Null for the fake ids Glance uses to draw previews. */
    private fun appWidgetIdOf(context: Context, glanceId: GlanceId): Int? =
        runCatching { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) }
            .getOrNull()
            ?.takeIf { it > 0 }
}

class ImageWidgetReceiver2x2 : MyAppWidgetReceiver(ImageWidget, WidgetSize.Small)

class ImageWidgetReceiver4x2 : MyAppWidgetReceiver(ImageWidget, WidgetSize.Medium)

class ImageWidgetReceiver4x4 : MyAppWidgetReceiver(ImageWidget, WidgetSize.Large)
