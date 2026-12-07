package com.looper.base.widget.schedule

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Instances
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.TimeZone

data class CalendarEvent(
    val id: Long,
    val title: String,
    /** Local time. For all-day events: local midnight of the first day. */
    val begin: Long,
    /** Local time, exclusive. For all-day events: local midnight after the last day. */
    val end: Long,
    val allDay: Boolean,
    val location: String?,
    /** Colour of the event or its calendar (ARGB), 0 when unknown. */
    val color: Int,
)

/**
 * Reads events from the system Calendar Provider (Google Calendar, Samsung Calendar, Outlook... all sync
 * into it), so no calendar API or account sign-in is needed. Requires READ_CALENDAR.
 */
object CalendarReader {

    private const val DAY_MS = 24 * 60 * 60 * 1000L

    private val PROJECTION = arrayOf(
        Instances.EVENT_ID,
        Instances.TITLE,
        Instances.BEGIN,
        Instances.END,
        Instances.ALL_DAY,
        Instances.EVENT_LOCATION,
        Instances.DISPLAY_COLOR,
    )

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Event occurrences overlapping [start, end), sorted by start. Instances (not Events) expands
     * recurring events into one row per occurrence.
     */
    fun events(context: Context, start: Long, end: Long): List<CalendarEvent> {
        if (!hasPermission(context)) return emptyList()

        // All-day instances are stored in UTC: widen the query by a day on both sides, then filter.
        val uri = Instances.CONTENT_URI.buildUpon().also { builder ->
            ContentUris.appendId(builder, start - DAY_MS)
            ContentUris.appendId(builder, end + DAY_MS)
        }.build()

        val events = mutableListOf<CalendarEvent>()
        try {
            context.contentResolver.query(
                uri,
                PROJECTION,
                "${Instances.VISIBLE} = 1",
                null,
                "${Instances.BEGIN} ASC",
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val allDay = cursor.getInt(4) == 1
                    val rawBegin = cursor.getLong(2)
                    val rawEnd = cursor.getLong(3)
                    events += CalendarEvent(
                        id = cursor.getLong(0),
                        title = cursor.getString(1)?.takeIf { it.isNotBlank() }.orEmpty(),
                        begin = if (allDay) utcDayToLocalMidnight(rawBegin) else rawBegin,
                        end = if (allDay) utcDayToLocalMidnight(rawEnd) else rawEnd,
                        allDay = allDay,
                        location = cursor.getString(5)?.takeIf { it.isNotBlank() },
                        color = if (cursor.isNull(6)) 0 else cursor.getInt(6),
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission revoked while querying.
            return emptyList()
        }
        return events
            .filter { it.end > start && it.begin < end }
            .sortedWith(compareBy<CalendarEvent> { it.begin }.thenBy { !it.allDay })
    }

    /** 2026-12-02T00:00Z (how all-day events are stored) -> local midnight of 2026-12-02. */
    private fun utcDayToLocalMidnight(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
        return Calendar.getInstance().apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}
