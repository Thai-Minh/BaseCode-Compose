package com.looper.base.screen.widget.detail

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.base.R
import com.looper.base.screen.widget.WidgetTopBar
import com.looper.base.screen.widget.schedule.ScheduleCalendarCard
import com.looper.base.screen.widget.screentime.ScreenTimeGoalCard
import com.looper.base.screen.widget.weather.WeatherLocationCard
import com.looper.base.screen.widget.worldclock.WorldClockCitiesCard
import com.looper.base.ui.theme.BaseCodeComposeTheme
import com.looper.base.widget.core.WidgetAccess
import com.looper.base.widget.core.WidgetCategory
import com.looper.base.widget.core.WidgetRegistry
import com.looper.base.widget.core.WidgetSize
import org.koin.compose.viewmodel.koinViewModel

/** Home-screen grid drawn behind each size option (a typical 4-column launcher). */
private const val GRID_COLUMNS = 4
private const val GRID_ROWS = 3

@Composable
fun WidgetCategoryDetailScreen(
    onBack: () -> Unit,
    onEditWorldClockCities: () -> Unit,
    onSearchWeatherLocation: () -> Unit,
    viewModel: WidgetCategoryDetailViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showManualAddGuide by rememberSaveable { mutableStateOf(false) }

    // Special access (e.g. notification access for Music) is granted in Settings: re-check on resume.
    val requiredAccess = remember(uiState.category) { WidgetRegistry.requiredAccess(uiState.category) }
    var isAccessGranted by remember { mutableStateOf(requiredAccess?.isGranted(context) ?: true) }
    LifecycleResumeEffect(requiredAccess) {
        val granted = requiredAccess?.isGranted(context) ?: true
        // Just granted in Settings: refresh widgets already on the Home screen.
        if (granted && !isAccessGranted) requiredAccess?.onGranted(context)
        isAccessGranted = granted
        onPauseOrDispose { }
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                WidgetCategoryDetailEffect.ShowManualAddGuide -> showManualAddGuide = true
                WidgetCategoryDetailEffect.ComingSoon ->
                    Toast.makeText(context, R.string.widget_coming_soon, Toast.LENGTH_SHORT).show()
            }
        }
    }

    WidgetCategoryDetailContent(
        uiState = uiState,
        missingAccess = requiredAccess?.takeUnless { isAccessGranted },
        onGrantAccess = { access -> access.openSettings(context) },
        categorySettings = when (uiState.category) {
            WidgetCategory.WorldClock -> {
                { WorldClockCitiesCard(onEditCities = onEditWorldClockCities) }
            }
            WidgetCategory.ScreenTime -> {
                { ScreenTimeGoalCard() }
            }
            WidgetCategory.Weather -> {
                { WeatherLocationCard(onSearchCity = onSearchWeatherLocation) }
            }
            WidgetCategory.Schedule -> {
                { ScheduleCalendarCard() }
            }
            else -> null
        },
        onBack = onBack,
        onSizeClick = viewModel::onSizeSelected,
    )

    if (showManualAddGuide) {
        ManualAddGuideDialog(
            widgetName = stringResource(uiState.category.titleRes),
            onDismiss = { showManualAddGuide = false },
        )
    }
}

@Composable
private fun WidgetCategoryDetailContent(
    uiState: WidgetCategoryDetailUiState,
    missingAccess: WidgetAccess?,
    onGrantAccess: (WidgetAccess) -> Unit,
    /** Category-specific options shown above the sizes (e.g. World Clock cities). */
    categorySettings: (@Composable () -> Unit)?,
    onBack: () -> Unit,
    onSizeClick: (WidgetSize) -> Unit,
) {
    Scaffold(
        topBar = {
            WidgetTopBar(title = stringResource(uiState.category.titleRes), onBack = onBack)
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (missingAccess != null) {
                item(key = "access") {
                    AccessCard(access = missingAccess, onGrant = { onGrantAccess(missingAccess) })
                }
            }
            if (categorySettings != null) {
                item(key = "category_settings") { categorySettings() }
            }
            item {
                Text(
                    text = stringResource(R.string.widget_detail_choose_size),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            items(items = uiState.sizeOptions, key = { it.size.name }) { option ->
                WidgetSizeCard(
                    size = option.size,
                    enabled = option.isAvailable && !uiState.isPinning,
                    onClick = { onSizeClick(option.size) },
                )
            }
        }
    }
}

/** Explains why special access is needed; pinning still works, the widget then asks for it too. */
@Composable
private fun AccessCard(access: WidgetAccess, onGrant: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(access.titleRes), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.padding(top = 6.dp))
            Text(
                text = stringResource(access.messageRes, stringResource(R.string.app_name)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.padding(top = 12.dp))
            Button(onClick = onGrant) {
                Text(text = stringResource(R.string.widget_access_grant))
            }
        }
    }
}

@Composable
private fun WidgetSizeCard(
    size: WidgetSize,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedCard(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetFootprint(
                columns = size.columns,
                rows = size.rows,
                modifier = Modifier.width(88.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.widget_size_dimension, size.columns, size.rows),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(size.nameRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.widget_detail_add_to_home),
            )
        }
    }
}

/** Mini Home-screen grid with the cells the widget occupies highlighted. */
@Composable
private fun WidgetFootprint(
    columns: Int,
    rows: Int,
    modifier: Modifier = Modifier,
) {
    val cellColor = MaterialTheme.colorScheme.surfaceVariant
    val widgetColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.aspectRatio(GRID_COLUMNS / GRID_ROWS.toFloat())) {
        val gap = 3.dp.toPx()
        val cellWidth = (size.width - gap * (GRID_COLUMNS - 1)) / GRID_COLUMNS
        val cellHeight = (size.height - gap * (GRID_ROWS - 1)) / GRID_ROWS
        val cellRadius = CornerRadius(3.dp.toPx())

        for (row in 0 until GRID_ROWS) {
            for (column in 0 until GRID_COLUMNS) {
                drawRoundRect(
                    color = cellColor,
                    topLeft = Offset(column * (cellWidth + gap), row * (cellHeight + gap)),
                    size = Size(cellWidth, cellHeight),
                    cornerRadius = cellRadius,
                )
            }
        }

        drawRoundRect(
            color = widgetColor,
            topLeft = Offset.Zero,
            size = Size(
                width = columns * cellWidth + (columns - 1) * gap,
                height = rows * cellHeight + (rows - 1) * gap,
            ),
            cornerRadius = CornerRadius(6.dp.toPx()),
        )
    }
}

@Composable
private fun ManualAddGuideDialog(
    widgetName: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.widget_ok))
            }
        },
        title = { Text(text = stringResource(R.string.widget_pin_manual_title)) },
        text = {
            Text(
                text = stringResource(
                    R.string.widget_pin_manual_message,
                    stringResource(R.string.app_name),
                    widgetName,
                ),
            )
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun WidgetCategoryDetailContentPreview() {
    BaseCodeComposeTheme {
        WidgetCategoryDetailContent(
            uiState = WidgetCategoryDetailUiState(
                category = WidgetCategory.MusicPlayer,
                sizeOptions = WidgetSize.entries.map { WidgetSizeOption(size = it, isAvailable = true) },
            ),
            missingAccess = WidgetAccess.NotificationListener,
            onGrantAccess = {},
            categorySettings = null,
            onBack = {},
            onSizeClick = {},
        )
    }
}
