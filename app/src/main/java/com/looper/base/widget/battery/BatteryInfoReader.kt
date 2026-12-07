package com.looper.base.widget.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import kotlin.math.roundToInt

/** Builds [BatteryInfo] from the sticky ACTION_BATTERY_CHANGED intent. Needs no permission. */
object BatteryInfoReader {

    /** BatteryManager.BATTERY_PLUGGED_DOCK, added in API 33. */
    private const val PLUGGED_DOCK = 8

    fun read(context: Context): BatteryInfo {
        val appContext = context.applicationContext
        // A null receiver only returns the current sticky intent; nothing stays registered.
        val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return fromIntent(appContext, intent)
    }

    fun fromIntent(context: Context, intent: Intent?): BatteryInfo {
        val batteryManager = context.getSystemService(BatteryManager::class.java)
        val powerSource = powerSourceOf(intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0)
        val status = statusOf(
            rawStatus = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                ?: BatteryManager.BATTERY_STATUS_UNKNOWN,
            powerSource = powerSource,
        )

        return BatteryInfo(
            level = levelOf(intent, batteryManager),
            status = status,
            powerSource = powerSource,
            health = healthOf(intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)),
            temperatureCelsius = temperatureOf(intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)),
            voltageVolts = voltageOf(intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1),
            chargeTimeRemainingMillis = if (status == BatteryChargeStatus.Charging) {
                chargeTimeRemaining(batteryManager)
            } else {
                null
            },
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    private fun levelOf(intent: Intent?, batteryManager: BatteryManager?): Int {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level >= 0 && scale > 0) return (level * 100f / scale).roundToInt().coerceIn(0, 100)

        return batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
            ?: -1
    }

    private fun powerSourceOf(plugged: Int): BatteryPowerSource = when {
        plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> BatteryPowerSource.Ac
        plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> BatteryPowerSource.Usb
        plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> BatteryPowerSource.Wireless
        plugged and PLUGGED_DOCK != 0 -> BatteryPowerSource.Dock
        else -> BatteryPowerSource.None
    }

    private fun statusOf(rawStatus: Int, powerSource: BatteryPowerSource): BatteryChargeStatus {
        val pluggedIn = powerSource != BatteryPowerSource.None
        return when (rawStatus) {
            // The status can lag behind EXTRA_PLUGGED right after unplugging: trust the plug state.
            BatteryManager.BATTERY_STATUS_CHARGING ->
                if (pluggedIn) BatteryChargeStatus.Charging else BatteryChargeStatus.Discharging
            BatteryManager.BATTERY_STATUS_FULL ->
                if (pluggedIn) BatteryChargeStatus.Full else BatteryChargeStatus.Discharging
            BatteryManager.BATTERY_STATUS_NOT_CHARGING ->
                if (pluggedIn) BatteryChargeStatus.NotCharging else BatteryChargeStatus.Discharging
            BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryChargeStatus.Discharging
            else -> if (pluggedIn) BatteryChargeStatus.Charging else BatteryChargeStatus.Unknown
        }
    }

    private fun healthOf(rawHealth: Int?): BatteryHealth = when (rawHealth) {
        BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.Good
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.Overheat
        BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.Dead
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OverVoltage
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.Failure
        BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.Cold
        else -> BatteryHealth.Unknown
    }

    /** EXTRA_TEMPERATURE is in tenths of a degree Celsius. */
    private fun temperatureOf(rawTenths: Int?): Float? = rawTenths
        ?.takeIf { it != Int.MIN_VALUE }
        ?.let { it / 10f }
        ?.takeIf { it in -40f..120f }

    private fun voltageOf(raw: Int): Float? = when {
        raw > 1_000 -> raw / 1_000f // millivolts, the documented unit
        raw in 1..20 -> raw.toFloat() // a few devices report whole volts
        else -> null
    }

    private fun chargeTimeRemaining(batteryManager: BatteryManager?): Long? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || batteryManager == null) return null
        return batteryManager.computeChargeTimeRemaining().takeIf { it > 0L }
    }
}
