package com.looper.base.di

import com.looper.base.widget.core.WidgetPinner
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val widgetModule = module {
    single { WidgetPinner(androidContext()) }
}
