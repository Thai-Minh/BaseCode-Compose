package com.looper.base.widget.schedule

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.looper.base.R
import com.looper.base.activities.MainActivity
import com.looper.base.widget.core.WidgetSize
import java.text.SimpleDateFormat
import java.util.Date
import androidx.glance.appwidget.action.actionStartActivity as actionStartIntent

private val WidgetCornerRadius = 24.dp
private val AgendaRowHeight = 22.dp

@Composable
internal fun ScheduleWidgetContent(widgetSize: WidgetSize, state: ScheduleState) {
    val context = LocalContext.current
    val size = LocalSize.current.orFallback(widgetSize.minSize)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(WidgetCornerRadius)
            .clickable(
                if (state.hasPermission) actionStartIntent(openCalendarIntent(state.nowMillis))
                else actionStartActivity<MainActivity>(),
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !state.hasPermission -> NoPermission(context)
            widgetSize == WidgetSize.Large -> LargeLayout(state, size)
            else -> MediumLayout(state, size)
        }
    }
}

/** 4x2: date on the left; next event and the rest of today on the right. */
@Composable
private fun MediumLayout(state: ScheduleState, size: DpSize) {
    val padding = 14.dp
    val agendaRows = ((size.height - padding * 2 - 46.dp) / AgendaRowHeight).toInt().coerceIn(0, 4)

    Row(modifier = GlanceModifier.fillMaxSize().padding(padding)) {
        DateBlock(state)
        Spacer(GlanceModifier.width(12.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            NextEvent(state, compact = true)
            Spacer(GlanceModifier.height(6.dp))
            Agenda(state, maxRows = agendaRows)
        }
    }
}

/** 4x3: header, next event card, today's agenda, then the week. */
@Composable
private fun LargeLayout(state: ScheduleState, size: DpSize) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val padding = 16.dp
    val fixedHeight = padding * 2 + 40.dp + 66.dp + 50.dp + 16.dp
    val agendaRows = ((size.height - fixedHeight) / AgendaRowHeight).toInt().coerceIn(0, 4)

    Column(modifier = GlanceModifier.fillMaxSize().padding(padding)) {
        Text(
            text = SimpleDateFormat("EEEE, d MMMM", locale).format(Date(state.nowMillis)),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(
            text = context.resources.getQuantityString(
                R.plurals.schedule_events_today,
                state.todayEvents.size,
                state.todayEvents.size,
            ),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(8.dp))
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(12.dp)
                .padding(10.dp),
        ) {
            NextEvent(state, compact = false)
        }
        Spacer(GlanceModifier.height(6.dp))
        Agenda(state, maxRows = agendaRows)
        Spacer(GlanceModifier.defaultWeight())
        WeekStrip(state)
    }
}

/** "WED" / "2" / "Dec". */
@Composable
private fun DateBlock(state: ScheduleState) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val date = Date(state.nowMillis)
    Column(modifier = GlanceModifier.width(64.dp)) {
        Text(
            text = SimpleDateFormat("EEE", locale).format(date).uppercase(locale),
            style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(
            text = SimpleDateFormat("d", locale).format(date),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 34.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(
            text = SimpleDateFormat("MMM", locale).format(date),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

@Composable
private fun NextEvent(state: ScheduleState, compact: Boolean) {
    val context = LocalContext.current
    val event = state.nextEvent
    if (event == null) {
        Text(
            text = context.getString(R.string.schedule_no_upcoming),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
            maxLines = 3,
        )
        return
    }
    val isNow = !event.allDay && event.begin <= state.nowMillis
    Column(modifier = GlanceModifier.fillMaxWidth().clickable(actionStartIntent(openEventIntent(event)))) {
        Text(
            text = context.getString(if (isNow) R.string.schedule_now else R.string.schedule_next),
            style = TextStyle(
                color = ColorProvider(day = eventColor(event), night = eventColor(event)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Text(
            text = event.title.ifEmpty { context.getString(R.string.schedule_untitled) },
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = if (compact) 14.sp else 15.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Text(
            text = listOfNotNull(nextEventTime(context, event, state), event.location).joinToString(" · "),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            maxLines = 1,
        )
    }
}

/** Today's other events (the next event is already shown above). */
@Composable
private fun Agenda(state: ScheduleState, maxRows: Int) {
    val context = LocalContext.current
    if (maxRows <= 0) return
    val rest = state.todayEvents.filter { it.id != state.nextEvent?.id && (it.allDay || it.end > state.nowMillis) }
    if (rest.isEmpty()) {
        if (state.nextEvent != null) {
            Text(
                text = context.getString(R.string.schedule_nothing_else_today),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                maxLines = 1,
            )
        }
        return
    }
    val shown = rest.take(maxRows)
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        shown.forEach { event -> AgendaRow(event, state) }
        if (rest.size > shown.size) {
            Text(
                text = context.getString(R.string.schedule_more_events, rest.size - shown.size),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AgendaRow(event: CalendarEvent, state: ScheduleState) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(AgendaRowHeight)
            .clickable(actionStartIntent(openEventIntent(event))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorBar(eventColor(event), height = 14.dp)
        Spacer(GlanceModifier.width(6.dp))
        Text(
            text = if (event.allDay) {
                context.getString(R.string.schedule_all_day)
            } else {
                timeText(context, maxOf(event.begin, state.todayStart))
            },
            modifier = GlanceModifier.width(52.dp),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            maxLines = 1,
        )
        Text(
            text = event.title.ifEmpty { context.getString(R.string.schedule_untitled) },
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

/** Seven days: weekday, date (today highlighted) and the number of events. */
@Composable
private fun WeekStrip(state: ScheduleState) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val weekday = SimpleDateFormat("EEEEE", locale)
    val dayOfMonth = SimpleDateFormat("d", locale)

    Row(modifier = GlanceModifier.fillMaxWidth()) {
        state.week.forEach { day ->
            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = weekday.format(Date(day.dayStart)),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp, textAlign = TextAlign.Center),
                    maxLines = 1,
                )
                Box(
                    modifier = GlanceModifier
                        .size(24.dp)
                        .cornerRadius(12.dp)
                        .background(if (day.isToday) GlanceTheme.colors.primary else GlanceTheme.colors.widgetBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = dayOfMonth.format(Date(day.dayStart)),
                        style = TextStyle(
                            color = if (day.isToday) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
                Text(
                    text = if (day.eventCount > 0) "•".repeat(day.eventCount.coerceAtMost(3)) else " ",
                    style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 10.sp, textAlign = TextAlign.Center),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ColorBar(color: Color, height: Dp) {
    Box(
        modifier = GlanceModifier
            .width(3.dp)
            .height(height)
            .cornerRadius(2.dp)
            .background(ColorProvider(day = color, night = color)),
    ) {}
}

@Composable
private fun NoPermission(context: Context) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "📅", style = TextStyle(fontSize = 24.sp))
        Text(
            text = context.getString(R.string.schedule_permission_needed),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        Text(
            text = context.getString(R.string.schedule_permission_hint),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center),
        )
    }
}

/** "Now · until 15:00", "14:00 – 15:00", "Thu 14:00", "All day". */
private fun nextEventTime(context: Context, event: CalendarEvent, state: ScheduleState): String {
    val tomorrowStart = state.week.getOrNull(1)?.dayStart ?: Long.MAX_VALUE
    return when {
        event.allDay -> context.getString(R.string.schedule_all_day)
        event.begin <= state.nowMillis -> context.getString(R.string.schedule_until, timeText(context, event.end))
        event.begin < tomorrowStart -> "${timeText(context, event.begin)} – ${timeText(context, event.end)}"
        else -> {
            val locale = context.resources.configuration.locales[0]
            "${SimpleDateFormat("EEE", locale).format(Date(event.begin))} ${timeText(context, event.begin)}"
        }
    }
}

/** Respects the user's 12/24-hour setting. */
private fun timeText(context: Context, millis: Long): String =
    DateFormat.getTimeFormat(context).format(Date(millis))

private val FallbackEventColor = Color(0xFF4285F4)

private fun eventColor(event: CalendarEvent): Color =
    if (event.color != 0) Color(event.color) else FallbackEventColor

private fun openEventIntent(event: CalendarEvent): Intent =
    Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id))
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end)

/** Opens the user's calendar app on today. */
private fun openCalendarIntent(nowMillis: Long): Intent =
    Intent(
        Intent.ACTION_VIEW,
        CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(nowMillis.toString()).build(),
    )

private fun DpSize.orFallback(fallback: DpSize): DpSize =
    if (width.value > 0f && height.value > 0f) this else fallback
