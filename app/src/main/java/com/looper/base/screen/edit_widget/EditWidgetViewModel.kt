package com.looper.base.screen.edit_widget

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looper.base.screen.crop_image.CropImageViewModel
import com.looper.base.screen.edit_widget.data.DisplayStyles
import com.looper.base.screen.edit_widget.data.EditWidgetEffect
import com.looper.base.screen.edit_widget.data.EditWidgetUiState
import com.looper.base.screen.edit_widget.data.MAX_WIDGET_PHOTOS
import com.looper.base.screen.edit_widget.data.RefreshInterval
import com.looper.base.screen.edit_widget.data.WidgetBackground
import com.looper.base.utils.getDirectory
import com.looper.base.widget.core.PinWidgetResult
import com.looper.base.widget.core.WidgetCategory
import com.looper.base.widget.core.WidgetPinner
import com.looper.base.widget.core.WidgetSize
import com.looper.base.widget.image.ImageWidgetConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

class EditWidgetViewModel(
    private val application: Application,
    private val widgetPinner: WidgetPinner,
) : ViewModel() {

    val uiState: StateFlow<EditWidgetUiState>
        field = MutableStateFlow(EditWidgetUiState())

    val effects: SharedFlow<EditWidgetEffect>
        field = MutableSharedFlow(extraBufferCapacity = 1)

    init {
        viewModelScope.launch(Dispatchers.IO) { deleteOldEditedImages() }
    }

    fun updateLightTheme(isLightTheme: Boolean) {
        uiState.update { it.copy(isLightTheme = isLightTheme) }
    }

    fun updateSize(size: WidgetSize) {
        uiState.update { it.copy(size = size) }
    }

    fun updateStyleIndex(styleIndex: Int) {
        uiState.update { it.copy(styleIndex = styleIndex, photos = emptyList()) }
    }

    fun addPhoto(uri: Uri) {
        uiState.update { current ->
            if (current.photos.size >= MAX_WIDGET_PHOTOS || uri in current.photos) {
                current
            } else {
                current.copy(photos = current.photos + uri)
            }
        }
    }

    fun removePhoto(uri: Uri) {
        uiState.update { it.copy(photos = it.photos - uri) }
    }

    fun updateRefreshInterval(refreshInterval: RefreshInterval) {
        uiState.update { it.copy(refreshInterval = refreshInterval) }
    }

    fun updateTransparency(transparency: Float) {
        uiState.update { it.copy(transparency = transparency.coerceIn(0.01f, 1f)) }
    }

    fun updateBackground(background: WidgetBackground) {
        uiState.update { it.copy(background = background) }
    }

    /**
     * The photo picker only grants temporary access to [uri]: keep a private copy so the widget can
     * still read the image once it is on the Home screen.
     */
    fun updateBackgroundImage(uri: Uri) {
        viewModelScope.launch {
            val copy = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(
                        application.getDirectory(CropImageViewModel.IMAGE_FOLDER),
                        "background_${System.currentTimeMillis()}.jpg"
                    )
                    application.contentResolver.openInputStream(uri)!!.use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    }
                    Uri.fromFile(file)
                }.getOrNull()
            }
            if (copy != null) {
                updateBackground(WidgetBackground.Image(copy))
            } else {
                effects.emit(EditWidgetEffect.Failed)
            }
        }
    }

    /** Pins an Image widget of the selected size with the current settings. */
    fun installWidget() {
        val state = uiState.value
        if (state.isInstalling) return
        uiState.update { it.copy(isInstalling = true) }

        viewModelScope.launch {
            val result = try {
                widgetPinner.requestPin(WidgetCategory.Image, state.size, state.toConfig().toBundle())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            } finally {
                uiState.update { it.copy(isInstalling = false) }
            }

            when (result) {
                // The launcher shows its own dialog; WidgetPinnedReceiver attaches the config on success.
                PinWidgetResult.Requested -> Unit
                PinWidgetResult.NotSupported -> effects.emit(EditWidgetEffect.PinNotSupported)
                PinWidgetResult.Unavailable, null -> effects.emit(EditWidgetEffect.Failed)
            }
        }
    }

    private fun EditWidgetUiState.toConfig() = ImageWidgetConfig(
        photos = photos.mapNotNull { it.path },
        refreshMinutes = refreshInterval.minutes,
        transparency = transparency,
        backgroundColor = (background as? WidgetBackground.CustomColor)?.color?.toArgb()
            ?: ImageWidgetConfig.DEFAULT_BACKGROUND_COLOR,
        backgroundImage = (background as? WidgetBackground.Image)?.uri?.path,
        styleColor = DisplayStyles[styleIndex].toArgb(),
    )

    /** Edits older than a day are no longer needed: installed widgets keep their own copies. */
    private fun deleteOldEditedImages() {
        val limit = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
        runCatching {
            application.getDirectory(CropImageViewModel.IMAGE_FOLDER)
                .listFiles()
                ?.filter { it.lastModified() < limit }
                ?.forEach { it.delete() }
        }
    }
}
