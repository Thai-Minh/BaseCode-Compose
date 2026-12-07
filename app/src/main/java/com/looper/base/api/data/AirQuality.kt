package com.looper.base.api.data

import com.squareup.moshi.Json

data class AirQuality(
    @Json(name = "us_aqi")
    val usAqi: Int?,

    @Json(name = "european_aqi")
    val europeanAqi: Int?,

    @Json(name = "pm2_5")
    val pm25: Double?,

    @Json(name = "pm10")
    val pm10: Double?
)