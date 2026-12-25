/**
*Created by: ThaiND
*/

package com.looper.ads.fullscreen.appopen

import com.looper.wrapper.appopen.AppOpenAdPlacement

/**
 * App-open placements of the app. [adUnitId] is the ad unit name in the Mediation remote config.
 *
 * [Resume] is shown when the app comes back to foreground once it is passed as
 * `LooperAdsConfig.appOpenResume` in `MyApplication` (off by default). Screens block it with
 * `LooperAds.setAppOpenAdEnabled(false)` and skip it once with `LooperAds.ignoreNextAppOpenAd()`.
 */
enum class AppOpenAdType(override val adUnitId: String) : AppOpenAdPlacement {
    Resume(adUnitId = "app_name_open_ad_id"),
}
