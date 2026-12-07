package com.looper.base.repository

import android.util.Log
import com.looper.base.api.AirQualityService
import com.looper.base.api.GeocodingService
import com.looper.base.api.WeatherService
import com.looper.base.api.data.AirQualityResponse
import com.looper.base.api.data.GeocodingResponse
import com.looper.base.api.data.WeatherData
import com.looper.base.api.data.WeatherLocation
import com.looper.base.api.data.WeatherResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import retrofit2.Response

class WeatherRepositoryImpl(
    private val weatherService: WeatherService,
    private val geocodingService: GeocodingService,
    private val airQualityService: AirQualityService
): IWeatherRepository {
    override suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        forecastDays: Int
    ): Result<WeatherResponse> {
        return safeApiCall {
            weatherService.getForecast(
                latitude = latitude,
                longitude = longitude,
                forecastDays = forecastDays
            )
        }
    }

    override suspend fun searchLocation(
        name: String,
        language: String
    ): Result<GeocodingResponse> {
        return safeApiCall {
            geocodingService.searchLocation(
                name = name,
                language = language,
            )
        }
    }

    override suspend fun getAirQuality(
        latitude: Double,
        longitude: Double,
    ): Result<AirQualityResponse> {
        return safeApiCall {
            airQualityService.getAirQuality(
                latitude = latitude,
                longitude = longitude,
            )
        }
    }

    /**
     * Forecast and air quality for [location], requested in parallel.
     *
     * The forecast is required: if it fails, the error is thrown. Air quality is optional: if that call
     * fails, [WeatherData.airQuality] is null and the weather is still returned.
     */
    override suspend fun getWeather(location: WeatherLocation): WeatherData = coroutineScope {
        val forecast = async { getForecast(latitude = location.latitude, longitude = location.longitude) }
        val airQuality = async { getAirQuality(latitude = location.latitude, longitude = location.longitude) }

        val weather = forecast.await().getOrThrow()
        WeatherData(
            location = location,
            current = weather.current,
            hourly = weather.hourly,
            daily = weather.daily,
            airQuality = airQuality.await().getOrNull()?.current,
            fetchedAtMillis = System.currentTimeMillis(),
        )
    }

    private suspend fun <T> safeApiCall(
        call: suspend () -> Response<T>
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            val response = call()
            if (response.isSuccessful) {
                response.body()?.let {
                    Result.success(it)
                } ?: Result.failure(Throwable("Empty response body"))
            } else {

                Result.failure(
                    Throwable("API ${response.code()}: ${response.message()}")
                )
            }
        } catch (e: Exception) {
            Log.d("hungdm", e.toString())
            Result.failure(e)
        }
    }
}