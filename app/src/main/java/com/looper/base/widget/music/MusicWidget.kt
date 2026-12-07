package com.looper.base.widget.music

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.looper.base.widget.core.MyAppWidgetReceiver
import com.looper.base.widget.core.WidgetAccess
import com.looper.base.widget.core.WidgetSize
import com.looper.base.widget.core.MyAppWidgetDefinition

/** Music player widget, every size. */
object MusicWidget : MyAppWidgetDefinition() {

    override val receivers = mapOf(
        WidgetSize.Small to MusicWidgetReceiver2x2::class.java,
        WidgetSize.Medium to MusicWidgetReceiver4x2::class.java,
        WidgetSize.Large to MusicWidgetReceiver4x3::class.java,
    )

    override val requiredAccess = WidgetAccess.NotificationListener

    override suspend fun prepare(context: Context) {
        MusicMonitor.refresh(context)
    }

    @Composable
    override fun Content(size: WidgetSize) {
        val state by MusicMonitor.state.collectAsState()
        MusicWidgetContent(widgetSize = size, state = state)
    }

    override fun onEnabled(context: Context) = MusicWidgetUpdater.onWidgetEnabled(context)
}

class MusicWidgetReceiver2x2 : MyAppWidgetReceiver(MusicWidget, WidgetSize.Small)

class MusicWidgetReceiver4x2 : MyAppWidgetReceiver(MusicWidget, WidgetSize.Medium)

class MusicWidgetReceiver4x3 : MyAppWidgetReceiver(MusicWidget, WidgetSize.Large)
