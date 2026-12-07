package com.looper.base.widget.worldclock

import android.content.Context
import com.looper.base.R
import java.util.TimeZone
import kotlin.math.abs

/**
 * Offsets use java.util.TimeZone, the same tz data TextClock uses, so the labels always match the
 * clocks (including daylight saving time).
 */
object WorldClockFormat {

    private const val MINUS = "−"

    fun offsetMinutes(zoneId: String, nowMillis: Long): Int =
        TimeZone.getTimeZone(zoneId).getOffset(nowMillis) / 60_000

    /** Minutes the city is ahead (+) or behind (−) the device's time zone. */
    fun differenceMinutes(zoneId: String, nowMillis: Long): Int =
        offsetMinutes(zoneId, nowMillis) - TimeZone.getDefault().getOffset(nowMillis) / 60_000

    /** "UTC+7", "UTC+5:30", "UTC−3", "UTC". */
    fun utcOffsetText(context: Context, zoneId: String, nowMillis: Long): String {
        val minutes = offsetMinutes(zoneId, nowMillis)
        if (minutes == 0) return context.getString(R.string.widget_clock_utc, "")
        val sign = if (minutes > 0) "+" else MINUS
        val hours = abs(minutes) / 60
        val rest = abs(minutes) % 60
        val value = if (rest == 0) "$sign$hours" else "$sign$hours:%02d".format(rest)
        return context.getString(R.string.widget_clock_utc, value)
    }

    /** "+2h", "−5h 30m" or "Same time", relative to the device. */
    fun differenceText(context: Context, zoneId: String, nowMillis: Long): String {
        val minutes = differenceMinutes(zoneId, nowMillis)
        if (minutes == 0) return context.getString(R.string.widget_clock_same_time)
        val sign = if (minutes > 0) "+" else MINUS
        val hours = abs(minutes) / 60
        val rest = abs(minutes) % 60
        return when {
            rest == 0 -> context.getString(R.string.widget_clock_diff_hours, sign, hours)
            hours == 0 -> context.getString(R.string.widget_clock_diff_minutes, sign, rest)
            else -> context.getString(R.string.widget_clock_diff_hours_minutes, sign, hours, rest)
        }
    }
}
