package com.looper.base.widget.image

import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject

/** What the user set up in the Image widget editor; each placed Image widget has its own. */
data class ImageWidgetConfig(
    /** Absolute paths of the cropped photos, shown in turn. */
    val photos: List<String> = emptyList(),
    /** How often the widget moves to the next photo. */
    val refreshMinutes: Int = 1,
    /** Opacity of the background, 0.01..1. */
    val transparency: Float = 1f,
    /** ARGB background color; ignored when [backgroundImage] is set. */
    val backgroundColor: Int = DEFAULT_BACKGROUND_COLOR,
    /** Absolute path of the background image, if the user picked one. */
    val backgroundImage: String? = null,
    /** ARGB color of the display style, shown while there is no photo. */
    val styleColor: Int = DEFAULT_STYLE_COLOR,
) {

    fun toBundle(): Bundle = Bundle().apply { putString(KEY_CONFIG, toJson()) }

    fun toJson(): String = JSONObject()
        .put("photos", JSONArray(photos))
        .put("refreshMinutes", refreshMinutes)
        .put("transparency", transparency.toDouble())
        .put("backgroundColor", backgroundColor)
        .put("backgroundImage", backgroundImage ?: JSONObject.NULL)
        .put("styleColor", styleColor)
        .toString()

    companion object {
        private const val KEY_CONFIG = "image_widget_config"
        const val DEFAULT_BACKGROUND_COLOR = 0xFFE0E0E0.toInt()
        const val DEFAULT_STYLE_COLOR = 0xFFA86F6F.toInt()

        fun fromBundle(bundle: Bundle): ImageWidgetConfig? = bundle.getString(KEY_CONFIG)?.let(::fromJson)

        fun fromJson(json: String): ImageWidgetConfig? = runCatching {
            val obj = JSONObject(json)
            val photos = obj.getJSONArray("photos")
            ImageWidgetConfig(
                photos = List(photos.length()) { photos.getString(it) },
                refreshMinutes = obj.optInt("refreshMinutes", 1),
                transparency = obj.optDouble("transparency", 1.0).toFloat(),
                backgroundColor = obj.optInt("backgroundColor", DEFAULT_BACKGROUND_COLOR),
                backgroundImage = if (obj.isNull("backgroundImage")) null else obj.getString("backgroundImage"),
                styleColor = obj.optInt("styleColor", DEFAULT_STYLE_COLOR),
            )
        }.getOrNull()
    }
}
