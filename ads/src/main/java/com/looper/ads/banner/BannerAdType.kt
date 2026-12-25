/**
*Created by: ThaiND
*/

package com.looper.ads.banner

import com.looper.wrapper.banner.BannerAdPlacement
import com.looper.wrapper.banner.BannerSize

/**
 * Banner placements of the app. [adUnitId] is the ad unit name in the Mediation remote config.
 *
 * - [BannerSize.Adaptive]: a full-width banner, e.g. at the bottom of a screen
 *   ([com.looper.ads.banner.ui.BannerHomeAd]).
 * - [BannerSize.Inline]: a banner inside a list ([com.looper.ads.banner.list.BannerAdListType]).
 *   [horizontalPaddingDp] is the horizontal space around it (list content padding + banner
 *   padding, start + end), removed from its width.
 */
enum class BannerAdType(
    override val adUnitId: String,
    override val size: BannerSize = BannerSize.Adaptive,
    override val horizontalPaddingDp: Int = 0,
) : BannerAdPlacement {
    // Example: a full-width banner at the bottom of a screen.
    BannerHome(adUnitId = "app_name_banner_home_id"),

    // Example: an inline banner in a list with 16dp horizontal content padding (16 + 16).
    BannerHomeList(
        adUnitId = "app_name_banner_home_list_id",
        size = BannerSize.Inline,
        horizontalPaddingDp = 32,
    ),
}
