package com.looper.base.repository

import com.looper.base.api.data.AirQualityResponse
import com.looper.base.api.data.GeocodingResponse
import com.looper.base.api.data.WeatherData
import com.looper.base.api.data.WeatherLocation
import com.looper.base.api.data.WeatherResponse
import retrofit2.Response

interface IWeatherRepository {
    suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        forecastDays: Int = 7,
    ): Result<WeatherResponse>

    suspend fun searchLocation(
        name: String,
        language: String,
    ): Result<GeocodingResponse>

    suspend fun getAirQuality(
        latitude: Double,
        longitude: Double,
    ): Result<AirQualityResponse>

    suspend fun getWeather(
        location: WeatherLocation
    ): WeatherData
}