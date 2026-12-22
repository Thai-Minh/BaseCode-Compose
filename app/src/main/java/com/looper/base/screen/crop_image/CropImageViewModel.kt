package com.looper.base.screen.crop_image

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import com.looper.base.screen.crop_image.data.EditImageEffect
import com.looper.base.utils.getDirectory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

class CropImageViewModel(
    private val imageUri: String,
    private val ratio: Float,
    private val application: Application
) : ViewModel() {

    /** Kích thước ảnh do AsyncImage báo về; chỉ dùng tỉ lệ để tính khung cắt. */
    val imageSize: StateFlow<IntSize?>
        field = MutableStateFlow(null)

    val rotation: StateFlow<Int>
        field = MutableStateFlow(0)

    val cropBias: StateFlow<Offset>
        field = MutableStateFlow(CenterBias)

    val isSaving: StateFlow<Boolean>
        field = MutableStateFlow(false)

    private val effectChannel = Channel<EditImageEffect>(Channel.BUFFERED)
    val effect: Flow<EditImageEffect> = effectChannel.receiveAsFlow()

    fun onImageLoaded(size: IntSize) {
        imageSize.value = size
    }

    fun moveCrop(delta: Offset) {
        cropBias.update { bias ->
            Offset(
                x = (bias.x + delta.x).coerceIn(0f, 1f),
                y = (bias.y + delta.y).coerceIn(0f, 1f)
            )
        }
    }

    fun rotate(clockwise: Boolean) {
        val size = imageSize.value ?: return
        val currentRotation = rotation.value
        val currentSize = rotatedSize(size.width, size.height, currentRotation)
        val center = cropRect(currentSize, ratio, cropBias.value).center

        val newCenter = if (clockwise) {
            Offset(x = currentSize.height - center.y, y = center.x)
        } else {
            Offset(x = center.y, y = currentSize.width - center.x)
        }

        rotation.value = (currentRotation + if (clockwise) 90 else 270) % 360
        cropBias.value = biasForCenter(
            imageSize = Size(currentSize.height, currentSize.width),
            ratio = ratio,
            center = newCenter
        )
    }

    fun reset() {
        rotation.value = 0
        cropBias.value = CenterBias
    }

    fun save() {
        if (imageSize.value == null || isSaving.value) return

        isSaving.value = true
        val degrees = rotation.value
        val bias = cropBias.value

        viewModelScope.launch {
            val uri = runCatching {
                // Chỉ decode bitmap lúc lưu; màn hình hiển thị ảnh trực tiếp từ uri.
                val source = checkNotNull(decodeBitmap()) { "Cannot decode $imageUri" }

                withContext(Dispatchers.IO) {
                    try {
                        saveCroppedImage(source, degrees, bias)
                    } finally {
                        source.recycle()
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
            }.getOrNull()

            if (uri != null) {
                effectChannel.send(EditImageEffect.Saved(uri))
            } else {
                isSaving.value = false
                effectChannel.send(EditImageEffect.SaveFailed)
            }
        }
    }

    private suspend fun decodeBitmap(): Bitmap? {
        val request = ImageRequest.Builder(application)
            .data(imageUri.toUri())
            .size(MAX_IMAGE_SIZE)
            .scale(Scale.FIT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()

        val result = SingletonImageLoader.get(application).execute(request)

        return (result as? SuccessResult)?.image?.toBitmap()
    }

    private fun saveCroppedImage(source: Bitmap, degrees: Int, bias: Offset): Uri {
        val cropped = source.crop(degrees, bias)
        val file = File(
            application.getDirectory(IMAGE_FOLDER),
            "image_${System.currentTimeMillis()}.jpg"
        )

        try {
            file.outputStream().use { output ->
                check(cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output))
            }
        } catch (error: Exception) {
            file.delete()
            throw error
        } finally {
            if (cropped !== source) cropped.recycle()
        }

        return Uri.fromFile(file)
    }

    private fun Bitmap.crop(degrees: Int, bias: Offset): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat()).also { matrix.mapRect(it) }
        val crop = cropRect(Size(bounds.width(), bounds.height()), ratio, bias)

        val area = RectF(crop.left, crop.top, crop.right, crop.bottom).apply {
            offset(bounds.left, bounds.top)
        }
        Matrix().also { matrix.invert(it) }.mapRect(area)

        val x = area.left.roundToInt().coerceIn(0, width - 1)
        val y = area.top.roundToInt().coerceIn(0, height - 1)

        return Bitmap.createBitmap(
            this,
            x,
            y,
            area.width().roundToInt().coerceIn(1, width - x),
            area.height().roundToInt().coerceIn(1, height - y),
            matrix,
            true
        )
    }

    companion object {
        private const val MAX_IMAGE_SIZE = 2048
        private const val JPEG_QUALITY = 95

        /** Cropped photos of the Image widget editor; installed widgets keep their own copies. */
        const val IMAGE_FOLDER = "edited_images"
    }
}
