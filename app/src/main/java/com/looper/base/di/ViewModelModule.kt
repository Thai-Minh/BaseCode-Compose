package com.looper.base.di

import com.looper.base.iap.ui.MainIAPViewModel
import com.looper.base.screen.crop_image.CropImageViewModel
import com.looper.base.screen.edit_widget.EditWidgetViewModel
import com.looper.base.screen.widget.detail.WidgetCategoryDetailViewModel
import com.looper.base.screen.widget.weather.WeatherLocationViewModel
import com.looper.base.screen.widget.worldclock.WorldClockCitiesViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelModule = module {
    viewModelOf(::MainIAPViewModel)
    viewModelOf(::WidgetCategoryDetailViewModel)
    viewModelOf(::WorldClockCitiesViewModel)
    viewModelOf(::WeatherLocationViewModel)
    viewModelOf(::EditWidgetViewModel)
    viewModelOf(::CropImageViewModel)
}