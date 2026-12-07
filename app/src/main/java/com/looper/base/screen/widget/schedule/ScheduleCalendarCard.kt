package com.looper.base.screen.widget.schedule

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.looper.base.R
import com.looper.base.widget.schedule.CalendarReader
import com.looper.base.widget.schedule.ScheduleWidgetUpdater

/**
 * Shown on the Schedule detail screen until READ_CALENDAR is granted. It's a runtime permission, so the
 * system dialog is used; once the user picked "Don't allow" twice, only the app settings can grant it.
 */
@Composable
fun ScheduleCalendarCard() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(CalendarReader.hasPermission(context)) }
    var permanentlyDenied by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        val nowGranted = CalendarReader.hasPermission(context)
        if (nowGranted && !granted) ScheduleWidgetUpdater.refreshAsync(context)
        granted = nowGranted
        onPauseOrDispose { }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        granted = isGranted
        if (isGranted) {
            ScheduleWidgetUpdater.refreshAsync(context)
        } else {
            val activity = context as? Activity
            permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_CALENDAR)
        }
    }

    if (granted) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = stringResource(R.string.schedule_access_title), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.schedule_access_message, stringResource(R.string.app_name)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    if (permanentlyDenied) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()),
                        )
                    } else {
                        launcher.launch(Manifest.permission.READ_CALENDAR)
                    }
                },
            ) {
                Text(
                    text = stringResource(
                        if (permanentlyDenied) R.string.schedule_access_settings_button else R.string.schedule_access_button,
                    ),
                )
            }
        }
    }
}
