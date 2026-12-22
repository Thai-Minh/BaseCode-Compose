package com.looper.base.screen.crop_image

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

internal val CenterBias = Offset(0.5f, 0.5f)

internal fun rotatedSize(width: Int, height: Int, rotation: Int): Size =
    if (rotation % 180 == 0) {
        Size(width.toFloat(), height.toFloat())
    } else {
        Size(height.toFloat(), width.toFloat())
    }

internal fun cropSize(imageSize: Size, ratio: Float): Size =
    if (imageSize.width / imageSize.height > ratio) {
        Size(imageSize.height * ratio, imageSize.height)
    } else {
        Size(imageSize.width, imageSize.width / ratio)
    }

internal fun cropRect(imageSize: Size, ratio: Float, bias: Offset): Rect {
    val cropSize = cropSize(imageSize, ratio)

    return Rect(
        offset = Offset(
            x = (imageSize.width - cropSize.width) * bias.x,
            y = (imageSize.height - cropSize.height) * bias.y
        ),
        size = cropSize
    )
}

internal fun biasForCenter(imageSize: Size, ratio: Float, center: Offset): Offset {
    val cropSize = cropSize(imageSize, ratio)

    return Offset(
        x = axisBias(center.x, imageSize.width, cropSize.width),
        y = axisBias(center.y, imageSize.height, cropSize.height)
    )
}

private fun axisBias(center: Float, imageLength: Float, cropLength: Float): Float {
    val freeSpace = imageLength - cropLength

    return if (freeSpace > 0f) {
        ((center - cropLength / 2f) / freeSpace).coerceIn(0f, 1f)
    } else {
        0.5f
    }
}
