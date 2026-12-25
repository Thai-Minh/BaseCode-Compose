/**
*Created by: ThaiND
*/

package com.looper.ads.fullscreen.rewarded

import com.looper.wrapper.rewarded.RewardedAdPlacement

/**
 * Rewarded placements of the app. [adUnitId] is the ad unit name in the Mediation remote config.
 *
 * Loaded ahead with `LooperAds.loadRewardedAd`, shown with `LooperAds.showRewardedAd`
 * (see `sample/FullScreenAdSample.kt` in `ads/src/debug`).
 */
enum class RewardedAdType(override val adUnitId: String) : RewardedAdPlacement {
    // Example: watch an ad to unlock a premium feature.
    UnlockFeature(adUnitId = "app_name_rewarded_unlock_id"),
}
