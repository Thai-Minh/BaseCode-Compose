package com.looper.base.widget.weather

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.looper.base.R
import com.looper.base.api.data.WeatherData
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** WMO weather codes (used by Open-Meteo) grouped into what the widget shows. */
enum class WeatherCondition(@StringRes val labelRes: Int, val dayEmoji: String, val nightEmoji: String) {
    Clear(R.string.weather_clear, "☀️", "🌙"),
    MainlyClear(R.string.weather_mainly_clear, "🌤️", "🌙"),
    PartlyCloudy(R.string.weather_partly_cloudy, "⛅", "☁️"),
    Overcast(R.string.weather_overcast, "☁️", "☁️"),
    Fog(R.string.weather_fog, "🌫️", "🌫️"),
    Drizzle(R.string.weather_drizzle, "🌦️", "🌧️"),
    Rain(R.string.weather_rain, "🌧️", "🌧️"),
    FreezingRain(R.string.weather_freezing_rain, "🌧️", "🌧️"),
    Snow(R.string.weather_snow, "❄️", "❄️"),
    Showers(R.string.weather_showers, "🌦️", "🌧️"),
    Thunderstorm(R.string.weather_thunderstorm, "⛈️", "⛈️");

    fun emoji(isDay: Boolean): String = if (isDay) dayEmoji else nightEmoji

    companion object {
        fun of(code: Int): WeatherCondition = when (code) {
            0 -> Clear
            1 -> MainlyClear
            2 -> PartlyCloudy
            3 -> Overcast
            45, 48 -> Fog
            51, 53, 55, 56, 57 -> Drizzle
            61, 63, 65 -> Rain
            66, 67 -> FreezingRain
            71, 73, 75, 77, 85, 86 -> Snow
            80, 81, 82 -> Showers
            95, 96, 99 -> Thunderstorm
            else -> Overcast
        }
    }
}

/** US AQI categories (EPA). */
enum class AirQualityLevel(@StringRes val labelRes: Int, val color: Color) {
    Good(R.string.aqi_good, Color(0xFF2EB82E)),
    Moderate(R.string.aqi_moderate, Color(0xFFD4A900)),
    SensitiveGroups(R.string.aqi_sensitive, Color(0xFFFF7E00)),
    Unhealthy(R.string.aqi_unhealthy, Color(0xFFE53935)),
    VeryUnhealthy(R.string.aqi_very_unhealthy, Color(0xFF8F3F97)),
    Hazardous(R.string.aqi_hazardous, Color(0xFF7E0023));

    companion object {
        fun of(usAqi: Int): AirQualityLevel = when {
            usAqi <= 50 -> Good
            usAqi <= 100 -> Moderate
            usAqi <= 150 -> SensitiveGroups
            usAqi <= 200 -> Unhealthy
            usAqi <= 300 -> VeryUnhealthy
            else -> Hazardous
        }
    }
}

data class HourForecast(val label: String, val emoji: String, val temperature: Int)

data class DayForecast(val label: String, val emoji: String, val max: Int, val min: Int)

fun temperature(value: Double): String = "${value.roundToInt()}°"

/** "H 31° · L 24°" for today. */
fun highLow(context: Context, data: WeatherData): String {
    val max = data.daily.maxTemperature.firstOrNull() ?: return ""
    val min = data.daily.minTemperature.firstOrNull() ?: return ""
    return context.getString(R.string.weather_high_low, temperature(max), temperature(min))
}

fun condition(context: Context, data: WeatherData): String =
    context.getString(WeatherCondition.of(data.current.weatherCode).labelRes)

fun currentEmoji(data: WeatherData): String =
    WeatherCondition.of(data.current.weatherCode).emoji(isDay = data.current.isDay == 1)

/**
 * The next [count] hours, starting with the current one ("Now"). Times are local to the location
 * (the API is called with timezone=auto), so plain ISO strings can be compared.
 */
fun upcomingHours(context: Context, data: WeatherData, count: Int): List<HourForecast> {
    val hourly = data.hourly
    val currentHour = data.current.time.take(13) // "2026-12-02T11"
    val start = hourly.time.indexOfFirst { it.take(13) >= currentHour }.takeIf { it >= 0 } ?: return emptyList()

    return (start until minOf(start + count, hourly.time.size)).map { index ->
        val time = hourly.time[index]
        HourForecast(
            label = if (index == start) context.getString(R.string.weather_now) else time.substring(11, 16),
            emoji = WeatherCondition.of(hourly.weatherCode[index]).emoji(isDay = isDaytime(data, time)),
            temperature = hourly.temperature[index].roundToInt(),
        )
    }
}

fun upcomingDays(context: Context, data: WeatherData, count: Int, locale: Locale): List<DayForecast> {
    val daily = data.daily
    return daily.time.take(count).mapIndexed { index, date ->
        DayForecast(
            label = if (index == 0) {
                context.getString(R.string.weather_today)
            } else {
                LocalDate.parse(date).dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            },
            emoji = WeatherCondition.of(daily.weatherCode[index]).dayEmoji,
            max = daily.maxTemperature[index].roundToInt(),
            min = daily.minTemperature[index].roundToInt(),
        )
    }
}

/** Between that day's sunrise and sunset ("2026-12-02T06:01" strings, local time). */
private fun isDaytime(data: WeatherData, time: String): Boolean {
    val dayIndex = data.daily.time.indexOf(time.take(10))
    if (dayIndex < 0) return true
    val sunrise = data.daily.sunrise.getOrNull(dayIndex) ?: return true
    val sunset = data.daily.sunset.getOrNull(dayIndex) ?: return true
    return time >= sunrise.take(13) && time < sunset
}