/**
*Created by: ThaiND
*/

package com.looper.ads.banner.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.looper.ads.banner.BannerAdType
import com.looper.ads.ui.component.HorizontalBaseLine
import com.looper.wrapper.banner.BannerAdSlot

/**
 * Example: a full-width banner at the bottom of a screen. The shimmer comes from
 * [com.looper.ads.config.BaseAdsUi.createBannerShimmer]; nothing is shown when ads are off.
 */
@Composable
fun BannerHomeAd(
    modifier: Modifier = Modifier,
    onAdLoading: () -> Unit = {},
    onAdLoaded: () -> Unit = {},
    onAdFailed: () -> Unit = {},
    viewAbove: @Composable ColumnScope.() -> Unit = { HorizontalBaseLine() },
    viewBelow: @Composable ColumnScope.() -> Unit = { },
) {
    BannerAdSlot(
        placement = BannerAdType.BannerHome,
        modifier = modifier.fillMaxWidth(),
        onAdLoading = onAdLoading,
        onAdLoaded = onAdLoaded,
        onAdFailed = onAdFailed,
        viewAbove = viewAbove,
        viewBelow = viewBelow,
    )
}
