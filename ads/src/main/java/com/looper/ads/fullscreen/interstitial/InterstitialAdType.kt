/**
*Created by: ThaiND
*/

package com.looper.ads.fullscreen.interstitial

import com.looper.wrapper.interstitial.InterstitialAdPlacement

/**
 * Interstitial placements of the app. [adUnitId] is the ad unit name in the Mediation remote config.
 *
 * [allowAutoClose] = true lets the remote auto-close policy (`interstitial_splash_config`) close the
 * ad, for splash / onboarding only.
 *
 * Shown with `LooperAds.showInterstitialAd`, usually through `NavigationUtils.withInterstitialAds`
 * of the app (see `sample/FullScreenAdSample.kt` in `ads/src/debug`).
 */
enum class InterstitialAdType(
    override val adUnitId: String,
    override val allowAutoClose: Boolean = false,
) : InterstitialAdPlacement {
    Splash(
        adUnitId = "app_name_inter_splash_id",
        allowAutoClose = true,
    ),
    InApp(adUnitId = "app_name_inter_id"),
}
