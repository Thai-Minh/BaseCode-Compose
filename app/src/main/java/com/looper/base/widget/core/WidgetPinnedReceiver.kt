package com.looper.base.widget.core

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.looper.base.R

/** Receives the launcher's success callback once the user confirms pinning a widget. */
class WidgetPinnedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Toast.makeText(context.applicationContext, R.string.widget_pin_success, Toast.LENGTH_SHORT).show()
    }

    companion object {
        fun successCallback(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, WidgetPinnedReceiver::class.java),
            // Immutable: we don't need the EXTRA_APPWIDGET_ID the launcher would fill in.
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
