package com.looper.base.screen.crop_image.data

import android.net.Uri

sealed interface EditImageEffect {
    data class Saved(val uri: Uri) : EditImageEffect
    data object SaveFailed : EditImageEffect
}
