/**
*Created by: ThaiND
*/

package com.looper.ads.nativead.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.looper.ads.nativead.NativeAdType
import com.looper.ads.nativead.layout.NativeAdLayouts
import com.looper.ads.ui.component.HorizontalBaseLine
import com.looper.wrapper.nativead.NativeAdSlot

@Composable
fun NativeIntro1Ad(
    modifier: Modifier,
    onAdLoading: () -> Unit = {},
    onAdLoaded: () -> Unit = {},
    onAdFailed: () -> Unit = {},
    viewAbove: @Composable ColumnScope.() -> Unit = { HorizontalBaseLine() },
    viewBelow: @Composable ColumnScope.() -> Unit = { },
) {
    NativeAdSlot(
        placement = NativeAdType.Intro1,
        layout = NativeAdLayouts.LanguageV1,
        modifier = modifier,
        onAdLoading = onAdLoading,
        onAdLoaded = onAdLoaded,
        onAdFailed = onAdFailed,
        viewAbove = viewAbove,
        viewBelow = viewBelow,
    )
}

@Composable
fun NativeIntro3Ad(
    modifier: Modifier,
    onAdLoading: () -> Unit = {},
    onAdLoaded: () -> Unit = {},
    onAdFailed: () -> Unit = {},
    viewAbove: @Composable ColumnScope.() -> Unit = { HorizontalBaseLine() },
    viewBelow: @Composable ColumnScope.() -> Unit = { },
) {
    NativeAdSlot(
        placement = NativeAdType.Intro3,
        layout = NativeAdLayouts.LanguageV1,
        modifier = modifier,
        onAdLoading = onAdLoading,
        onAdLoaded = onAdLoaded,
        onAdFailed = onAdFailed,
        viewAbove = viewAbove,
        viewBelow = viewBelow,
    )
}

@Composable
fun NativeIntroFullScreenAd(
    modifier: Modifier,
    onAdLoaded: () -> Unit = {},
    onAdFailed: () -> Unit = {},
    viewAbove: @Composable ColumnScope.() -> Unit = { },
    viewBelow: @Composable ColumnScope.() -> Unit = { },
) {
    NativeAdSlot(
        placement = NativeAdType.IntroFullScreen,
        layout = NativeAdLayouts.FullScreen,
        modifier = modifier,
        onAdLoaded = onAdLoaded,
        onAdFailed = onAdFailed,
        viewAbove = viewAbove,
        viewBelow = viewBelow,
    )
}
