package com.looper.base.widget.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.looper.base.R
import com.looper.base.widget.music.MusicMonitor
import com.looper.base.widget.music.MusicWidgetUpdater
import com.looper.base.widget.screentime.ScreenTimeMonitor
import com.looper.base.widget.screentime.ScreenTimeWidgetUpdater

/** Special access some widgets need. It is granted in system Settings, not via a runtime dialog. */
enum class WidgetAccess(
    @StringRes val titleRes: Int,
    @StringRes val messageRes: Int,
) {
    /** Lets the music widget read other apps' media sessions. */
    NotificationListener(
        titleRes = R.string.widget_access_notification_title,
        messageRes = R.string.widget_access_notification_message,
    ),

    /** Lets the screen time widget read app usage (PACKAGE_USAGE_STATS). */
    UsageStats(
        titleRes = R.string.widget_access_usage_title,
        messageRes = R.string.widget_access_usage_message,
    );

    fun isGranted(context: Context): Boolean = when (this) {
        NotificationListener -> MusicMonitor.hasAccess(context)
        UsageStats -> ScreenTimeMonitor.hasAccess(context)
    }

    /** Called when the user comes back from Settings with the access granted: redraw right away. */
    fun onGranted(context: Context) {
        when (this) {
            NotificationListener -> MusicWidgetUpdater.requestUpdate(context)
            UsageStats -> ScreenTimeWidgetUpdater.refreshAsync(context)
        }
    }

    /** Opens the Settings screen where the user grants this access. */
    fun openSettings(context: Context) {
        when (this) {
            NotificationListener -> {
                // Android 11+ can open our own toggle directly; some OEM builds lack that screen.
                val detail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                        Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        MusicMonitor.listenerComponent(context).flattenToString(),
                    )
                } else {
                    null
                }
                val list = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                if (detail == null || !context.tryStart(detail)) context.tryStart(list)
            }

            UsageStats -> {
                // Many builds open our own toggle when given the package; otherwise show the list.
                val detail = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, "package:${context.packageName}".toUri())
                if (!context.tryStart(detail)) context.tryStart(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        }
    }

    private fun Context.tryStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
