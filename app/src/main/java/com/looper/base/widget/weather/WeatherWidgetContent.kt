package com.looper.base.widget.weather

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.looper.base.R
import com.looper.base.activities.MainActivity
import com.looper.base.api.data.WeatherData
import com.looper.base.widget.core.WidgetSize

private val WidgetCornerRadius = 24.dp

@Composable
internal fun WeatherWidgetContent(widgetSize: WidgetSize, state: WeatherWidgetState?) {
    val size = LocalSize.current.orFallback(widgetSize.minSize)
    val data = state?.data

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
            state == null -> Placeholder(R.string.weather_loading, null)
            state.location == null -> Placeholder(R.string.weather_no_location, R.string.weather_no_location_hint)
            data == null && state.lastRefreshFailed -> Placeholder(R.string.weather_load_failed, R.string.weather_tap_to_retry)
            data == null -> Placeholder(R.string.weather_loading, null)
            widgetSize == WidgetSize.Small -> SmallLayout(data)
            widgetSize == WidgetSize.Medium -> MediumLayout(data)
            else -> LargeLayout(data, size)
        }
    }
}

/** No location yet: open the app to pick one. Otherwise: refresh. */
private fun rootAction(state: WeatherWidgetState?): Action =
    if (state != null && state.location == null) {
        actionStartActivity<MainActivity>()
    } else {
        actionRunCallback<RefreshWeatherAction>()
    }

/** 2x2: place, temperature, condition, high/low. */
@Composable
private fun SmallLayout(data: WeatherData) {
    val context = LocalContext.current
    Column(modifier = GlanceModifier.fillMaxSize().padding(14.dp)) {
        LocationName(data, fontSize = 13.sp)
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = temperature(data.current.temperature),
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 40.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(GlanceModifier.width(6.dp))
            Text(text = currentEmoji(data), style = TextStyle(fontSize = 26.sp))
        }
        Text(
            text = condition(context, data),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        Text(
            text = highLow(context, data),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            maxLines = 1,
        )
    }
}

/** 4x2: current weather + air quality on the left, the next hours on the right. */
@Composable
private fun MediumLayout(data: WeatherData) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            LocationName(data, fontSize = 13.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = temperature(data.current.temperature),
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 34.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(text = currentEmoji(data), style = TextStyle(fontSize = 22.sp))
            }
            Text(
                text = "${condition(context, data)} · ${highLow(context, data)}",
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
                maxLines = 1,
            )
            AirQualityText(data, fontSize = 11.sp)
        }
        Spacer(GlanceModifier.width(8.dp))
        Row(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            upcomingHours(context, data, count = 4).forEach { hour ->
                ForecastCell(top = hour.label, emoji = hour.emoji, bottom = "${hour.temperature}°")
            }
        }
    }
}

/** 4x3: current weather + air quality, the next hours, the coming days. */
@Composable
private fun LargeLayout(data: WeatherData, size: DpSize) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales[0]
    val showDays = size.height >= 220.dp

    Column(modifier = GlanceModifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                LocationName(data, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = temperature(data.current.temperature),
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 40.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.width(6.dp))
                    Text(text = currentEmoji(data), style = TextStyle(fontSize = 26.sp))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = condition(context, data),
                    style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                )
                Text(
                    text = highLow(context, data),
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
                    maxLines = 1,
                )
                AirQualityText(data, fontSize = 12.sp)
            }
        }

        Spacer(GlanceModifier.defaultWeight())

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            upcomingHours(context, data, count = 6).forEach { hour ->
                ForecastCell(top = hour.label, emoji = hour.emoji, bottom = "${hour.temperature}°")
            }
        }
        if (showDays) {
            Spacer(GlanceModifier.defaultWeight())
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                upcomingDays(context, data, count = 6, locale = locale).forEach { day ->
                    ForecastCell(top = day.label, emoji = day.emoji, bottom = "${day.min}° - ${day.max}°")
                }
            }
        }
    }
}

@Composable
private fun LocationName(data: WeatherData, fontSize: TextUnit) {
    Text(
        text = data.location.name,
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = fontSize, fontWeight = FontWeight.Bold),
        maxLines = 1,
    )
}

/** "AQI 42 · Good", coloured by category; nothing when air quality is unavailable. */
@Composable
private fun AirQualityText(data: WeatherData, fontSize: TextUnit) {
    val context = LocalContext.current
    val aqi = data.airQuality?.usAqi ?: return
    val level = AirQualityLevel.of(aqi)
    Text(
        text = context.getString(R.string.aqi_value, aqi, context.getString(level.labelRes)),
        style = TextStyle(
            color = ColorProvider(day = level.color, night = level.color),
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
        ),
        maxLines = 1,
    )
}

/** One column of the hourly/daily strips. Must be called inside a Row (equal widths). */
@Composable
private fun androidx.glance.layout.RowScope.ForecastCell(top: String, emoji: String, bottom: String) {
    Column(
        modifier = GlanceModifier.defaultWeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = top,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp, textAlign = TextAlign.Center),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(text = emoji, style = TextStyle(fontSize = 16.sp, textAlign = TextAlign.Center))
        Spacer(GlanceModifier.height(2.dp))
        Text(
            text = bottom,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun Placeholder(title: Int, hint: Int?) {
    val context: Context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "🌤️", style = TextStyle(fontSize = 26.sp))
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = context.getString(title),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
        if (hint != null) {
            Text(
                text = context.getString(hint),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center),
                maxLines = 2,
            )
        }
    }
}

private fun DpSize.orFallback(fallback: DpSize): DpSize =
    if (width.value > 0f && height.value > 0f) this else fallback
