/**
*Created by: ThaiND
*/

package com.looper.ads.banner.list

import com.looper.ads.banner.BannerAdType
import com.looper.wrapper.banner.list.BannerAdListConfig

/**
 * Inline banners inserted in the app's lists. One entry per list, each with its own
 * [BannerAdType] placement of size `BannerSize.Inline`.
 *
 * - Column: `LazyInlineColumn(config = BannerAdListType.HomeList.config) { items(...) }`
 * - Grid: `LazyInlineVerticalGrid(adGridType = BannerAdGridType(BannerAdListType.HomeList.config, items))`
 *
 * See `sample/BannerAdSample.kt` in `ads/src/debug`.
 */
enum class BannerAdListType(val config: BannerAdListConfig) {
    HomeList(
        config = BannerAdListConfig(
            placement = BannerAdType.BannerHomeList,
            originalItemHeightDp = 72,
            startIndex = 2,
        ),
    ),
}
