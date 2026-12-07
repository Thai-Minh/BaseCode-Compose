package com.looper.base.widget.battery

import kotlin.math.roundToInt

enum class BatteryChargeStatus { Charging, Full, NotCharging, Discharging, Unknown }

enum class BatteryPowerSource { None, Ac, Usb, Wireless, Dock }

enum class BatteryHealth { Good, Overheat, Dead, OverVoltage, Failure, Cold, Unknown }

/** Snapshot of the battery state rendered by the battery widgets. */
data class BatteryInfo(
    /** 0..100, or -1 when unknown. */
    val level: Int,
    val status: BatteryChargeStatus,
    val powerSource: BatteryPowerSource,
    val health: BatteryHealth,
    val temperatureCelsius: Float?,
    val voltageVolts: Float?,
    /** Estimated time until full; only while charging, on Android 9+. */
    val chargeTimeRemainingMillis: Long?,
    val updatedAtMillis: Long,
) {
    val isLevelKnown: Boolean get() = level in 0..100

    val isCharging: Boolean get() = status == BatteryChargeStatus.Charging

    /**
     * True when everything that matters on the widget is unchanged. ACTION_BATTERY_CHANGED fires on
     * every small voltage/temperature change, so this keeps us from redrawing identical widgets.
     */
    fun looksSameAs(other: BatteryInfo): Boolean =
        level == other.level &&
            status == other.status &&
            powerSource == other.powerSource &&
            health == other.health &&
            temperatureCelsius?.roundToInt() == other.temperatureCelsius?.roundToInt()

    companion object {
        val Unknown = BatteryInfo(
            level = -1,
            status = BatteryChargeStatus.Unknown,
            powerSource = BatteryPowerSource.None,
            health = BatteryHealth.Unknown,
            temperatureCelsius = null,
            voltageVolts = null,
            chargeTimeRemainingMillis = null,
            updatedAtMillis = 0L,
        )
    }
}
