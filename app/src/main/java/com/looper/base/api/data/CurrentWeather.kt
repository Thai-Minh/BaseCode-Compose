package com.looper.base.api.data

import com.squareup.moshi.Json

data class CurrentWeather(
    val time: String,

    @Json(name = "temperature_2m")
    val temperature: Double,

    @Json(name = "apparent_temperature")
    val feelsLike: Double,

    @Json(name = "relative_humidity_2m")
    val humidity: Int,

    @Json(name = "is_day")
    val isDay: Int,

    @Json(name = "weather_code")
    val weatherCode: Int,

    @Json(name = "wind_speed_10m")
    val windSpeed: Double,

    @Json(name = "wind_direction_10m")
    val windDirection: Int,

    val precipitation: Double,

    @Json(name = "uv_index")
    val uvIndex: Double,

    @Json(name = "surface_pressure")
    val pressure: Double
)