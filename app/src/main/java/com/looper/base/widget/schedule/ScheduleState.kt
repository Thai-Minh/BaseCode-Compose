package com.looper.base.widget.schedule

import android.content.Context
import java.util.Calendar

data class DaySchedule(
    /** Local midnight. */
    val dayStart: Long,
    val eventCount: Int,
    val isToday: Boolean,
)

/** What the Schedule widgets show. */
data class ScheduleState(
    val hasPermission: Boolean,
    /** Ongoing or upcoming timed event (or an all-day event if there's none), within the next 7 days. */
    val nextEvent: CalendarEvent?,
    /** Today's events: all-day first, then by start time. */
    val todayEvents: List<CalendarEvent>,
    /** Today and the next 6 days. */
    val week: List<DaySchedule>,
    val todayStart: Long,
    val nowMillis: Long,
    /** When the widget content changes next (an event starts/ends, or midnight). */
    val nextBoundaryMillis: Long?,
) {
    companion object {
        val NoPermission = ScheduleState(
            hasPermission = false,
            nextEvent = null,
            todayEvents = emptyList(),
            week = emptyList(),
            todayStart = 0L,
            nowMillis = 0L,
            nextBoundaryMillis = null,
        )

        private const val DAYS = 7

        fun compute(context: Context): ScheduleState {
            if (!CalendarReader.hasPermission(context)) return NoPermission

            val now = System.currentTimeMillis()
            val dayStarts = (0..DAYS).map { startOfDay(now, it) }
            val todayStart = dayStarts[0]
            val events = CalendarReader.events(context, todayStart, dayStarts[DAYS])

            val nextEvent = events.filter { !it.allDay && it.end > now }.minByOrNull { it.begin }
                ?: events.firstOrNull { it.allDay && it.end > now }

            val todayEvents = events
                .filter { it.begin < dayStarts[1] && it.end > todayStart }
                .sortedWith(compareBy<CalendarEvent> { !it.allDay }.thenBy { it.begin })

            val week = (0 until DAYS).map { day ->
                DaySchedule(
                    dayStart = dayStarts[day],
                    eventCount = events.count { it.begin < dayStarts[day + 1] && it.end > dayStarts[day] },
                    isToday = day == 0,
                )
            }

            val nextBoundary = (events.filter { !it.allDay }.flatMap { listOf(it.begin, it.end) } + dayStarts[1])
                .filter { it > now }
                .minOrNull()

            return ScheduleState(
                hasPermission = true,
                nextEvent = nextEvent,
                todayEvents = todayEvents,
                week = week,
                todayStart = todayStart,
                nowMillis = now,
                nextBoundaryMillis = nextBoundary,
            )
        }

        private fun startOfDay(nowMillis: Long, daysFromToday: Int): Long =
            Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, daysFromToday)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
    }
}
