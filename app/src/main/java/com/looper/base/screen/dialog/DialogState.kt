package com.looper.base.screen.dialog

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.channels.Channel

val LocalDialogState = compositionLocalOf {
    DialogState()
}

@Stable
class DialogState {
    private val noInternetDialogChannel = Channel<Boolean>()
    var showNoInternetDialog by mutableStateOf(false)
        private set

    private val colorPickerDialogChannel = Channel<Color?>()

    /** Initial color of the color picker while it is shown, null when hidden. */
    var showColorPickerDialog by mutableStateOf<Color?>(null)
        private set

    suspend fun showNoInternetDialog(): Boolean? {
        showNoInternetDialog = true

        return try {
            noInternetDialogChannel.receive()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun dismissNoInternetDialog(result: Boolean) {
        showNoInternetDialog = false

        noInternetDialogChannel.trySend(result)
    }

    /** Returns the picked color, or null if the user cancelled. */
    suspend fun showColorPickerDialog(initialColor: Color): Color? {
        showColorPickerDialog = initialColor

        return try {
            colorPickerDialogChannel.receive()
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun dismissColorPickerDialog(result: Color?) {
        showColorPickerDialog = null

        colorPickerDialogChannel.trySend(result)
    }
}
