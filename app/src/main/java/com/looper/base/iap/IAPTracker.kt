/**
*Created by: ThaiND
*/

package com.looper.base.iap

import com.adjust.sdk.Adjust
import com.adjust.sdk.AdjustEvent
import com.adjust.sdk.AdjustPlayStoreSubscription
import com.looper.base.tracking.ADJUST_PURCHASE
import com.looper.iap.data.ProductDetailItem
import com.looper.iap.tracking.IapTracker
import com.looper.iap.tracking.IapTrackingEvent
import java.util.concurrent.ConcurrentHashMap

/** Only track a user-initiated purchase with its actual first phase, never a guessed renewal price. */
class IAPTracker(
    private val purchaseEventToken: String = ADJUST_PURCHASE,
) : IapTracker {
    private val selectedItems = ConcurrentHashMap<String, ProductDetailItem>()
    private val trackedTokens = ConcurrentHashMap.newKeySet<String>()

    fun select(item: ProductDetailItem) {
        selectedItems[item.identity.productId] = item
    }

    override suspend fun trackPurchase(event: IapTrackingEvent) {
        val item = selectedItems.remove(event.identity.productId) ?: return
        val phase = item.subsOfferDetails?.pricingPhases?.pricingPhaseList?.firstOrNull() ?: return

        if (!trackedTokens.add(event.purchaseToken)) {
            return
        }

        val subscription = AdjustPlayStoreSubscription(
            phase.priceAmountMicros,
            phase.priceCurrencyCode,
            event.identity.productId,
            event.orderId,
            event.signature,
            event.purchaseToken,
        ).apply {
            purchaseTime = event.purchaseTime
        }
        Adjust.trackPlayStoreSubscription(subscription)

        // Skip until a real Adjust event token is configured. Never submit an empty token.
        if (purchaseEventToken.isBlank()) {
            return
        }

        val adjustEvent = AdjustEvent(purchaseEventToken).apply {
            setRevenue(phase.priceAmountMicros.toDouble() / 1_000_000.0, phase.priceCurrencyCode)
            setOrderId(event.orderId)
        }
        Adjust.trackEvent(adjustEvent)
    }
}
