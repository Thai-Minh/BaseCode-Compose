package com.looper.base.widget.core

import androidx.annotation.StringRes
import com.looper.base.R

/** Categories listed in the widget gallery. Whether one can be pinned comes from [WidgetRegistry]. */
enum class WidgetCategory(@StringRes val titleRes: Int) {
    Battery(R.string.widget_category_battery),
    WorldClock(R.string.widget_category_world_clock),
    MusicPlayer(R.string.widget_category_music_player),
    Schedule(R.string.widget_category_schedule),
    TasksReminders(R.string.widget_category_tasks_reminders),
    ScreenTime(R.string.widget_category_screen_time),
    DailyInformation(R.string.widget_category_daily_information),
    Weather(R.string.widget_category_weather),
    Image(R.string.widget_category_image);

    companion object {
        fun fromKey(key: String): WidgetCategory? = entries.firstOrNull { it.name == key }
    }
}
