package com.looper.base.widget.core

import androidx.annotation.StringRes
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.looper.base.R

/**
 * Widget footprints offered in the widget gallery.
 *
 * Every category registers one receiver per size (see [WidgetRegistry]) because the launcher takes
 * the initial span of a pinned widget from that receiver's `appwidget-provider` XML.
 */
enum class WidgetSize(
    val columns: Int,
    val rows: Int,
    @StringRes val nameRes: Int,
    /**
     * Layout breakpoints for Glance `SizeMode.Responsive`. On Android 12+ the launcher shows the
     * largest breakpoint that fits the widget's real size, so a layout never overflows, even on
     * launchers (e.g. ColorOS) that add their own padding around widgets. The first entry mirrors
     * `minWidth`/`minHeight` of the provider XML.
     */
    val breakpoints: List<DpSize>,
) {
    Small(
        columns = 2,
        rows = 2,
        nameRes = R.string.widget_size_small,
        breakpoints = squares(110, 130, 150, 170, 190),
    ),
    Medium(
        columns = 4,
        rows = 2,
        nameRes = R.string.widget_size_medium,
        breakpoints = withHeights(width = 250, 110, 130, 150, 170),
    ),
    Large(
        columns = 4,
        rows = 4,
        nameRes = R.string.widget_size_large,
        breakpoints = withHeights(width = 250, 250, 280, 310, 340, 370, 400),
    );

    /** Smallest size the widget can have. */
    val minSize: DpSize get() = breakpoints.first()
}

private fun squares(vararg sides: Int): List<DpSize> = sides.map { DpSize(it.dp, it.dp) }

/** Wide widgets: layouts depend on the height, every launcher gives at least [width]. */
private fun withHeights(width: Int, vararg heights: Int): List<DpSize> =
    heights.map { DpSize(width.dp, it.dp) }
