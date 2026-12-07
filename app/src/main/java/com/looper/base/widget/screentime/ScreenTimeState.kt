package com.looper.base.widget.screentime

import com.looper.base.base.storage.DEFAULT_SCREEN_TIME_GOAL_MINUTES

data class AppUsage(
    val packageName: String,
    val label: String,
    val millis: Long,
)

data class DayUsage(
    /** Local midnight of that day. */
    val dayStartMillis: Long,
    val millis: Long,
    val isToday: Boolean,
)

/** What the Screen Time widgets show. App icons live in [ScreenTimeMonitor.iconFor]. */
data class ScreenTimeState(
    /** Usage access granted in Settings. */
    val hasAccess: Boolean,
    val todayMillis: Long,
    val goalMinutes: Int,
    /** Most used apps today, longest first (max 3). */
    val topApps: List<AppUsage>,
    /** The last 7 days, oldest first, today last. */
    val week: List<DayUsage>,
    val updatedAtMillis: Long,
) {
    val goalMillis: Long get() = goalMinutes * 60_000L

    /** 0f.. (can exceed 1f when over the goal). */
    val goalProgress: Float get() = if (goalMillis > 0) todayMillis.toFloat() / goalMillis else 0f

    companion object {
        val NoAccess = ScreenTimeState(
            hasAccess = false,
            todayMillis = 0L,
            goalMinutes = DEFAULT_SCREEN_TIME_GOAL_MINUTES,
            topApps = emptyList(),
            week = emptyList(),
            updatedAtMillis = 0L,
        )
    }
}
