package com.looper.base.api.data

import com.squareup.moshi.Json


data class HourlyWeather(
    val time: List<String>,

    @Json(name = "temperature_2m")
    val temperature: List<Double>,

    @Json(name = "apparent_temperature")
    val feelsLike: List<Double>,

    @Json(name = "precipitation_probability")
    val precipitationProbability: List<Int>,

    @Json(name = "weather_code")
    val weatherCode: List<Int>,

    @Json(name = "wind_speed_10m")
    val windSpeed: List<Double>
)