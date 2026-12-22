package com.looper.base.screen.edit_widget

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.ads.AdsManager
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.screen.edit_widget.component.WidgetGroup
import com.looper.base.screen.edit_widget.data.EditWidgetEffect
import com.looper.base.screen.edit_widget.data.EditWidgetUiState
import com.looper.base.screen.edit_widget.data.photoRatio
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color070707
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.ColorD9D9D9
import com.looper.base.ui.theme.ColorF6F6F6
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickable
import org.koin.compose.viewmodel.koinViewModel

val LocalEditWidgetUiState = compositionLocalOf<EditWidgetUiState> {
    error("No EditWidgetUiState provided")
}

@Composable
fun EditWidgetScreen(
    title: String,
    viewModel: EditWidgetViewModel = koinViewModel(),
    onBack: () -> Unit,
    onCropPhoto: (imageUri: Uri, ratio: Float) -> Unit
) {
    val context = LocalContext.current
    val config by viewModel.uiState.collectAsStateWithLifecycle()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        // Photos are cropped to the frame of the selected size.
        if (uri != null) onCropPhoto(uri, viewModel.uiState.value.size.photoRatio)
    }

    val backgroundImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.updateBackgroundImage(uri)
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            val message = when (effect) {
                EditWidgetEffect.PinNotSupported -> R.string.widget_pin_manual_title
                EditWidgetEffect.Failed -> R.string.something_went_wrong
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ColorF6F6F6)
            .statusBarsPadding()
    ) {
        ActionBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            title = title,
            onBack = onBack
        )

        CompositionLocalProvider(
            LocalEditWidgetUiState provides config
        ) {
            WidgetGroup(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp),
                contentPadding = PaddingValues(bottom = 120.dp),
                showUploadPhoto = true,
                showRefreshInterval = true,
                showChooseBackground = true,
                onThemeChange = viewModel::updateLightTheme,
                onSizeChange = viewModel::updateSize,
                onStyleChange = viewModel::updateStyleIndex,
                onAddPhoto = {
                    AdsManager.ignoreShowAppOpenAdOnetime()
                    photoPicker.launch(
                        PickVisualMediaRequest(mediaType = ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemovePhoto = viewModel::removePhoto,
                onRefreshIntervalChange = viewModel::updateRefreshInterval,
                onTransparencyChange = viewModel::updateTransparency,
                onBackgroundChange = viewModel::updateBackground,
                onPickBackgroundImage = {
                    AdsManager.ignoreShowAppOpenAdOnetime()
                    backgroundImagePicker.launch(
                        PickVisualMediaRequest(mediaType = ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color0D70F3)
                .clickable(enabled = !config.isInstalling, onClick = viewModel::installWidget)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (config.isInstalling) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ColorFFFFFF, strokeWidth = 2.dp)
            } else {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResourceCustom(R.string.install_widgets),
                    style = Typography.titleMedium.copy(
                        color = ColorFFFFFF,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.W500,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}

@Composable
private fun ActionBar(
    modifier: Modifier = Modifier,
    title: String,
    onBack: () -> Unit,
) {
    Box(
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(56.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
        ) {
            Image(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ColorD9D9D9),
                painter = painterResource(R.drawable.ic_back),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color000000),
                contentScale = ContentScale.Inside
            )
        }

        Text(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 64.dp),
            text = title,
            style = Typography.titleMedium.copy(
                color = Color070707,
                fontSize = 18.sp,
                fontWeight = FontWeight.W500
            )
        )
    }
}
