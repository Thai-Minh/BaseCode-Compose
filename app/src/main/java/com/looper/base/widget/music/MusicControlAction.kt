package com.looper.base.widget.music

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.looper.base.widget.music.MusicMonitor.isPlayingOrBuffering
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Buttons of the music widget. Must keep a public no-arg constructor (created by reflection). */
class MusicControlAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val controller = MusicMonitor.activeController(context)
        val controls = controller?.transportControls

        if (controls != null) {
            when (parameters[CommandKey]) {
                COMMAND_PLAY_PAUSE ->
                    if (controller.playbackState?.isPlayingOrBuffering() == true) controls.pause() else controls.play()
                COMMAND_NEXT -> controls.skipToNext()
                COMMAND_PREVIOUS -> controls.skipToPrevious()
            }
            // Give the player a moment to apply the command; the listener also reports it.
            delay(300.milliseconds)
        }
        MusicWidgetUpdater.refreshNow(context)
    }

    companion object {
        val CommandKey = ActionParameters.Key<String>("music_command")
        const val COMMAND_PLAY_PAUSE = "play_pause"
        const val COMMAND_NEXT = "next"
        const val COMMAND_PREVIOUS = "previous"
        const val COMMAND_REFRESH = "refresh"
    }
}
