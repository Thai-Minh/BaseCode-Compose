/**
*Created by: ThaiND
*/

package com.looper.ads.nativead

import com.looper.wrapper.nativead.NativeAdPlacement

/**
 * Native placements of the app. [adUnitId] is the ad unit name in the Mediation remote config.
 *
 * - One entry per place an ad is shown: two screens never share a placement, they would share
 *   the cached ad.
 * - [removable] = false keeps the loaded ad after its slot leaves the screen (e.g. onboarding pages
 *   the user swipes back to).
 * - [goneAllAfterCollapsible] = false keeps the ad visible after a collapsible layout collapses.
 *
 * Shown with a composable of `com.looper.ads.nativead.ui` or inside a list with
 * [com.looper.ads.nativead.list.NativeAdListType].
 */
enum class NativeAdType(
    override val adUnitId: String,
    override val removable: Boolean = true,
    override val goneAllAfterCollapsible: Boolean = true,
) : NativeAdPlacement {
    Language1(adUnitId = "app_name_native_language_1id"),
    Language2(adUnitId = "app_name_native_language_2id"),
    Intro1(adUnitId = "app_name_native_intro_1_id"),
    Intro3(adUnitId = "app_name_native_intro_3_id"),
    IntroFullScreen(adUnitId = "app_name_full_native_intro_1_id"),
    Home(
        adUnitId = "app_name_native_collap_home_id",
        goneAllAfterCollapsible = false,
    ),

    // Example: native ads inserted in a list, see NativeAdListType.HomeList.
    HomeList(adUnitId = "app_name_native_home_list_id"),
}
