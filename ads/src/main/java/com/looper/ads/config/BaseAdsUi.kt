/**
*Created by: ThaiND
*/

package com.looper.ads.config

import android.content.Context
import android.view.View
import androidx.fragment.app.DialogFragment
import com.looper.ads.R
import com.looper.ads.ui.dialog.SponsorLoadingDialog
import com.looper.wrapper.LooperAdsUi
import com.looper.wrapper.banner.BannerAdPlacement
import com.looper.wrapper.banner.BannerSize
import kotlinx.coroutines.flow.StateFlow

/**
 * The app's own ad UI. Every ad logic lives in the wrapper (LooperAds).
 *
 * @param languageCode the app's current language, owned by the app; the ad dialogs only read it.
 */
class BaseAdsUi(
    private val languageCode: StateFlow<String>,
) : LooperAdsUi {

    override fun createBannerShimmer(context: Context, placement: BannerAdPlacement): View {
        val layoutId = when (placement.size) {
            BannerSize.Adaptive -> R.layout.adaptive_banner_shimmer
            BannerSize.Inline -> R.layout.inline_adaptive_banner_shimmer
        }

        return View.inflate(context, layoutId, null)
    }

    override fun createFullScreenLoadingDialog(): DialogFragment {
        return SponsorLoadingDialog.newInstance(languageCode = languageCode.value)
    }
}
