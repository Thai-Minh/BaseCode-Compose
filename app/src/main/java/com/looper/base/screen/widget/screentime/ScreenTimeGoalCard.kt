package com.looper.base.screen.widget.screentime

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.base.R
import com.looper.base.base.storage.DEFAULT_SCREEN_TIME_GOAL_MINUTES
import com.looper.base.base.storage.screenTimeGoalMinutes
import com.looper.base.widget.screentime.ScreenTimeWidgetUpdater

/** Goal choices offered, in minutes. */
private val GoalOptionsMinutes = listOf(60, 120, 180, 240, 300, 360)

/** Shown on the Screen Time detail screen: pick the daily goal used by every Screen Time widget. */
@Composable
fun ScreenTimeGoalCard() {
    val context = LocalContext.current
    val goal by screenTimeGoalMinutes.collectAsStateWithLifecycle(DEFAULT_SCREEN_TIME_GOAL_MINUTES)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(R.string.widget_screen_time_goal_title), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = stringResource(R.string.widget_screen_time_goal_hint), style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GoalOptionsMinutes.forEach { minutes ->
                    FilterChip(
                        selected = goal == minutes,
                        onClick = { ScreenTimeWidgetUpdater.setGoalMinutes(context, minutes) },
                        label = { Text(stringResource(R.string.widget_screen_time_hours, minutes / 60)) },
                        // The card is secondaryContainer, the chip's default selected colour: use primary.
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }
    }
}
