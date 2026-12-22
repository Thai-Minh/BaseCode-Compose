package com.looper.base.screen.edit_widget.data

import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.looper.base.widget.core.WidgetSize

enum class RefreshInterval(val minutes: Int) {
    OneMinute(1),
    FiveMinutes(5),
    FifteenMinutes(15),
    ThirtyMinutes(30),
    SixtyMinutes(60)
}

sealed interface WidgetBackground {
    data class Image(val uri: Uri) : WidgetBackground
    data class CustomColor(val color: Color) : WidgetBackground
}

data class EditWidgetUiState(
    val isLightTheme: Boolean = true,
    val size: WidgetSize = WidgetSize.Small,
    val styleIndex: Int = 0,
    val photos: List<Uri> = emptyList(),
    val refreshInterval: RefreshInterval = RefreshInterval.OneMinute,
    val transparency: Float = 1f,
    val background: WidgetBackground = WidgetBackground.CustomColor(BackgroundPresets.first()),
    val isInstalling: Boolean = false,
)

sealed interface EditWidgetEffect {
    /** The launcher can't pin widgets from apps: the user has to add it from the Home screen. */
    data object PinNotSupported : EditWidgetEffect
    data object Failed : EditWidgetEffect
}

const val MAX_WIDGET_PHOTOS = 10

/** Width / height of the photo frame of a widget size, used to crop the photos. */
val WidgetSize.photoRatio: Float
    get() = if (this == WidgetSize.Medium) 2f else 1f

val DisplayStyles = listOf(
    Color(0xFFA86F6F),
    Color(0xFF4CE04C),
    Color(0xFF3A22F0),
    Color(0xFFFFB443),
    Color(0xFF00C2C7)
)

val BackgroundPresets = listOf(
    Color(0xFFE0E0E0),
    Color(0xFF000000),
    Color(0xFFFFFFFF),
    Color(0xFFE3EEFD)
)
