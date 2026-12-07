package com.looper.base.di

import com.looper.base.BuildConfig
import com.looper.base.api.AirQualityService
import com.looper.base.api.GeocodingService
import com.looper.base.api.WeatherService
import com.looper.base.utils.NetworkManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/** Open-Meteo has one host per API, so there is one Retrofit per base URL. */
private val WEATHER_RETROFIT = named("weather_retrofit")
private val GEOCODING_RETROFIT = named("geocoding_retrofit")
private val AIR_QUALITY_RETROFIT = named("air_quality_retrofit")

val networkModule = module {
    single { NetworkManager(androidContext()) }

    single<Moshi> {
        Moshi.Builder()
            // Reflection-based adapter for Kotlin data classes (non-null fields, default values).
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    single {
        HttpLoggingInterceptor().apply {
            // Full bodies in debug only: forecast responses are large and logs must not leak in release.
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        }
    }

    single {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(get<HttpLoggingInterceptor>())
            .build()
    }

    single(WEATHER_RETROFIT) { buildRetrofit(get(), get(), BuildConfig.WEATHER_BASE_URL) }
    single(GEOCODING_RETROFIT) { buildRetrofit(get(), get(), BuildConfig.GEOCODING_BASE_URL) }
    single(AIR_QUALITY_RETROFIT) { buildRetrofit(get(), get(), BuildConfig.AIR_QUALITY_BASE_URL) }

    single<WeatherService> { get<Retrofit>(WEATHER_RETROFIT).create(WeatherService::class.java) }
    single<GeocodingService> { get<Retrofit>(GEOCODING_RETROFIT).create(GeocodingService::class.java) }
    single<AirQualityService> { get<Retrofit>(AIR_QUALITY_RETROFIT).create(AirQualityService::class.java) }
}

private fun buildRetrofit(client: OkHttpClient, moshi: Moshi, baseUrl: String): Retrofit =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
