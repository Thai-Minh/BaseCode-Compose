package com.looper.base.widget.screentime

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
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
import com.looper.base.widget.core.WidgetSize
import java.text.SimpleDateFormat
import java.util.Date

private val UnderGoalColor = Color(0xFF30D158)
private val NearGoalColor = Color(0xFFFF9F0A)
private val OverGoalColor = Color(0xFFFF453A)

private val WidgetCornerRadius = 24.dp
private val MinRingSize = 52.dp

@Composable
internal fun ScreenTimeWidgetContent(widgetSize: WidgetSize, state: ScreenTimeState) {
    val size = LocalSize.current.orFallback(widgetSize.minSize)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(WidgetCornerRadius)
            .clickable(rootAction(state)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !state.hasAccess -> AccessNeeded()
            widgetSize == WidgetSize.Small -> SmallLayout(state, size)
            widgetSize == WidgetSize.Medium -> MediumLayout(state, size)
            else -> LargeLayout(state, size)
        }
    }
}

/** Without access, open the Usage access settings; otherwise refresh. */
private fun rootAction(state: ScreenTimeState): Action =
    if (state.hasAccess) {
        actionRunCallback<RefreshScreenTimeAction>()
    } else {
        actionStartActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

/** 2x2: goal ring with today's total. */
@Composable
private fun SmallLayout(state: ScreenTimeState, size: DpSize) {
    val context = LocalContext.current
    val padding = 12.dp
    val ringSize = minOf(size.width - padding * 2, size.height - padding * 2 - 22.dp).coerceIn(MinRingSize, 132.dp)

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GoalRing(state, ringSize)
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = goalText(context, state),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

/** 4x2: goal ring, total, and the three most used apps. */
@Composable
private fun MediumLayout(state: ScreenTimeState, size: DpSize) {
    val padding = 16.dp
    val ringSize = (size.height - padding * 2).coerceIn(MinRingSize, 110.dp)

    Row(
        modifier = GlanceModifier.fillMaxSize().padding(padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GoalRing(state, ringSize)
        Spacer(GlanceModifier.width(16.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Header(state)
            Spacer(GlanceModifier.height(8.dp))
            TopApps(state, iconSize = 22.dp, compact = true)
        }
    }
}

/** 4x3: ring + totals, weekly chart, most used apps. */
@Composable
private fun LargeLayout(state: ScreenTimeState, size: DpSize) {
    val padding = 16.dp
    val headerHeight = 64.dp
    val showApps = size.height >= 220.dp
    val appsHeight = if (showApps) 24.dp + 12.dp else 0.dp
    val dayLabelsHeight = 16.dp
    // The chart takes whatever height the header and the app row leave.
    val chartHeight = (size.height - padding * 2 - headerHeight - appsHeight - dayLabelsHeight - 12.dp)
        .coerceIn(40.dp, 110.dp)

    Column(modifier = GlanceModifier.fillMaxSize().padding(padding)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GoalRing(state, 64.dp)
            Spacer(GlanceModifier.width(14.dp))
            Column(modifier = GlanceModifier.defaultWeight()) { Header(state) }
        }
        Spacer(GlanceModifier.defaultWeight())
        WeekChart(state, chartHeight)
        if (showApps) {
            Spacer(GlanceModifier.defaultWeight())
            TopApps(state, iconSize = 24.dp, compact = true)
        }
    }
}

/** Goal progress ring (reuses the battery ring drawable) with today's total inside. */
@Composable
private fun GoalRing(state: ScreenTimeState, diameter: Dp) {
    val context = LocalContext.current
    val accent = goalColor(state.goalProgress)
    val ring = RemoteViews(context.packageName, R.layout.widget_battery_ring).apply {
        val level = (state.goalProgress.coerceIn(0f, 1f) * 10_000).toInt()
        setInt(R.id.widget_battery_ring_progress, "setImageLevel", level)
        setInt(R.id.widget_battery_ring_progress, "setColorFilter", accent.toArgb())
    }
    Box(modifier = GlanceModifier.size(diameter), contentAlignment = Alignment.Center) {
        AndroidRemoteViews(remoteViews = ring, modifier = GlanceModifier.fillMaxSize())
        Text(
            text = durationText(context, state.todayMillis),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = (diameter.value * 0.19f).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

/** "Screen time", today's total, goal line. */
@Composable
private fun Header(state: ScreenTimeState) {
    val context = LocalContext.current
    Text(
        text = context.getString(R.string.widget_category_screen_time),
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
        maxLines = 1,
    )
    Text(
        text = durationText(context, state.todayMillis),
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold),
        maxLines = 1,
    )
    Text(
        text = goalText(context, state),
        style = TextStyle(
            color = ColorProvider(day = goalColor(state.goalProgress), night = goalColor(state.goalProgress)),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        ),
        maxLines = 1,
    )
}

@Composable
private fun TopApps(state: ScreenTimeState, iconSize: Dp, compact: Boolean) {
    val context = LocalContext.current
    if (state.topApps.isEmpty()) {
        Text(
            text = context.getString(R.string.widget_screen_time_no_usage),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            maxLines = 1,
        )
        return
    }
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.topApps.forEach { app ->
            Row(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(app, iconSize)
                Spacer(GlanceModifier.width(4.dp))
                Text(
                    text = durationText(context, app.millis),
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = if (compact) 11.sp else 13.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AppIcon(app: AppUsage, size: Dp) {
    val icon = ScreenTimeMonitor.iconFor(app.packageName)
    if (icon != null) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = app.label,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(size),
        )
    } else {
        Box(
            modifier = GlanceModifier.size(size).background(GlanceTheme.colors.secondaryContainer).cornerRadius(size / 2),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = app.label.take(1),
                style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 11.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

/** Seven bars drawn with plain boxes (no bitmap); today's bar uses the primary colour. */
@Composable
private fun WeekChart(state: ScreenTimeState, chartHeight: Dp) {
    val context = LocalContext.current
    val maxMillis = (state.week.maxOfOrNull { it.millis } ?: 0L).coerceAtLeast(state.goalMillis).coerceAtLeast(1L)
    // Narrow weekday ("M", "T2"...) in the widget's own locale.
    val dayFormat = SimpleDateFormat("EEEEE", context.resources.configuration.locales[0])

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
    ) {
        state.week.forEach { day ->
            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = GlanceModifier.height(chartHeight).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    val barHeight = chartHeight * (day.millis.toFloat() / maxMillis).coerceIn(0.04f, 1f)
                    Box(
                        modifier = GlanceModifier
                            .width(14.dp)
                            .height(barHeight)
                            .cornerRadius(4.dp)
                            .background(
                                if (day.isToday) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer,
                            ),
                    ) {}
                }
                Spacer(GlanceModifier.height(3.dp))
                Text(
                    text = dayFormat.format(Date(day.dayStartMillis)),
                    style = TextStyle(
                        color = if (day.isToday) GlanceTheme.colors.onSurface else GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
    if (state.week.isEmpty()) {
        Text(
            text = context.getString(R.string.widget_screen_time_no_usage),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
        )
    }
}

@Composable
private fun AccessNeeded() {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_screen_time_access_needed),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
        Text(
            text = context.getString(R.string.widget_screen_time_access_hint),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
    }
}

private fun goalColor(progress: Float): Color = when {
    progress >= 1f -> OverGoalColor
    progress >= 0.75f -> NearGoalColor
    else -> UnderGoalColor
}

/** "of 3h goal" while under the goal, "45m over goal" past it. */
private fun goalText(context: Context, state: ScreenTimeState): String {
    val overMillis = state.todayMillis - state.goalMillis
    return if (overMillis > 0) {
        context.getString(R.string.widget_screen_time_over_goal, durationText(context, overMillis))
    } else {
        context.getString(R.string.widget_screen_time_of_goal, durationText(context, state.goalMillis))
    }
}

/** "2h 15m", "3h", "45m", "<1m". */
internal fun durationText(context: Context, millis: Long): String {
    val totalMinutes = millis / 60_000L
    val hours = (totalMinutes / 60).toInt()
    val minutes = (totalMinutes % 60).toInt()
    return when {
        totalMinutes < 1 -> context.getString(R.string.widget_screen_time_less_than_minute)
        hours == 0 -> context.getString(R.string.widget_screen_time_minutes, minutes)
        minutes == 0 -> context.getString(R.string.widget_screen_time_hours, hours)
        else -> context.getString(R.string.widget_screen_time_hours_minutes, hours, minutes)
    }
}

private fun DpSize.orFallback(fallback: DpSize): DpSize =
    if (width.value > 0f && height.value > 0f) this else fallback
