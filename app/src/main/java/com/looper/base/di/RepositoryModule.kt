package com.looper.base.di

import com.looper.base.repository.IWeatherRepository
import com.looper.base.repository.WeatherRepositoryImpl
import org.koin.dsl.module

val repositoryModule = module {
    single<IWeatherRepository> { WeatherRepositoryImpl(get(), get(), get()) }
}
