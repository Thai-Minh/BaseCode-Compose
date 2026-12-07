package com.looper.base.widget.music

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.scale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Reads the active media session of any player app (Spotify, YouTube Music, Zing MP3, ...).
 *
 * MediaSessionManager.getActiveSessions only works for apps whose NotificationListenerService
 * ([MusicNotificationListener]) is enabled by the user in "Notification access".
 */
object MusicMonitor {

    /** Widgets are at most ~140dp of artwork; this keeps us far below the RemoteViews bitmap cap. */
    private const val ARTWORK_MAX_PX = 240

    private val _state = MutableStateFlow(MusicState.NoAccess)
    val state: StateFlow<MusicState> = _state.asStateFlow()

    @Volatile
    private var artwork: Pair<Int, Bitmap>? = null

    fun listenerComponent(context: Context): ComponentName =
        ComponentName(context, MusicNotificationListener::class.java)

    fun hasAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    /** The downscaled artwork matching [MusicState.artworkKey]. */
    fun artworkFor(key: Int?): Bitmap? = artwork?.takeIf { key != null && it.first == key }?.second

    /** The session to show/control: the one playing, otherwise the most recently active one. */
    fun activeController(context: Context): MediaController? {
        val appContext = context.applicationContext
        if (!hasAccess(appContext)) return null
        val manager = appContext.getSystemService(MediaSessionManager::class.java) ?: return null
        val sessions = try {
            manager.getActiveSessions(listenerComponent(appContext))
        } catch (_: SecurityException) {
            return null
        }
        return sessions.firstOrNull { it.playbackState?.isPlayingOrBuffering() == true }
            ?: sessions.firstOrNull()
    }

    /** Re-reads the active session. Returns true when the visible state changed. */
    @Synchronized
    fun refresh(context: Context): Boolean {
        val appContext = context.applicationContext
        val newState = if (hasAccess(appContext)) {
            stateOf(appContext, activeController(appContext))
        } else {
            MusicState.NoAccess
        }
        if (newState == _state.value) return false
        _state.value = newState
        return true
    }

    private fun stateOf(context: Context, controller: MediaController?): MusicState {
        controller ?: return MusicState.NothingPlaying
        val metadata = controller.metadata
        val title = metadata?.text(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = metadata?.text(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.text(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.text(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val album = metadata?.text(MediaMetadata.METADATA_KEY_ALBUM)

        val source = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        return MusicState(
            hasAccess = true,
            packageName = controller.packageName,
            appLabel = appLabel(context, controller.packageName),
            title = title,
            artist = artist,
            isPlaying = controller.playbackState?.isPlayingOrBuffering() == true,
            // getMetadata() returns new Bitmap objects every call, so key on the track instead.
            artworkKey = source?.let { cacheArtwork(listOf(title, artist, album, it.width, it.height).hashCode(), it) },
        )
    }

    private fun cacheArtwork(key: Int, source: Bitmap): Int {
        if (artwork?.first != key) {
            artwork = key to downscale(source)
        }
        return key
    }

    private fun downscale(source: Bitmap): Bitmap {
        // Hardware bitmaps can't be scaled on the CPU.
        val software = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            source.config == Bitmap.Config.HARDWARE
        ) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }
        val longest = max(software.width, software.height)
        if (longest <= ARTWORK_MAX_PX) return software
        val ratio = ARTWORK_MAX_PX.toFloat() / longest
        return software.scale(
            (software.width * ratio).roundToInt().coerceAtLeast(1),
            (software.height * ratio).roundToInt().coerceAtLeast(1),
        )
    }

    private fun appLabel(context: Context, packageName: String): String? = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun MediaMetadata.text(key: String): String? =
        getText(key)?.toString()?.takeIf { it.isNotBlank() }

    internal fun PlaybackState.isPlayingOrBuffering(): Boolean =
        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
}
