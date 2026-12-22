package com.looper.base.screen.edit_widget.component

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.screen.edit_widget.LocalEditWidgetUiState
import com.looper.base.screen.edit_widget.data.DisplayStyles
import com.looper.base.screen.edit_widget.data.RefreshInterval
import com.looper.base.screen.edit_widget.data.WidgetBackground
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color070707
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.ColorE0E0E0
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickable
import com.looper.base.widget.core.WidgetSize

@Composable
fun WidgetGroup(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 90.dp),
    showUploadPhoto: Boolean,
    showRefreshInterval: Boolean,
    showChooseBackground: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onSizeChange: (WidgetSize) -> Unit,
    onStyleChange: (Int) -> Unit,
    onAddPhoto: () -> Unit,
    onRemovePhoto: (Uri) -> Unit,
    onRefreshIntervalChange: (RefreshInterval) -> Unit,
    onTransparencyChange: (Float) -> Unit,
    onBackgroundChange: (WidgetBackground) -> Unit,
    onPickBackgroundImage: () -> Unit
) {
    val uiState = LocalEditWidgetUiState.current

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        stickyHeader(key = "header") {
            val bgColor by animateColorAsState(
                targetValue = if (uiState.isLightTheme) ColorFFFFFF else Color000000,
            )

            WidgetPreview(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgColor)
                    // Consume touches so the list below doesn't react through the header.
                    .pointerInput(Unit) {}
                    .padding(16.dp),
                onThemeChange = onThemeChange,
                onSizeChange = onSizeChange
            )
        }

        item(key = "widget_other") {
            WidgetOther(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ColorFFFFFF)
                    .padding(vertical = 16.dp),
                selectedIndex = uiState.styleIndex,
                onSelect = onStyleChange
            )
        }

        item(key = "settings") {
            EditWidgetGroup(
                modifier = Modifier.padding(horizontal = 12.dp),
                config = uiState,
                showUploadPhoto = showUploadPhoto,
                showRefreshInterval = showRefreshInterval,
                showChooseBackground = showChooseBackground,
                onAddPhoto = onAddPhoto,
                onRemovePhoto = onRemovePhoto,
                onRefreshIntervalChange = onRefreshIntervalChange,
                onTransparencyChange = onTransparencyChange,
                onBackgroundChange = onBackgroundChange,
                onPickBackgroundImage = onPickBackgroundImage
            )
        }
    }
}

@Composable
private fun WidgetOther(
    modifier: Modifier = Modifier,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = modifier
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 16.dp),
            text = stringResourceCustom(R.string.display_style),
            style = Typography.titleMedium.copy(
                color = Color070707,
                fontSize = 16.sp,
                fontWeight = FontWeight.W600
            )
        )

        LazyRow(
            modifier = Modifier.padding(top = 12.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(
                items = DisplayStyles,
                key = { _, color -> color.value.toLong() }
            ) { index, color ->
                val isSelected = index == selectedIndex

                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = if (isSelected) 2.dp else 0.5.dp,
                            color = if (isSelected) Color0D70F3 else ColorE0E0E0,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .background(color)
                        .clickable { onSelect(index) }
                )
            }
        }
    }
}
