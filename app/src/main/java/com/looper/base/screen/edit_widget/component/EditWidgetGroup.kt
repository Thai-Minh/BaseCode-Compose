package com.looper.base.screen.edit_widget.component

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.screen.dialog.LocalDialogState
import com.looper.base.screen.edit_widget.data.BackgroundPresets
import com.looper.base.screen.edit_widget.data.EditWidgetUiState
import com.looper.base.screen.edit_widget.data.MAX_WIDGET_PHOTOS
import com.looper.base.screen.edit_widget.data.RefreshInterval
import com.looper.base.screen.edit_widget.data.WidgetBackground
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color070707
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.Color666666
import com.looper.base.ui.theme.ColorE0E0E0
import com.looper.base.ui.theme.ColorEDF3FB
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickable
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun EditWidgetGroup(
    modifier: Modifier = Modifier,
    config: EditWidgetUiState,
    showUploadPhoto: Boolean,
    showRefreshInterval: Boolean,
    showChooseBackground: Boolean,
    onAddPhoto: () -> Unit,
    onRemovePhoto: (Uri) -> Unit,
    onRefreshIntervalChange: (RefreshInterval) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onBackgroundChange: (WidgetBackground) -> Unit,
    onPickBackgroundImage: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ColorFFFFFF)
            .padding(vertical = 16.dp)
    ) {
        if (showUploadPhoto) {
            UploadPhotoGroup(
                photos = config.photos,
                onAddPhoto = onAddPhoto,
                onRemovePhoto = onRemovePhoto
            )

            Divider()
        }

        if (showRefreshInterval) {
            RefreshIntervalGroup(
                selected = config.refreshInterval,
                onSelect = onRefreshIntervalChange
            )

            Divider()
        }

        TransparencyGroup(
            value = config.transparency,
            onValueChange = onTransparencyChange
        )

        if (showChooseBackground) {
            Divider()

            BackgroundGroup(
                selected = config.background,
                onColorChange = onBackgroundChange,
                onPickImage = onPickBackgroundImage
            )
        }
    }
}

@Composable
private fun Divider() {
    Spacer(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(Color000000.copy(0.05f))
    )
}

@Composable
private fun Header(
    title: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = title,
            style = Typography.titleMedium.copy(
                color = Color070707,
                fontSize = 16.sp,
                fontWeight = FontWeight.W600
            )
        )
        trailing()
    }
}

@Composable
private fun UploadPhotoGroup(
    photos: List<Uri>,
    onAddPhoto: () -> Unit,
    onRemovePhoto: (Uri) -> Unit
) {
    Column {
        Header(
            title = stringResourceCustom(R.string.upload_photos),
            trailing = {
                Text(
                    text = "${photos.size}/$MAX_WIDGET_PHOTOS",
                    style = Typography.bodyMedium.copy(
                        color = Color666666,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.W500
                    )
                )
            }
        )

        LazyRow(
            modifier = Modifier.padding(top = 16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (photos.size < MAX_WIDGET_PHOTOS) {
                item(key = "add") {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ColorEDF3FB)
                            .clickable(onClick = onAddPhoto),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            modifier = Modifier.size(30.dp),
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color0D70F3)
                        )
                    }
                }
            }

            itemsIndexed(photos, key = { _, uri -> uri.toString() }) { _, uri ->
                Box(modifier = Modifier.size(56.dp)) {
                    AsyncImage(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop
                    )

                    Image(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 6.dp, y = (-6).dp)
                            .clip(CircleShape)
                            .clickable(onClick = { onRemovePhoto(uri) }),
                        painter = painterResource(R.drawable.ic_remove),
                        contentDescription = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun RefreshIntervalGroup(
    selected: RefreshInterval,
    onSelect: (RefreshInterval) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Header(
        title = stringResourceCustom(R.string.refresh_interval),
        trailing = {
            Box {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color0D70F3.copy(0.1f))
                        .clickable(onClick = { expanded = true })
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResourceCustom(
                            R.string.refresh_interval_minutes,
                            selected.minutes
                        ),
                        style = Typography.bodyMedium.copy(
                            color = Color0D70F3,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.W500
                        )
                    )
                    Image(
                        modifier = Modifier.padding(start = 2.dp),
                        painter = painterResource(R.drawable.ic_arrow_down),
                        contentDescription = null
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    containerColor = ColorFFFFFF
                ) {
                    RefreshInterval.entries.forEach { interval ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResourceCustom(
                                        R.string.refresh_interval_minutes,
                                        interval.minutes
                                    ),
                                    style = Typography.bodyMedium.copy(
                                        color = if (interval == selected) Color0D70F3 else Color070707,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.W500
                                    )
                                )
                            },
                            onClick = {
                                expanded = false
                                onSelect(interval)
                            }
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun TransparencyGroup(
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column {
        Header(title = stringResourceCustom(R.string.transparency)) {
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = Typography.bodyMedium.copy(
                    color = Color666666,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.W500
                )
            )
        }

        TransparencySlider(
            modifier = Modifier
                .padding(top = 16.dp, start = 16.dp, end = 16.dp)
                .fillMaxWidth(),
            value = value,
            onValueChange = onValueChange
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransparencySlider(
    modifier: Modifier = Modifier,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Slider(
        modifier = modifier,
        value = value,
        onValueChange = onValueChange,
        valueRange = 0.01f..1f,
        thumb = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(ColorFFFFFF)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color0D70F3)
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val extra = 24.dp.roundToPx()
                        val placeable = measurable.measure(
                            constraints.copy(
                                minWidth = constraints.minWidth + extra,
                                maxWidth = constraints.maxWidth + extra
                            )
                        )
                        layout(constraints.maxWidth, placeable.height) {
                            placeable.place(-extra / 2, 0)
                        }
                    }
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(CircleShape)
                    .checkerboard()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color0D70F3.copy(alpha = 0f),
                            1f to Color0D70F3
                        )
                    )
            )
        }
    )
}

/** Transparency pattern drawn behind the slider track (Control-Center used a bitmap for it). */
private fun Modifier.checkerboard(): Modifier = drawBehind {
    val cell = 6.dp.toPx()
    drawRect(Color.White)
    var row = 0
    var y = 0f
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else cell
        while (x < size.width) {
            drawRect(ColorE0E0E0, topLeft = Offset(x, y), size = Size(cell, cell))
            x += cell * 2
        }
        y += cell
        row++
    }
}

@Composable
private fun BackgroundGroup(
    selected: WidgetBackground,
    onColorChange: (WidgetBackground) -> Unit,
    onPickImage: () -> Unit
) {
    val dialogState = LocalDialogState.current
    val scope = rememberCoroutineScope()
    val selectedColor = (selected as? WidgetBackground.CustomColor)?.color
    val customColor = selectedColor?.takeIf { it !in BackgroundPresets }

    Column {
        Header(
            title = stringResourceCustom(R.string.background),
            trailing = {}
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "add_image_background") {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color0D70F3.copy(0.1f))
                        .clickable(onClick = onPickImage),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected is WidgetBackground.Image) {
                        AsyncImage(
                            modifier = Modifier.size(40.dp),
                            model = selected.uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.ic_add_photo),
                            contentDescription = null
                        )
                    }
                }
            }

            item("color_picker") {
                ColorWheelItem(
                    customColor = customColor,
                    onClick = {
                        scope.launch {
                            val color = dialogState.showColorPickerDialog(customColor ?: ColorFFFFFF)
                                ?: return@launch
                            onColorChange(WidgetBackground.CustomColor(color))
                        }
                    }
                )
            }

            items(
                items = BackgroundPresets, key = { color -> color.toString() }
            ) {
                ColorItem(
                    color = it,
                    isSelected = selectedColor == it,
                    onClick = { onColorChange(WidgetBackground.CustomColor(it)) }
                )
            }
        }
    }
}

@Composable
private fun ColorWheelItem(
    customColor: Color?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                Brush.sweepGradient(
                    listOf(
                        Color(0xFFFF3B30),
                        Color(0xFFFFCC00),
                        Color(0xFF34C759),
                        Color(0xFF00C7FF),
                        Color(0xFF5856D6),
                        Color(0xFFFF2D92),
                        Color(0xFFFF3B30)
                    )
                )
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
            .clip(CircleShape)
            .background(customColor ?: ColorFFFFFF),
        contentAlignment = Alignment.Center
    ) {
        if (customColor != null) {
            Image(
                modifier = Modifier.size(16.dp),
                painter = painterResource(R.drawable.ic_selected),
                contentDescription = null
            )
        }
    }
}

@Composable
private fun ColorItem(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(width = 1.dp, color = ColorE0E0E0, shape = CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Image(
                modifier = Modifier.size(16.dp),
                painter = painterResource(R.drawable.ic_selected),
                contentDescription = null
            )
        }
    }
}
