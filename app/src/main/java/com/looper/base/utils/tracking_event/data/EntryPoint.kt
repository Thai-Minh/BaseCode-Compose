/**
*Created by: ThaiND
*/

package com.looper.base.utils.tracking_event.data

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

/** Where the paywall was opened from; sent as `entry_point` in the paywall events. */
@Keep
@Serializable
enum class EntryPoint {
    FirstOpen,
    OpenApp,
    WallpaperTab,
    HomeNavigation,
    ControlTab,
    BottomNav,
    Preview,
    LockPreview,
    PermissionScreen,
    BannerUpgrade,
    BottomSheetRewardAd,
    RewardedAdLimit,
    WidgetTab
}
