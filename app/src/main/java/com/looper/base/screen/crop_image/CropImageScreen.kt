package com.looper.base.screen.crop_image

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.screen.crop_image.component.CropImage
import com.looper.base.screen.crop_image.data.EditImageEffect
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color070707
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.ColorD9D9D9
import com.looper.base.ui.theme.ColorF6F6F6
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CropImageScreen(
    ratio: Float,
    imageUri: Uri,
    onBack: () -> Unit,
    onDone: (Uri) -> Unit
) {
    val context = LocalContext.current

    val viewModel: CropImageViewModel = koinViewModel(
        parameters = { parametersOf(imageUri.toString(), ratio) }
    )

    val imageSize by viewModel.imageSize.collectAsStateWithLifecycle()
    val rotation by viewModel.rotation.collectAsStateWithLifecycle()
    val cropBias by viewModel.cropBias.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val errorMessage = stringResourceCustom(R.string.something_went_wrong)
    val currentOnDone by rememberUpdatedState(onDone)

    LaunchedEffect(viewModel) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is EditImageEffect.Saved -> currentOnDone(effect.uri)

                EditImageEffect.SaveFailed -> {
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BackHandler(enabled = isSaving) {}

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ColorF6F6F6)
        ) {
            ActionBar(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                    .fillMaxWidth(),
                onBack = onBack
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color000000.copy(0.6f)),
                contentAlignment = Alignment.Center
            ) {
                CropImage(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    imageUri = imageUri,
                    imageSize = imageSize,
                    rotation = rotation,
                    ratio = ratio,
                    cropBias = cropBias,
                    onLoaded = viewModel::onImageLoaded,
                    onLoadFailed = {
                        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                    onMove = viewModel::moveCrop
                )

                if (imageSize == null) {
                    CircularProgressIndicator(color = Color0D70F3)
                }
            }

            BottomBar(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                onClose = onBack,
                onRotateRight = { viewModel.rotate(clockwise = true) },
                onRotateLeft = { viewModel.rotate(clockwise = false) },
                onDone = viewModel::save
            )
        }

        if (isSaving) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color000000.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color0D70F3)
            }
        }
    }
}

@Composable
private fun ActionBar(
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(56.dp)
                .clip(shape = CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(shape = CircleShape)
                    .background(ColorD9D9D9),
                contentScale = ContentScale.Inside,
                colorFilter = ColorFilter.tint(Color070707)
            )
        }

        Text(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 64.dp),
            text = stringResourceCustom(R.string.photo_polaroid),
            style = Typography.titleMedium.copy(
                color = Color070707,
                fontSize = 18.sp,
                fontWeight = W500
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BottomBar(
    onClose: () -> Unit,
    onRotateRight: () -> Unit,
    onRotateLeft: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomBarAction(R.drawable.ic_close_ad, onClose)
        BottomBarAction(R.drawable.ic_rotate_right, onRotateRight)
        BottomBarAction(R.drawable.ic_rotate_left, onRotateLeft)
        BottomBarAction(R.drawable.ic_crop_done, onDone)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomBarAction(icon: Int, onClick: () -> Unit) {
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            contentScale = ContentScale.Inside,
            modifier = Modifier
                .size(56.dp)
                .clip(shape = CircleShape)
                .clickable(onClick = onClick)
                .padding(12.dp)
        )
    }
}
