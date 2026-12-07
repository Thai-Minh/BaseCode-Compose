package com.looper.base.widget.music

/** What the music widgets show. The artwork bitmap itself lives in [MusicMonitor.artworkFor]. */
data class MusicState(
    /** Notification access granted (needed to read other apps' media sessions). */
    val hasAccess: Boolean,
    val packageName: String?,
    val appLabel: String?,
    val title: String?,
    val artist: String?,
    val isPlaying: Boolean,
    /** Identifies the current artwork; null when the player provides none. */
    val artworkKey: Int?,
) {
    val hasMedia: Boolean get() = packageName != null

    companion object {
        val NoAccess = MusicState(
            hasAccess = false,
            packageName = null,
            appLabel = null,
            title = null,
            artist = null,
            isPlaying = false,
            artworkKey = null,
        )

        val NothingPlaying = NoAccess.copy(hasAccess = true)
    }
}
