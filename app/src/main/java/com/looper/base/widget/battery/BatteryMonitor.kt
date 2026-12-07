package com.looper.base.widget.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide battery state shown by the battery widgets.
 *
 * Glance widgets collect [info] while their session is alive, so a new value redraws them right away;
 * [BatteryWidgetUpdater] starts a new session for widgets that are idle.
 */
object BatteryMonitor {

    private val _info = MutableStateFlow(BatteryInfo.Unknown)
    val info: StateFlow<BatteryInfo> = _info.asStateFlow()

    private var receiver: BroadcastReceiver? = null

    /**
     * Re-reads the battery. With [force] the snapshot is always published (so the "Updated" time
     * moves); otherwise only when something visible changed. Returns true if a value was published.
     */
    fun refresh(context: Context, force: Boolean = false): Boolean =
        publish(BatteryInfoReader.read(context), force)

    /** Follows ACTION_BATTERY_CHANGED for as long as this process lives. */
    @Synchronized
    fun startListening(context: Context, onVisibleChange: () -> Unit) {
        if (receiver != null) return

        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (publish(BatteryInfoReader.fromIntent(context, intent), force = false)) {
                    onVisibleChange()
                }
            }
        }
        // ACTION_BATTERY_CHANGED is a protected broadcast that only the system can send. It is sticky,
        // so the current state is delivered right after registering.
        ContextCompat.registerReceiver(
            context.applicationContext,
            newReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED,
        )
        receiver = newReceiver
    }

    @Synchronized
    fun stopListening(context: Context) {
        val current = receiver ?: return
        receiver = null
        runCatching { context.applicationContext.unregisterReceiver(current) }
    }

    private fun publish(newInfo: BatteryInfo, force: Boolean): Boolean {
        while (true) {
            val current = _info.value
            if (!force && current.looksSameAs(newInfo)) return false
            if (_info.compareAndSet(current, newInfo)) return true
        }
    }
}
