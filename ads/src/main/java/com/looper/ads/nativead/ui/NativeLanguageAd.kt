package com.looper.ads.nativead.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.looper.ads.nativead.NativeAdType
import com.looper.ads.nativead.layout.NativeAdLayouts
import com.looper.wrapper.nativead.NativeAdSlot

@Composable
fun NativeLanguage1Ad(
    modifier: Modifier,
    onAdLoading: () -> Unit = {},
    onAdLoaded: () -> Unit = {},
    onAdFailed: () -> Unit = {},
    viewAbove: @Composable ColumnScope.() -> Unit = { },
    viewBelow: @Composable ColumnScope.() -> Unit = { },
) {
    NativeAdSlot(
        placement = NativeAdType.Language1,
        layout = NativeAdLayouts.LanguageV2,
        modifier = modifier,
        onAdLoading = onAdLoading,
        onAdLoaded = onAdLoaded,
        onAdFailed = onAdFailed,
        viewAbove = viewAbove,
        viewBelow = viewBelow,
    )
}

@Composable
fun NativeLanguage2Ad(
    modifier: Modifier,
    onAdLoading: () -> Unit = {},
    onAdLoaded: () -> Unit = {},
    onAdFailed: () -> Unit = {},
    viewAbove: @Composable ColumnScope.() -> Unit = { },
    viewBelow: @Composable ColumnScope.() -> Unit = { },
) {
    NativeAdSlot(
        placement = NativeAdType.Language2,
        layout = NativeAdLayouts.LanguageV1,
        modifier = modifier,
        onAdLoading = onAdLoading,
        onAdLoaded = onAdLoaded,
        onAdFailed = onAdFailed,
        viewAbove = viewAbove,
        viewBelow = viewBelow,
    )
}
