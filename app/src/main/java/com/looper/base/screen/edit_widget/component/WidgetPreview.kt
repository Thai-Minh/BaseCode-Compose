package com.looper.base.screen.edit_widget.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.screen.edit_widget.LocalEditWidgetUiState
import com.looper.base.screen.edit_widget.data.DisplayStyles
import com.looper.base.screen.edit_widget.data.WidgetBackground
import com.looper.base.ui.theme.Color070707
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.Color252525
import com.looper.base.ui.theme.Color666666
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickable
import com.looper.base.widget.core.WidgetSize

@Composable
fun WidgetPreview(
    modifier: Modifier = Modifier,
    onThemeChange: (Boolean) -> Unit,
    onSizeChange: (WidgetSize) -> Unit,
) {
    val uiState = LocalEditWidgetUiState.current

    val widgetColor by animateColorAsState(
        targetValue = DisplayStyles[uiState.styleIndex],
    )

    val backgroundColor by animateColorAsState(
        targetValue = when (uiState.background) {
            is WidgetBackground.CustomColor -> uiState.background.color.copy(alpha = uiState.transparency)
            is WidgetBackground.Image -> Color.Transparent
        },
    )

    val modeColor by animateColorAsState(
        targetValue = if (uiState.isLightTheme) Color252525.copy(0.1f) else ColorFFFFFF.copy(0.1f),
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ModeGroup(
            modifier = Modifier
                .clip(CircleShape)
                .background(modeColor)
                .padding(2.dp),
            onSelect = onThemeChange
        )

        Box(
            modifier = Modifier
                .padding(vertical = 24.dp)
                .fillMaxWidth(if (uiState.size == WidgetSize.Small) 0.4f else 0.8f)
                .aspectRatio(uiState.size.columns / uiState.size.rows.toFloat())
                .clip(RoundedCornerShape(24.dp))
                .background(backgroundColor)
        ) {
            if (uiState.background is WidgetBackground.Image) {
                AsyncImage(
                    modifier = Modifier.matchParentSize().alpha(alpha = uiState.transparency),
                    model = uiState.background.uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop
                )
            }

            val photoModifier = Modifier
                .matchParentSize()
                .padding(16.dp)
                .clip(RoundedCornerShape(24.dp))

            if (uiState.photos.isNotEmpty()) {
                AsyncImage(
                    modifier = photoModifier,
                    model = uiState.photos.first(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(modifier = photoModifier.background(widgetColor))
            }
        }

        SizeGroup(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(modeColor)
                .padding(2.dp),
            onSizeChange = onSizeChange
        )
    }
}

@Composable
private fun ModeGroup(
    modifier: Modifier,
    onSelect: (Boolean) -> Unit
) {
    val isLightTheme = LocalEditWidgetUiState.current.isLightTheme

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        ModeItem(
            text = stringResourceCustom(R.string.light_mode),
            isSelected = isLightTheme,
            onClick = { onSelect(true) }
        )
        ModeItem(
            text = stringResourceCustom(R.string.dark_mode),
            isSelected = !isLightTheme,
            onClick = { onSelect(false) }
        )
    }
}

@Composable
private fun ModeItem(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Text(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) ColorFFFFFF else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        text = text,
        style = Typography.bodyMedium.copy(
            color = if (isSelected) Color070707 else Color666666,
            fontSize = 14.sp,
            fontWeight = FontWeight.W500
        )
    )
}

@Composable
private fun SizeGroup(
    modifier: Modifier = Modifier,
    onSizeChange: (WidgetSize) -> Unit
) {
    val selected = LocalEditWidgetUiState.current.size

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        WidgetSize.entries.forEach { size ->
            val isSelected = size == selected

            Text(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) Color0D70F3 else Color.Transparent)
                    .clickable(onClick = { onSizeChange(size) })
                    .padding(vertical = 10.dp),
                text = "${stringResourceCustom(size.nameRes)} ${
                    stringResourceCustom(R.string.widget_size_dimension, size.columns, size.rows)
                }",
                maxLines = 1,
                style = Typography.bodyMedium.copy(
                    color = if (isSelected) ColorFFFFFF else Color666666,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.W500,
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}
