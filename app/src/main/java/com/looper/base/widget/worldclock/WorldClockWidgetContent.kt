package com.looper.base.widget.worldclock

import android.util.TypedValue
import android.view.Gravity
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.looper.base.R
import com.looper.base.widget.core.WidgetSize

private val WidgetCornerRadius = 24.dp
private val LargeRowHeight = 52.dp

// TextClock picks format12Hour or format24Hour from the user's 12/24h setting by itself.
private const val TIME_12 = "h:mm"
private const val TIME_24 = "HH:mm"
private const val AM_PM_12 = " a"
private const val AM_PM_24 = ""
private const val DAY = "EEE"

@Composable
internal fun WorldClockWidgetContent(widgetSize: WidgetSize, cities: List<WorldCity>, nowMillis: Long) {
    val size = LocalSize.current.orFallback(widgetSize.minSize)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(WidgetCornerRadius)
            .clickable(actionRunCallback<RefreshWorldClockAction>()),
        contentAlignment = Alignment.Center,
    ) {
        when {
            cities.isEmpty() -> NoCities()
            widgetSize == WidgetSize.Small -> SmallLayout(cities.first(), size, nowMillis)
            widgetSize == WidgetSize.Medium -> MediumLayout(cities.take(3), nowMillis)
            else -> LargeLayout(cities, size, nowMillis)
        }
    }
}

/** 2x2: one city, big time. */
@Composable
private fun SmallLayout(city: WorldCity, size: DpSize, nowMillis: Long) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CityName(city, fontSize = 14.sp)
        Spacer(GlanceModifier.height(2.dp))
        TimeRow(
            city = city,
            timeSize = if (size.width >= 150.dp) 38f else 32f,
            amPmSize = 13f,
            centered = false,
        )
        Spacer(GlanceModifier.height(4.dp))
        DayAndDifference(city, nowMillis, fontSize = 11.sp, showUtc = false, centered = false)
    }
}

/** 4x2: up to three cities side by side. */
@Composable
private fun MediumLayout(cities: List<WorldCity>, nowMillis: Long) {
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cities.forEachIndexed { index, city ->
            if (index > 0) Spacer(GlanceModifier.width(8.dp))
            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CityName(city, fontSize = 13.sp, centered = true)
                Spacer(GlanceModifier.height(4.dp))
                TimeRow(city = city, timeSize = 24f, amPmSize = 11f, centered = true)
                Spacer(GlanceModifier.height(4.dp))
                DayAndDifference(city, nowMillis, fontSize = 10.sp, showUtc = false, centered = true)
            }
        }
    }
}

/** 4x3: a list of cities with day, UTC offset and difference. */
@Composable
private fun LargeLayout(cities: List<WorldCity>, size: DpSize, nowMillis: Long) {
    val context = LocalContext.current
    val padding = 16.dp
    val headerHeight = 22.dp
    val rowsThatFit = ((size.height - padding * 2 - headerHeight) / LargeRowHeight).toInt()
        .coerceIn(1, WorldClockWidgetUpdater.MAX_CITIES)

    Column(modifier = GlanceModifier.fillMaxSize().padding(padding)) {
        Text(
            text = context.getString(R.string.widget_category_world_clock),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            maxLines = 1,
        )
        cities.take(rowsThatFit).forEach { city ->
            Spacer(GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    CityName(city, fontSize = 15.sp)
                    DayAndDifference(city, nowMillis, fontSize = 11.sp, showUtc = true, centered = false)
                }
                ClockText(city.zoneId, TIME_12, TIME_24, sizeSp = 28f, primary = true, gravity = Gravity.END)
                ClockText(city.zoneId, AM_PM_12, AM_PM_24, sizeSp = 12f, primary = false, gravity = Gravity.END)
            }
        }
        Spacer(GlanceModifier.defaultWeight())
    }
}

@Composable
private fun CityName(city: WorldCity, fontSize: TextUnit, centered: Boolean = false) {
    Text(
        text = city.name,
        modifier = if (centered) GlanceModifier.fillMaxWidth() else GlanceModifier,
        style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        ),
        maxLines = 1,
    )
}

@Composable
private fun TimeRow(city: WorldCity, timeSize: Float, amPmSize: Float, centered: Boolean) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        ClockText(city.zoneId, TIME_12, TIME_24, sizeSp = timeSize, primary = true)
        ClockText(city.zoneId, AM_PM_12, AM_PM_24, sizeSp = amPmSize, primary = false)
    }
}

/** "Thu · +2h" (the day ticks with the city's clock) or "Thu · UTC+9 · +2h". */
@Composable
private fun DayAndDifference(
    city: WorldCity,
    nowMillis: Long,
    fontSize: TextUnit,
    showUtc: Boolean,
    centered: Boolean,
) {
    val context = LocalContext.current
    val difference = WorldClockFormat.differenceText(context, city.zoneId, nowMillis)
    val details = if (showUtc) {
        "${WorldClockFormat.utcOffsetText(context, city.zoneId, nowMillis)} · $difference"
    } else {
        difference
    }
    Row(
        modifier = if (centered) GlanceModifier.fillMaxWidth() else GlanceModifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ClockText(city.zoneId, DAY, DAY, sizeSp = fontSize.value, primary = false)
        Text(
            text = " · $details",
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = fontSize),
            maxLines = 1,
        )
    }
}

/** A TextClock showing [zoneId]'s time; it keeps ticking without any widget update. */
@Composable
private fun ClockText(
    zoneId: String,
    format12: String,
    format24: String,
    sizeSp: Float,
    primary: Boolean,
    gravity: Int = Gravity.START,
) {
    val context = LocalContext.current
    @LayoutRes val layout = if (primary) R.layout.widget_clock_text_primary else R.layout.widget_clock_text_secondary
    val views = RemoteViews(context.packageName, layout).apply {
        setString(R.id.widget_clock_text, "setTimeZone", zoneId)
        setCharSequence(R.id.widget_clock_text, "setFormat12Hour", format12)
        setCharSequence(R.id.widget_clock_text, "setFormat24Hour", format24)
        setTextViewTextSize(R.id.widget_clock_text, TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setInt(R.id.widget_clock_text, "setGravity", gravity or Gravity.CENTER_VERTICAL)
    }
    AndroidRemoteViews(remoteViews = views)
}

@Composable
private fun NoCities() {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_clock_no_cities),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        Text(
            text = context.getString(R.string.widget_clock_no_cities_hint),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

private fun DpSize.orFallback(fallback: DpSize): DpSize =
    if (width.value > 0f && height.value > 0f) this else fallback
