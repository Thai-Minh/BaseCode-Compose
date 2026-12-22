package com.looper.base.widget.core

import android.content.Context
import android.os.Bundle
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.CancellationException

sealed interface PinWidgetResult {
    /** The launcher accepted the request and shows its own confirmation dialog. */
    data object Requested : PinWidgetResult

    /** Android < 8.0 or a launcher without pinning support: the user has to add the widget manually. */
    data object NotSupported : PinWidgetResult

    /** No widget is registered for this category/size yet. */
    data object Unavailable : PinWidgetResult
}

/** Asks the launcher to pin a widget to the Home screen (AppWidgetManager.requestPinAppWidget). */
class WidgetPinner(private val context: Context) {

    /**
     * @param config per-widget configuration (e.g. the photos of an Image widget). It is shown in the
     * launcher preview ([MyAppWidgetDefinition.preparePreview]) and, once the user confirms, handed to
     * [MyAppWidgetDefinition.onPinned] with the id of the new widget.
     */
    suspend fun requestPin(
        category: WidgetCategory,
        size: WidgetSize,
        config: Bundle? = null,
    ): PinWidgetResult {
        val provider = WidgetRegistry.providerFor(category, size) ?: return PinWidgetResult.Unavailable
        val manager = GlanceAppWidgetManager(context)
        val successCallback = WidgetPinnedReceiver.successCallback(context, category, config)

        if (config != null) {
            runCatching { WidgetRegistry.definitionFor(category)?.preparePreview(context, config) }
                .onFailure { if (it is CancellationException) throw it }
        }

        val requested = try {
            manager.requestPinGlanceAppWidget(
                receiver = provider.receiver,
                preview = provider.createWidget(),
                successCallback = successCallback,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Rendering the preview failed: still let the user pin the widget, just without a preview.
            runCatching {
                manager.requestPinGlanceAppWidget(
                    receiver = provider.receiver,
                    successCallback = successCallback,
                )
            }.getOrDefault(false)
        }

        return if (requested) PinWidgetResult.Requested else PinWidgetResult.NotSupported
    }
}
