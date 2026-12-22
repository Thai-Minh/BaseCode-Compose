package com.looper.base.widget.image

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

/** A configured Image widget, with its photos decoded for RemoteViews. */
class ImageWidgetData(
    val config: ImageWidgetConfig,
    val photos: List<Bitmap>,
    val background: Bitmap?,
)

/**
 * Per-widget storage of the Image widgets: `files/widget_images/<appWidgetId>/` holds the config and
 * copies of the photos, so deleting the folder when the widget is removed cleans everything up.
 */
object ImageWidgetStore {

    /** Photos are never shown larger than a 4x4 widget. */
    private const val MAX_IMAGE_DP = 400
    private const val ROOT_FOLDER = "widget_images"
    private const val CONFIG_FILE = "config.json"

    /** Decoded widgets by appWidgetId. */
    val widgets: StateFlow<Map<Int, ImageWidgetData>>
        field = MutableStateFlow(emptyMap())

    /** What the launcher's "Add to Home screen" preview shows. */
    val preview: StateFlow<ImageWidgetData?>
        field = MutableStateFlow(null)

    suspend fun load(context: Context, appWidgetId: Int) = withContext(Dispatchers.IO) {
        if (appWidgetId in widgets.value) return@withContext
        val config = File(widgetDir(context, appWidgetId), CONFIG_FILE)
            .takeIf { it.isFile }
            ?.let { ImageWidgetConfig.fromJson(it.readText()) }
            ?: return@withContext
        val data = decode(context, config)
        widgets.update { it + (appWidgetId to data) }
    }

    suspend fun setPreview(context: Context, bundle: Bundle) = withContext(Dispatchers.IO) {
        preview.value = ImageWidgetConfig.fromBundle(bundle)?.let { decode(context, it) }
    }

    /** Copies the configured files into the widget's own folder, then decodes them. */
    suspend fun install(context: Context, appWidgetId: Int, bundle: Bundle) = withContext(Dispatchers.IO) {
        val source = ImageWidgetConfig.fromBundle(bundle) ?: return@withContext
        val dir = widgetDir(context, appWidgetId).apply {
            deleteRecursively()
            mkdirs()
        }

        val photos = source.photos.mapIndexedNotNull { index, path ->
            copyInto(File(path), File(dir, "photo_$index.jpg"))
        }
        val background = source.backgroundImage?.let { copyInto(File(it), File(dir, "background.jpg")) }
        val config = source.copy(photos = photos, backgroundImage = background)
        File(dir, CONFIG_FILE).writeText(config.toJson())

        val data = decode(context, config)
        widgets.update { it + (appWidgetId to data) }
        preview.value = null
    }

    fun delete(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> widgetDir(context, id).deleteRecursively() }
        widgets.update { it - appWidgetIds.toSet() }
    }

    private fun decode(context: Context, config: ImageWidgetConfig): ImageWidgetData {
        // Every bitmap of the widget shares the RemoteViews cap (the same Bitmap objects are reused by all
        // responsive sizes, so they are only counted once).
        val imageCount = config.photos.size + (if (config.backgroundImage != null) 1 else 0)
        val capPerImage = widgetMemoryCapBytes(context) / imageCount.coerceAtLeast(1)

        val photos = config.photos.mapNotNull { path ->
            decodeWidgetBitmap(context, File(path), MAX_IMAGE_DP, capPerImage)
        }
        val background = config.backgroundImage?.let { path ->
            decodeWidgetBitmap(context, File(path), MAX_IMAGE_DP, capPerImage, Bitmap.Config.ARGB_8888)
                ?.withAlpha(config.transparency)
        }
        return ImageWidgetData(config = config, photos = photos, background = background)
    }

    private fun widgetDir(context: Context, appWidgetId: Int) = File(File(context.filesDir, ROOT_FOLDER), "$appWidgetId")

    private fun copyInto(source: File, target: File): String? = runCatching {
        source.copyTo(target, overwrite = true).absolutePath
    }.getOrNull()
}
