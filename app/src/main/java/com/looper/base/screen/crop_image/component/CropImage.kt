package com.looper.base.screen.crop_image.component

import android.net.Uri
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Scale
import com.looper.base.screen.crop_image.cropRect
import com.looper.base.screen.crop_image.cropSize
import com.looper.base.screen.crop_image.rotatedSize
import com.looper.base.ui.theme.Color000000
import kotlin.math.max
import kotlin.math.min

@Composable
fun CropImage(
    imageUri: Uri,
    imageSize: IntSize?,
    rotation: Int,
    ratio: Float,
    cropBias: Offset,
    onLoaded: (IntSize) -> Unit,
    onLoadFailed: () -> Unit,
    onMove: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnMove by rememberUpdatedState(onMove)
    val rotatedImage = imageSize?.let { rotatedSize(it.width, it.height, rotation) }

    BoxWithConstraints(
        modifier = modifier.pointerInput(rotatedImage, ratio) {
            val image = rotatedImage ?: return@pointerInput

            detectDragGestures { change, dragAmount ->
                change.consume()

                val fitScale = min(size.width / image.width, size.height / image.height)
                val cropSize = cropSize(image, ratio)
                val freeX = (image.width - cropSize.width) * fitScale
                val freeY = (image.height - cropSize.height) * fitScale

                currentOnMove(
                    Offset(
                        x = if (freeX >= 1f) dragAmount.x / freeX else 0f,
                        y = if (freeY >= 1f) dragAmount.y / freeY else 0f
                    )
                )
            }
        },
        contentAlignment = Alignment.Center
    ) {
        // Decode theo cạnh dài của khung chứa để ảnh vẫn nét khi xoay 90°.
        val decodeSize = max(constraints.maxWidth, constraints.maxHeight).coerceAtLeast(1)
        val request = remember(context, imageUri, decodeSize) {
            ImageRequest.Builder(context)
                .data(imageUri)
                .size(decodeSize)
                .scale(Scale.FIT)
                .build()
        }

        // Số dp ứng với 1px ảnh, để ảnh sau khi xoay vừa khít khung chứa.
        val fitScale = rotatedImage?.let {
            min(maxWidth.value / it.width, maxHeight.value / it.height)
        }

        AsyncImage(
            model = request,
            contentDescription = null,
            modifier = if (imageSize != null && fitScale != null) {
                // Layout theo kích thước chưa xoay, rotate() chỉ xoay lúc vẽ quanh tâm.
                Modifier
                    .requiredSize(
                        width = (imageSize.width * fitScale).dp,
                        height = (imageSize.height * fitScale).dp
                    )
                    .rotate(rotation.toFloat())
            } else {
                Modifier.fillMaxSize()
            },
            contentScale = ContentScale.Fit,
            onSuccess = { state ->
                onLoaded(IntSize(state.result.image.width, state.result.image.height))
            },
            onError = { onLoadFailed() }
        )

        if (rotatedImage != null && fitScale != null) {
            val crop = cropRect(rotatedImage, ratio, cropBias)

            Box(
                modifier = Modifier
                    .size(
                        width = (rotatedImage.width * fitScale).dp,
                        height = (rotatedImage.height * fitScale).dp
                    )
                    .drawBehind {
                        val scaleX = size.width / rotatedImage.width
                        val scaleY = size.height / rotatedImage.height

                        clipRect(
                            left = crop.left * scaleX,
                            top = crop.top * scaleY,
                            right = crop.right * scaleX,
                            bottom = crop.bottom * scaleY,
                            clipOp = ClipOp.Difference
                        ) {
                            drawRect(color = Color000000.copy(0.6f))
                        }
                    }
            )
        }
    }
}
