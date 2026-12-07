package com.looper.base.widget.music

import android.content.Intent
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.looper.base.R
import com.looper.base.widget.core.WidgetSize

private val WidgetCornerRadius = 24.dp

@Composable
internal fun MusicWidgetContent(widgetSize: WidgetSize, state: MusicState) {
    val size = LocalSize.current.orFallback(widgetSize.minSize)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(WidgetCornerRadius)
            .clickable(rootAction(state)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !state.hasAccess -> Placeholder(
                title = R.string.widget_music_access_needed,
                hint = R.string.widget_music_access_hint,
            )
            !state.hasMedia -> Placeholder(
                title = R.string.widget_music_nothing_playing,
                hint = R.string.widget_music_nothing_playing_hint,
            )
            else -> when (widgetSize) {
                WidgetSize.Small -> SmallLayout(state, size)
                WidgetSize.Medium -> MediumLayout(state, size)
                WidgetSize.Large -> LargeLayout(state, size)
            }
        }
    }
}

/**
 * - No access: open Notification access settings.
 * - Playing: open the player app.
 * - Nothing playing / unknown app: just re-read the sessions.
 */
@Composable
private fun rootAction(state: MusicState): Action {
    val context = LocalContext.current
    if (!state.hasAccess) {
        return actionStartActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
    val launchIntent = state.packageName?.let { context.packageManager.getLaunchIntentForPackage(it) }
    return if (launchIntent != null) {
        actionStartActivity(launchIntent)
    } else {
        commandAction(MusicControlAction.COMMAND_REFRESH)
    }
}

/** 2x2: artwork + app, title/artist, controls. The artwork row is dropped when the widget is tiny. */
@Composable
private fun SmallLayout(state: MusicState, size: DpSize) {
    val showArtworkRow = size.height >= 130.dp

    Column(modifier = GlanceModifier.fillMaxSize().padding(12.dp)) {
        if (showArtworkRow) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(state, if (size.height >= 150.dp) 48.dp else 36.dp, cornerRadius = 10.dp)
                Spacer(GlanceModifier.width(8.dp))
                AppLabel(state, modifier = GlanceModifier.defaultWeight())
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        TrackTexts(state, titleSize = 13.sp, artistSize = 11.sp, titleLines = 1)
        Spacer(GlanceModifier.height(6.dp))
        Controls(
            state = state,
            playSize = 32.dp,
            sideSize = 28.dp,
            horizontalAlignment = Alignment.CenterHorizontally,
        )
    }
}

/** 4x2: artwork on the left, texts and controls on the right. */
@Composable
private fun MediumLayout(state: MusicState, size: DpSize) {
    val padding = 16.dp
    val artworkSize = (size.height - padding * 2).coerceIn(56.dp, 120.dp)

    Row(
        modifier = GlanceModifier.fillMaxSize().padding(padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(state, artworkSize, cornerRadius = 16.dp)
        Spacer(GlanceModifier.width(14.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            AppLabel(state)
            TrackTexts(state, titleSize = 16.sp, artistSize = 12.sp, titleLines = 1)
            Spacer(GlanceModifier.height(8.dp))
            Controls(
                state = state,
                playSize = 40.dp,
                sideSize = 32.dp,
                horizontalAlignment = Alignment.Start,
            )
        }
    }
}

/** 4x3: big artwork + texts, large controls at the bottom. */
@Composable
private fun LargeLayout(state: MusicState, size: DpSize) {
    val padding = 16.dp
    val controlsHeight = 56.dp
    val artworkSize = (size.height - padding * 2 - controlsHeight - 12.dp).coerceIn(64.dp, 140.dp)

    Column(modifier = GlanceModifier.fillMaxSize().padding(padding)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(state, artworkSize, cornerRadius = 18.dp)
            Spacer(GlanceModifier.width(14.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                AppLabel(state)
                TrackTexts(state, titleSize = 18.sp, artistSize = 13.sp, titleLines = 2)
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Controls(
            state = state,
            playSize = controlsHeight,
            sideSize = 44.dp,
            horizontalAlignment = Alignment.CenterHorizontally,
        )
    }
}

@Composable
private fun Artwork(state: MusicState, size: Dp, cornerRadius: Dp) {
    val bitmap = MusicMonitor.artworkFor(state.artworkKey)
    if (bitmap != null) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.size(size).cornerRadius(cornerRadius),
        )
    } else {
        Box(
            modifier = GlanceModifier
                .size(size)
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(cornerRadius),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_music_note),
                contentDescription = null,
                modifier = GlanceModifier.size(size * 0.45f),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
            )
        }
    }
}

@Composable
private fun AppLabel(state: MusicState, modifier: GlanceModifier = GlanceModifier) {
    val label = state.appLabel ?: return
    Text(
        text = label,
        modifier = modifier,
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
        maxLines = 1,
    )
}

@Composable
private fun TrackTexts(state: MusicState, titleSize: TextUnit, artistSize: TextUnit, titleLines: Int) {
    val context = LocalContext.current
    Text(
        text = state.title ?: context.getString(R.string.widget_music_unknown_title),
        style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = titleSize,
            fontWeight = FontWeight.Bold,
        ),
        maxLines = titleLines,
    )
    state.artist?.let { artist ->
        Text(
            text = artist,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = artistSize),
            maxLines = 1,
        )
    }
}

@Composable
private fun Controls(
    state: MusicState,
    playSize: Dp,
    sideSize: Dp,
    horizontalAlignment: Alignment.Horizontal,
) {
    val context = LocalContext.current
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = horizontalAlignment,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ControlButton(
            icon = R.drawable.ic_widget_skip_previous,
            description = context.getString(R.string.widget_music_previous),
            command = MusicControlAction.COMMAND_PREVIOUS,
            size = sideSize,
        )
        Spacer(GlanceModifier.width(8.dp))
        Box(
            modifier = GlanceModifier
                .size(playSize)
                .background(GlanceTheme.colors.primary)
                .cornerRadius(playSize / 2)
                .clickable(commandAction(MusicControlAction.COMMAND_PLAY_PAUSE)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(
                    if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                ),
                contentDescription = context.getString(
                    if (state.isPlaying) R.string.widget_music_pause else R.string.widget_music_play,
                ),
                modifier = GlanceModifier.size(playSize * 0.5f),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
            )
        }
        Spacer(GlanceModifier.width(8.dp))
        ControlButton(
            icon = R.drawable.ic_widget_skip_next,
            description = context.getString(R.string.widget_music_next),
            command = MusicControlAction.COMMAND_NEXT,
            size = sideSize,
        )
    }
}

@Composable
private fun ControlButton(@DrawableRes icon: Int, description: String, command: String, size: Dp) {
    Box(
        modifier = GlanceModifier
            .size(size)
            .cornerRadius(size / 2)
            .clickable(commandAction(command)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = description,
            modifier = GlanceModifier.size(size * 0.7f),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface),
        )
    }
}

/** "Allow notification access" / "Nothing playing" states. */
@Composable
private fun Placeholder(title: Int, hint: Int) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_music_note),
            contentDescription = null,
            modifier = GlanceModifier.size(28.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
        )
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = context.getString(title),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
        Text(
            text = context.getString(hint),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            ),
            maxLines = 2,
        )
    }
}

private fun commandAction(command: String): Action =
    actionRunCallback<MusicControlAction>(actionParametersOf(MusicControlAction.CommandKey to command))

private fun DpSize.orFallback(fallback: DpSize): DpSize =
    if (width.value > 0f && height.value > 0f) this else fallback
