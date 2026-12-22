package com.looper.base.widget.image

import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import com.looper.base.R
import com.looper.base.activities.MainActivity

private val WidgetCornerRadius = 24.dp
private val PhotoPadding = 16.dp

/** Background (color or image, with its transparency), then the photos in a rounded frame. */
@Composable
internal fun ImageWidgetContent(data: ImageWidgetData?) {
    val config = data?.config ?: ImageWidgetConfig()
    val background = data?.background

    var modifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .cornerRadius(WidgetCornerRadius)
    if (background == null) {
        modifier = modifier.background(Color(config.backgroundColor).copy(alpha = config.transparency))
    }

    Box(modifier = modifier.clickable(actionStartActivity<MainActivity>())) {
        if (background != null) {
            Image(
                provider = ImageProvider(background),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        Box(modifier = GlanceModifier.fillMaxSize().padding(PhotoPadding)) {
            Box(modifier = GlanceModifier.fillMaxSize().cornerRadius(WidgetCornerRadius)) {
                Photos(data?.photos.orEmpty(), config)
            }
        }
    }
}

@Composable
private fun Photos(photos: List<android.graphics.Bitmap>, config: ImageWidgetConfig) {
    when (photos.size) {
        0 -> Box(modifier = GlanceModifier.fillMaxSize().background(Color(config.styleColor))) {}

        1 -> Photo(photos.first())

        else -> {
            val context = LocalContext.current
            val flipper = RemoteViews(context.packageName, R.layout.widget_image_flipper).apply {
                setInt(R.id.widget_image_flipper, "setFlipInterval", config.refreshMinutes * 60_000)
            }
            AndroidRemoteViews(
                remoteViews = flipper,
                containerViewId = R.id.widget_image_flipper,
                modifier = GlanceModifier.fillMaxSize(),
            ) {
                photos.forEach { photo -> Photo(photo) }
            }
        }
    }
}

@Composable
private fun Photo(photo: android.graphics.Bitmap) {
    Image(
        provider = ImageProvider(photo),
        contentDescription = null,
        modifier = GlanceModifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
    )
}
