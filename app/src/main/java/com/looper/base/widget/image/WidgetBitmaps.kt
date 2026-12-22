package com.looper.base.widget.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.view.WindowManager
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Estimate of the RemoteViews bitmap memory cap: system_server allows `6 * width * height` bytes of the
 * default display, computed once at boot. On Android 17 (targetSdk 37) exceeding it fails the update.
 */
internal fun widgetMemoryCapBytes(context: Context): Long {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bounds = context.getSystemService(WindowManager::class.java)?.currentWindowMetrics?.bounds
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            return 6L * bounds.width() * bounds.height()
        }
    }
    val metrics = context.resources.displayMetrics
    return 6L * metrics.widthPixels * metrics.heightPixels
}

/**
 * Decodes [file] downsampled to about [maxDp] (the widget never needs more) and under [capBytes].
 * Use [Bitmap.Config.RGB_565] for opaque photos (2 bytes per pixel).
 */
internal fun decodeWidgetBitmap(
    context: Context,
    file: File,
    maxDp: Int,
    capBytes: Long,
    config: Bitmap.Config = Bitmap.Config.RGB_565,
): Bitmap? {
    if (!file.isFile) return null
    val targetPx = max(1, (maxDp * context.resources.displayMetrics.density).roundToInt())

    val bounds = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
        inPreferredConfig = config
    }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    // BitmapFactory upgrades translucent images to 4 bytes per pixel whatever the requested config.
    val decodedConfig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) bounds.outConfig else null
    val bytesPerPixel = when {
        decodedConfig != null && decodedConfig != config -> 4L
        config == Bitmap.Config.RGB_565 -> 2L
        config == Bitmap.Config.ALPHA_8 -> 1L
        else -> 4L
    }

    var sampleSize = 1
    // Stage 1: down to the widget size (keep the short side at least targetPx).
    while (bounds.outWidth / (sampleSize * 2) >= targetPx && bounds.outHeight / (sampleSize * 2) >= targetPx) {
        sampleSize *= 2
    }
    // Stage 2: under this image's share of the RemoteViews cap.
    while (max(1, bounds.outWidth / sampleSize).toLong() * max(1, bounds.outHeight / sampleSize) * bytesPerPixel > capBytes) {
        sampleSize *= 2
    }

    return BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = config
        },
    )
}

/** Copy of this bitmap drawn at [alpha] (0..1): Glance images have no alpha, so it is baked in. */
internal fun Bitmap.withAlpha(alpha: Float): Bitmap {
    if (alpha >= 1f) return this
    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(result).drawBitmap(this, 0f, 0f, Paint().apply { this.alpha = (alpha * 255).roundToInt() })
    recycle()
    return result
}
