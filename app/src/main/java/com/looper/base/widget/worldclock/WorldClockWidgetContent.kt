package com.looper.base.widget.worldclock

import android.R.attr.contentDescription
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentSize
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.looper.base.R
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.widget.core.WidgetSize
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

private val WidgetCornerRadius = 24.dp

private const val TIME_12 = "h:mm"
private const val TIME_24 = "HH:mm"
private const val AM_PM_12 = " a"
private const val AM_PM_24 = ""
private const val DAY = "EEE"

@Composable
internal fun WorldClockWidgetContent(widgetSize: WidgetSize, cities: List<WorldCity>, nowMillis: Long) {
    val size = LocalSize.current.orFallback(widgetSize.minSize)
    val analog = widgetSize == WidgetSize.Small && cities.isNotEmpty()

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .let { if (analog) it.background(Color.White) else it.background(GlanceTheme.colors.widgetBackground) }
            .cornerRadius(WidgetCornerRadius)
            .clickable(actionRunCallback<RefreshWorldClockAction>()),
        contentAlignment = Alignment.Center,
    ) {
        when {
            cities.isEmpty() -> NoCities()
            analog -> SmallLayout(city = cities.first(), nowMillis = nowMillis)
            widgetSize == WidgetSize.Medium -> MediumLayout(cities.take(3), nowMillis)
            else -> LargeLayout(cities, size, nowMillis)
        }
    }
}

@Composable
private fun SmallLayout(
    modifier: GlanceModifier = GlanceModifier.fillMaxSize().padding(4.dp),
    city: WorldCity,
    nowMillis: Long
) {
    val context = LocalContext.current
    val time = Calendar.getInstance(TimeZone.getTimeZone(city.zoneId)).apply { timeInMillis = nowMillis }
    val minute = time.get(Calendar.MINUTE)
    val hourAngle = time.get(Calendar.HOUR) * 30f + minute * 0.5f
    val minuteAngle = minute * 6f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.background1),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize().background(Color000000),
        )
//        Image(
//            provider = ImageProvider(clockHands(context, hourAngle, minuteAngle)),
//            contentDescription = null,
//            modifier = GlanceModifier.fillMaxSize(),
//        )
    }
}

// The hand and cap assets are drawn for a dial of this size. clock_bg is exported at twice that
// (300dp) for sharpness, so its own size can't be used to place them. Also the side of the hands
// bitmap: the Image scales it to the widget like the dial.
private val ClockDialDesignSize = 150.dp

// Last hands bitmap, shared by every Responsive size in the same minute: RemoteViews counts one
// bitmap instance only once.
private var lastHands: Triple<Float, Float, Bitmap>? = null

/** Hour hand, minute hand and centre cap at their own size on one square bitmap the size of the dial design. */
@Synchronized
private fun clockHands(context: Context, hourAngle: Float, minuteAngle: Float): Bitmap {
    lastHands?.let { (hour, minute, bitmap) -> if (hour == hourAngle && minute == minuteAngle) return bitmap }

    val side = (ClockDialDesignSize.value * context.resources.displayMetrics.density).roundToInt()
    val bitmap = createBitmap(side, side).applyCanvas {
        translate(side / 2f, side / 2f)
        drawLayer(context, R.drawable.hour_hand, hourAngle, pivotY = 1f)
        drawLayer(context, R.drawable.minute_hand, minuteAngle, pivotY = 1f)
        drawLayer(context, R.drawable.center_cap, angle = 0f, pivotY = 0.5f)
    }
    lastHands = Triple(hourAngle, minuteAngle, bitmap)
    return bitmap
}

/** Draws [res] turned [angle] degrees, with the point at [pivotY] (a fraction of its height, from the top) on the origin. */
private fun Canvas.drawLayer(context: Context, @DrawableRes res: Int, angle: Float, pivotY: Float) {
    val asset = requireNotNull(ContextCompat.getDrawable(context, res))
    withSave {
        rotate(angle)
        translate(-asset.intrinsicWidth / 2f, -asset.intrinsicHeight * pivotY)
        asset.setBounds(0, 0, asset.intrinsicWidth, asset.intrinsicHeight)
        asset.draw(this)
    }
}

@Composable
private fun MediumLayout(cities: List<WorldCity>, nowMillis: Long) {
    val city = cities.first()
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
//        cities.forEachIndexed { index, city ->
//            if (index > 0) Spacer(GlanceModifier.width(8.dp))
//            Column(
//                modifier = GlanceModifier.defaultWeight(),
//                horizontalAlignment = Alignment.CenterHorizontally,
//            ) {
//                CityName(city, fontSize = 13.sp, centered = true)
//                Spacer(GlanceModifier.height(4.dp))
//                TimeRow(city = city, timeSize = 24f, amPmSize = 11f, centered = true)
//                Spacer(GlanceModifier.height(4.dp))
//                DayAndDifference(city, nowMillis, fontSize = 10.sp, showUtc = false, centered = true)
//            }
//        }
        SmallLayout(
            modifier = GlanceModifier.fillMaxSize().defaultWeight().background(Color0D70F3),
            city = city,
            nowMillis = nowMillis
        )

        Column(
            modifier = GlanceModifier.defaultWeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TimeRow(city = city, nowMillis = nowMillis, timeSize = 24f, amPmSize = 11f, centered = true)
            Spacer(GlanceModifier.height(4.dp))
            DayAndDate(city = city, nowMillis =  nowMillis, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DayAndDate(modifier: GlanceModifier = GlanceModifier.fillMaxWidth(), city: WorldCity, nowMillis: Long, fontSize: TextUnit) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val pattern = "EEEE · " + DateFormat.getBestDateTimePattern(locale, "MMMd")
    val text = SimpleDateFormat(pattern, locale)
        .apply { timeZone = TimeZone.getTimeZone(city.zoneId) }
        .format(nowMillis)
        .uppercase(locale)
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
    )
}

@Composable
private fun LargeLayout(cities: List<WorldCity>, size: DpSize, nowMillis: Long) {
    val city = cities.first()

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallLayout(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            city = city,
            nowMillis = nowMillis
        )

        DayAndDate(modifier = GlanceModifier.fillMaxWidth(), city = city, nowMillis =  nowMillis, fontSize = 14.sp)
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
private fun TimeRow(city: WorldCity, nowMillis: Long, timeSize: Float, amPmSize: Float, centered: Boolean) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        ClockText(city.zoneId, nowMillis, TIME_12, TIME_24, sizeSp = timeSize, primary = true)
        ClockText(city.zoneId, nowMillis, AM_PM_12, AM_PM_24, sizeSp = amPmSize, primary = false)
    }
}

/** "Thu · +2h" or "Thu · UTC+9 · +2h", the day in [city]'s time zone. */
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
        ClockText(city.zoneId, nowMillis, DAY, DAY, sizeSp = fontSize.value, primary = false)
        Text(
            text = " · $details",
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = fontSize),
            maxLines = 1,
        )
    }
}

/**
 * [zoneId]'s time at [nowMillis], with [format12] or [format24] following the device's 12/24-hour
 * setting. Unlike TextClock it doesn't tick: the widgets are redrawn every minute for it.
 */
@Composable
private fun ClockText(
    zoneId: String,
    nowMillis: Long,
    format12: String,
    format24: String,
    sizeSp: Float,
    primary: Boolean,
) {
    val context = LocalContext.current
    val pattern = if (DateFormat.is24HourFormat(context)) format24 else format12
    // An empty pattern (no AM/PM in 24-hour time) shows nothing, as TextClock did.
    if (pattern.isEmpty()) return

    val locale = context.resources.configuration.locales[0]
    val text = SimpleDateFormat(pattern, locale)
        .apply { timeZone = TimeZone.getTimeZone(zoneId) }
        .format(nowMillis)
    Text(
        text = text,
        style = TextStyle(
            color = if (primary) GlanceTheme.colors.onSurface else GlanceTheme.colors.onSurfaceVariant,
            fontSize = sizeSp.sp,
            fontWeight = if (primary) FontWeight.Medium else FontWeight.Normal,
        ),
        maxLines = 1,
    )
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
