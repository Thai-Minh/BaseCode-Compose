/**
*Created by: ThaiND
*/

package com.looper.ads.nativead.layout

import android.app.Activity
import android.content.Context
import android.view.View
import androidx.annotation.LayoutRes
import com.looper.ads.R
import com.looper.wrapper.nativead.NativeAdLayout
import com.zenith.adapter.format.UnifiedNativeAdRender
import com.zenith.adapter.ui.UnifiedNativeAdViewBinder
import com.zenith.template_native.NativeAdTemplatesBinder
import com.zenith.template_native.OrigoNativeAdStyle

/**
 * The look of a native ad: a content layout (res/layout/native_*_item.xml), its shimmer and the
 * Origo style. The wrapper decides when to show the shimmer or the ad, and whether it is collapsible.
 *
 * A new look = a new pair of layouts using the view ids of [buildDefault], added to [NativeAdLayouts].
 */
class OrigoNativeAdLayout(
    @LayoutRes private val contentLayoutId: Int,
    @LayoutRes private val shimmerLayoutId: Int,
) : NativeAdLayout {

    override fun createShimmer(context: Context): View {
        return NativeAdTemplatesBinder.buildShimmer(
            context,
            shimmerLayoutId,
            createOrigoNativeAdStyle(),
        )
    }

    override fun createAdView(
        context: Context,
        nativeAd: UnifiedNativeAdRender,
        enableCollapsible: Boolean,
        goneAllAfterCollapsible: Boolean,
    ): View? {
        if (context is Activity && (context.isDestroyed || context.isFinishing)) {
            return null
        }

        val binder = UnifiedNativeAdViewBinder.Builder(context, contentLayoutId)
            .buildDefault(
                enableCollapsible = enableCollapsible,
                goneAllAfterCollapsible = goneAllAfterCollapsible,
            )

        createOrigoNativeAdStyle().applyTo(binder)

        return nativeAd.render(binder)
    }
}

/** Every native look of the app, used by the slots of `com.looper.ads.nativead.ui` and the lists. */
object NativeAdLayouts {
    val LanguageV1 = OrigoNativeAdLayout(
        contentLayoutId = R.layout.native_language_v1_item,
        shimmerLayoutId = R.layout.native_language_shimmer_v1_item,
    )

    val LanguageV2 = OrigoNativeAdLayout(
        contentLayoutId = R.layout.native_language_v2_item,
        shimmerLayoutId = R.layout.native_language_shimmer_v2_item,
    )

    val FullScreen = OrigoNativeAdLayout(
        contentLayoutId = R.layout.native_full_screen,
        shimmerLayoutId = R.layout.native_full_screen_shimmer,
    )

    val Collapsible = OrigoNativeAdLayout(
        contentLayoutId = R.layout.native_collapsible_template_1,
        shimmerLayoutId = R.layout.native_rcv_shimmer_item,
    )
}

private fun createOrigoNativeAdStyle(): OrigoNativeAdStyle {
    return OrigoNativeAdStyle()
        .setAdvertiserAttributionDrawableRes(R.drawable.ic_ad_top_left)
        .setRootBackgroundColorRes(R.color.color_020202)
        .setHeadlineTextColorRes(R.color.color_FAFAFA)
        .setBodyTextColorRes(R.color.color_EEEEEE)
        .setCallToActionBackgroundDrawableRes(R.drawable.ripple_round_button_gradient)
}

/**
 * @param expandedLayout for a non-collapsible native ad, pass the call-to-action button id.
 */
private fun UnifiedNativeAdViewBinder.Builder.buildDefault(
    enableCollapsible: Boolean = false,
    goneAllAfterCollapsible: Boolean = true,
    buttonCallToAction: Int = R.id.native_call_to_action,
    expandedLayout: Int = R.id.native_call_to_action_expand_layout,
    collapsibleLayout: Int = R.id.native_call_to_action_collapsible_layout,
): UnifiedNativeAdViewBinder {
    return setHeadlineResId(R.id.native_headline)
        .setBodyResId(R.id.native_body)
        .setIconResId(R.id.native_icon)
        .setMediaContentResId(R.id.native_media_container)
        .setCallToActionButtonResId(buttonCallToAction)
        .setMovableCallToActionButtonResId(buttonCallToAction)
        .setExpandedCallToActionContainerResId(expandedLayout)
        .setCollapsedCallToActionContainerResId(collapsibleLayout)
        .setAdvertiserViewResId(R.id.native_sponsored_layout)

        // Views moved or hidden by the collapsible behaviour.
        .setMediaGroupResId(R.id.native_media_group)
        .setNativeIconGroupResId(R.id.native_icon_group)
        .setCollapsibleCtaBtnResId(R.id.collapsible_cta_btn)

        .setEnableCollapsible(enableCollapsible)
        .setGoneAllAfterCollapsible(goneAllAfterCollapsible)
        .setQuickCollapsible(true)
        .setRandomClickCollapsibleTime(3000)
        .setShowHeadlineAdvertiserLogo(false)
        .setCollapsibleActionChancePercent(50)
        .build()
}
