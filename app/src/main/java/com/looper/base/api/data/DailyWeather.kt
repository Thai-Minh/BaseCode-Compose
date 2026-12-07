package com.looper.base.api.data

import com.squareup.moshi.Json


data class DailyWeather(
    val time: List<String>,

    @Json(name = "weather_code")
    val weatherCode: List<Int>,

    @Json(name = "temperature_2m_max")
    val maxTemperature: List<Double>,

    @Json(name = "temperature_2m_min")
    val minTemperature: List<Double>,

    val sunrise: List<String>,
    val sunset: List<String>,

    @Json(name = "uv_index_max")
    val uvIndexMax: List<Double>,

    @Json(name = "precipitation_probability_max")
    val precipitationProbabilityMax: List<Int>,

    @Json(name = "precipitation_sum")
    val precipitationSum: List<Double>
)