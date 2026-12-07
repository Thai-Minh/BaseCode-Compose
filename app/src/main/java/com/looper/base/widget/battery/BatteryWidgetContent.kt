package com.looper.base.widget.battery

import android.content.Context
import android.text.format.DateFormat
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.color.ColorProvider
import com.looper.base.R
import com.looper.base.widget.core.WidgetSize
import java.util.Date

private val ChargingColor = Color(0xFF30D158)
private val HealthyColor = Color(0xFF30D158)
private val LowColor = Color(0xFFFF9F0A)
private val CriticalColor = Color(0xFFFF453A)

private val WidgetCornerRadius = 24.dp
private val MinRingSize = 52.dp
private val TileHeight = 40.dp

@Composable
internal fun BatteryWidgetContent(widgetSize: WidgetSize, info: BatteryInfo) {
    val context = LocalContext.current
    val size = LocalSize.current.orFallback(widgetSize.minSize)
    val description = context.getString(
        R.string.widget_battery_content_description,
        info.levelText(context),
        info.statusText(context),
    )

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(WidgetCornerRadius)
            .clickable(actionRunCallback<RefreshBatteryWidgetAction>())
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        when (widgetSize) {
            WidgetSize.Small -> SmallLayout(info, size)
            WidgetSize.Medium -> MediumLayout(info, size)
            WidgetSize.Large -> LargeLayout(info, size)
        }
    }
}

/** 2x2: ring + status. */
@Composable
private fun SmallLayout(info: BatteryInfo, size: DpSize) {
    val context = LocalContext.current
    val padding = 12.dp
    val statusLineHeight = 22.dp
    val ringSize = minOf(size.width - padding * 2, size.height - padding * 2 - statusLineHeight)
        .coerceIn(MinRingSize, 132.dp)

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BatteryRing(info, ringSize)
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = info.statusText(context),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

/** 4x2: ring + status, charging detail, temperature and voltage. */
@Composable
private fun MediumLayout(info: BatteryInfo, size: DpSize) {
    val context = LocalContext.current
    val padding = 16.dp
    val ringSize = (size.height - padding * 2).coerceIn(MinRingSize, 120.dp)

    Row(
        modifier = GlanceModifier.fillMaxSize().padding(padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BatteryRing(info, ringSize)
        Spacer(GlanceModifier.width(16.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            // No footer in 4x2, so the header shows the last update when nothing else is relevant.
            HeaderTexts(info, showUpdatedTime = true)
            Spacer(GlanceModifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Metric(R.drawable.ic_widget_thermostat, info.temperatureText(context))
                Spacer(GlanceModifier.width(12.dp))
                Metric(R.drawable.ic_widget_voltage, info.voltageText(context))
            }
        }
    }
}

/** 4x3: ring + status, then temperature / voltage / health / power source tiles. */
@Composable
private fun LargeLayout(info: BatteryInfo, size: DpSize) {
    val context = LocalContext.current
    val padding = 16.dp
    val tilesHeight = TileHeight * 2 + 8.dp
    // The "Updated" line is the first thing to go when the widget is at its smallest.
    val showFooter = size.height >= 210.dp
    val footerHeight = if (showFooter) 20.dp else 0.dp
    val ringSize = (size.height - padding * 2 - tilesHeight - footerHeight - 12.dp)
        .coerceIn(MinRingSize, 104.dp)

    Column(modifier = GlanceModifier.fillMaxSize().padding(padding)) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BatteryRing(info, ringSize)
            Spacer(GlanceModifier.width(16.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                HeaderTexts(info, showUpdatedTime = !showFooter)
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            StatTile(
                icon = R.drawable.ic_widget_thermostat,
                label = R.string.widget_battery_temperature,
                value = info.temperatureText(context),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(GlanceModifier.width(8.dp))
            StatTile(
                icon = R.drawable.ic_widget_voltage,
                label = R.string.widget_battery_voltage,
                value = info.voltageText(context),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
        Spacer(GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            StatTile(
                icon = R.drawable.ic_widget_heart,
                label = R.string.widget_battery_health,
                value = info.healthText(context),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(GlanceModifier.width(8.dp))
            StatTile(
                icon = R.drawable.ic_widget_power,
                label = R.string.widget_battery_source,
                value = info.powerSourceText(context),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
        if (showFooter) {
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = context.getString(R.string.widget_battery_updated_at, info.updatedTimeText(context)),
                modifier = GlanceModifier.fillMaxWidth(),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 10.sp,
                    textAlign = TextAlign.End,
                ),
                maxLines = 1,
            )
        }
    }
}

/**
 * Level ring with the percentage inside. The ring is a classic RemoteViews layout because Glance can't
 * set a drawable level; it's a vector shape, so it stays sharp at any size and costs no bitmap memory.
 */
@Composable
private fun BatteryRing(info: BatteryInfo, diameter: Dp) {
    val context = LocalContext.current
    val accent = info.accentColor()
    val ring = RemoteViews(context.packageName, R.layout.widget_battery_ring).apply {
        setInt(R.id.widget_battery_ring_progress, "setImageLevel", info.level.coerceIn(0, 100) * 100)
        setInt(R.id.widget_battery_ring_progress, "setColorFilter", accent.toArgb())
    }

    Box(
        modifier = GlanceModifier.size(diameter),
        contentAlignment = Alignment.Center,
    ) {
        AndroidRemoteViews(remoteViews = ring, modifier = GlanceModifier.fillMaxSize())
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (info.isCharging) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_bolt),
                    contentDescription = null,
                    modifier = GlanceModifier.size(diameter * 0.16f),
                    // Same accent in light and dark mode.
                    colorFilter = ColorFilter.tint(ColorProvider(day = accent, night = accent)),
                )
            }
            Text(
                text = info.levelText(context),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = (diameter.value * 0.24f).sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }
}

/** Title, status and an optional detail line (time to full, power source or last update). */
@Composable
private fun HeaderTexts(info: BatteryInfo, showUpdatedTime: Boolean) {
    val context = LocalContext.current
    val detail = info.detailText(context, showUpdatedTime)
    Text(
        text = context.getString(R.string.widget_category_battery),
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
        maxLines = 1,
    )
    Text(
        text = info.statusText(context),
        style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
    )
    if (detail != null) {
        Text(
            text = detail,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            maxLines = 1,
        )
    }
}

@Composable
private fun Metric(@DrawableRes icon: Int, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            modifier = GlanceModifier.size(14.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
        )
        Spacer(GlanceModifier.width(4.dp))
        Text(
            text = value,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun StatTile(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    value: String,
    modifier: GlanceModifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .height(TileHeight)
            .background(GlanceTheme.colors.secondaryContainer)
            .cornerRadius(12.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            modifier = GlanceModifier.size(16.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
        )
        Spacer(GlanceModifier.width(8.dp))
        Column {
            Text(
                text = context.getString(label),
                style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 10.sp),
                maxLines = 1,
            )
            Text(
                text = value,
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

private fun DpSize.orFallback(fallback: DpSize): DpSize =
    if (width.value > 0f && height.value > 0f) this else fallback

private fun BatteryInfo.accentColor(): Color = when {
    isCharging || status == BatteryChargeStatus.Full -> ChargingColor
    !isLevelKnown -> HealthyColor
    level < 20 -> CriticalColor
    level < 40 -> LowColor
    else -> HealthyColor
}

private fun BatteryInfo.levelText(context: Context): String =
    if (isLevelKnown) {
        context.getString(R.string.widget_battery_level, level)
    } else {
        context.getString(R.string.widget_battery_value_unknown)
    }

private fun BatteryInfo.statusText(context: Context): String = context.getString(
    when (status) {
        BatteryChargeStatus.Charging -> R.string.widget_battery_status_charging
        BatteryChargeStatus.Full -> R.string.widget_battery_status_full
        BatteryChargeStatus.NotCharging -> R.string.widget_battery_status_not_charging
        BatteryChargeStatus.Discharging -> R.string.widget_battery_status_discharging
        BatteryChargeStatus.Unknown -> R.string.widget_battery_status_unknown
    },
)

private fun BatteryInfo.detailText(context: Context, showUpdatedTime: Boolean): String? {
    val remaining = chargeTimeRemainingMillis
    return when {
        isCharging && remaining != null -> fullInText(context, remaining)
        powerSource != BatteryPowerSource.None -> powerSourceText(context)
        showUpdatedTime -> context.getString(R.string.widget_battery_updated_at, updatedTimeText(context))
        else -> null
    }
}

private fun fullInText(context: Context, remainingMillis: Long): String {
    val totalMinutes = (remainingMillis / 60_000L).toInt().coerceAtLeast(1)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) {
        context.getString(R.string.widget_battery_full_in_hours, hours, minutes)
    } else {
        context.getString(R.string.widget_battery_full_in_minutes, minutes)
    }
}

private fun BatteryInfo.temperatureText(context: Context): String =
    temperatureCelsius?.let { context.getString(R.string.widget_battery_temperature_value, it) }
        ?: context.getString(R.string.widget_battery_value_unknown)

private fun BatteryInfo.voltageText(context: Context): String {
    val volts = voltageVolts ?: return context.getString(R.string.widget_battery_value_unknown)
    // Some devices (e.g. ColorOS) only report whole volts: don't show made-up decimals.
    return if (volts % 1f == 0f) {
        context.getString(R.string.widget_battery_voltage_value_whole, volts.toInt())
    } else {
        context.getString(R.string.widget_battery_voltage_value, volts)
    }
}

private fun BatteryInfo.healthText(context: Context): String = context.getString(
    when (health) {
        BatteryHealth.Good -> R.string.widget_battery_health_good
        BatteryHealth.Overheat -> R.string.widget_battery_health_overheat
        BatteryHealth.Dead -> R.string.widget_battery_health_dead
        BatteryHealth.OverVoltage -> R.string.widget_battery_health_over_voltage
        BatteryHealth.Failure -> R.string.widget_battery_health_failure
        BatteryHealth.Cold -> R.string.widget_battery_health_cold
        BatteryHealth.Unknown -> R.string.widget_battery_health_unknown
    },
)

private fun BatteryInfo.powerSourceText(context: Context): String = context.getString(
    when (powerSource) {
        BatteryPowerSource.None -> R.string.widget_battery_source_none
        BatteryPowerSource.Ac -> R.string.widget_battery_source_ac
        BatteryPowerSource.Usb -> R.string.widget_battery_source_usb
        BatteryPowerSource.Wireless -> R.string.widget_battery_source_wireless
        BatteryPowerSource.Dock -> R.string.widget_battery_source_dock
    },
)

private fun BatteryInfo.updatedTimeText(context: Context): String =
    if (updatedAtMillis > 0L) {
        DateFormat.getTimeFormat(context).format(Date(updatedAtMillis))
    } else {
        context.getString(R.string.widget_battery_value_unknown)
    }
