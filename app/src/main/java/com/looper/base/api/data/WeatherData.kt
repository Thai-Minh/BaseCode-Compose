package com.looper.base.api.data

data class WeatherData(
    val location: WeatherLocation,
    val current: CurrentWeather,
    val hourly: HourlyWeather,
    val daily: DailyWeather,
    val airQuality: AirQuality?,
    val fetchedAtMillis: Long,
)