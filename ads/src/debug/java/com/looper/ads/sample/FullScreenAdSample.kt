/**
*Created by: ThaiND
*/

package com.looper.ads.sample

import androidx.activity.ComponentActivity
import com.looper.ads.banner.BannerAdType
import com.looper.ads.fullscreen.interstitial.InterstitialAdType
import com.looper.ads.fullscreen.rewarded.RewardedAdType
import com.looper.ads.nativead.NativeAdType
import com.looper.wrapper.LooperAds

/*
 * Sample usage of fullscreen ads and preloading (debug builds only). In Compose, get the Activity
 * with `LocalActivity.current as ComponentActivity`.
 */

/**
 * Starts loading the ads of the next screens, e.g. on splash, so they show at once.
 * Every call is ignored when ads are off.
 */
fun preloadAdsSample() {
    LooperAds.loadInterstitialAd(placement = InterstitialAdType.Splash)
    LooperAds.preloadNative(placement = NativeAdType.Language1)
    LooperAds.preloadBanner(placement = BannerAdType.BannerHome)
    LooperAds.loadRewardedAd(placement = RewardedAdType.UnlockFeature)
}

/**
 * Shows an interstitial (with the loading dialog of `BaseAdsUi`) then continues. [onNext] runs once,
 * whether the ad was shown or not. Navigation should go through `NavigationUtils.safeNavigate`,
 * which does this for you.
 */
fun ComponentActivity.showInterstitialSample(onNext: () -> Unit) {
    LooperAds.loadAndShowInterstitialAd(
        activity = this,
        placement = InterstitialAdType.InApp,
        callback = { _ ->
            onNext()
        },
    )
}

/**
 * Watch an ad to unlock a feature. Returns true when the feature can be opened:
 * - `true` reward earned,
 * - `false` closed before the reward: stay locked,
 * - `null` no ad available (ads off, no fill): do not block the user.
 */
suspend fun ComponentActivity.unlockWithRewardedAdSample(): Boolean {
    val rewardResult = LooperAds.showRewardedAd(
        activity = this,
        placement = RewardedAdType.UnlockFeature,
    )

    return rewardResult != false
}
