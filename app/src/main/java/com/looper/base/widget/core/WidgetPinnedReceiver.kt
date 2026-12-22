package com.looper.base.widget.core

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import com.looper.base.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Receives the launcher's success callback once the user confirms pinning a widget. */
class WidgetPinnedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Toast.makeText(context.applicationContext, R.string.widget_pin_success, Toast.LENGTH_SHORT).show()

        // Pins made with a per-widget configuration: attach it to the widget the launcher just created.
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val definition = intent.getStringExtra(EXTRA_CATEGORY)
            ?.let(WidgetCategory::fromKey)
            ?.let(WidgetRegistry::definitionFor)
        val config = intent.getBundleExtra(EXTRA_CONFIG)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || definition == null || config == null) return

        val appContext = context.applicationContext
        val pending = goAsync()
        scope.launch {
            try {
                definition.onPinned(appContext, appWidgetId, config)
                definition.updateWidget(appContext, appWidgetId)
            } catch (_: Exception) {
                // The widget keeps its default content.
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val EXTRA_CATEGORY = "com.looper.base.widget.extra.CATEGORY"
        private const val EXTRA_CONFIG = "com.looper.base.widget.extra.CONFIG"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun successCallback(
            context: Context,
            category: WidgetCategory,
            config: Bundle?,
        ): PendingIntent {
            val intent = Intent(context, WidgetPinnedReceiver::class.java)
            if (config == null) {
                // Immutable: we don't need the EXTRA_APPWIDGET_ID the launcher would fill in.
                return PendingIntent.getBroadcast(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }

            intent.putExtra(EXTRA_CATEGORY, category.name).putExtra(EXTRA_CONFIG, config)
            // Mutable so the launcher can add EXTRA_APPWIDGET_ID (the intent is explicit, so this is safe).
            // A distinct request code per pin keeps the extras of an earlier, unconfirmed request intact.
            val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            return PendingIntent.getBroadcast(
                context,
                System.currentTimeMillis().toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or mutable,
            )
        }
    }
}
