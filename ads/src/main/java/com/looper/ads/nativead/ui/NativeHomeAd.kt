package com.looper.ads.nativead.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.looper.ads.nativead.NativeAdType
import com.looper.ads.nativead.layout.NativeAdLayouts
import com.looper.ads.ui.component.HorizontalBaseLine
import com.looper.wrapper.nativead.NativeAdSlot

@Composable
fun NativeHomeAd(
    modifier: Modifier,
    onAdLoaded: () -> Unit = {},
    onAdFailed: () -> Unit = {},
    viewAbove: @Composable ColumnScope.() -> Unit = { HorizontalBaseLine() },
    viewBelow: @Composable ColumnScope.() -> Unit = { },
) {
    NativeAdSlot(
        placement = NativeAdType.Home,
        layout = NativeAdLayouts.Collapsible,
        modifier = modifier,
        onAdLoaded = onAdLoaded,
        onAdFailed = onAdFailed,
        viewAbove = viewAbove,
        viewBelow = viewBelow,
    )
}
