/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui.component

import androidx.compose.runtime.Composable
import com.android.billingclient.api.ProductDetails
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.iap.data.ProductDetailItem

internal data class PaywallPeriodInfo(
    val period: String,
    val title: String,
    val autoRenewText: String,
    val firstPeriod: String,
)

@Composable
internal fun paywallPeriodInfo(item: ProductDetailItem): PaywallPeriodInfo {
    return when (val billingPeriod = item.recurringBillingPeriod()) {
        "P1W", "P7D" -> PaywallPeriodInfo(
            period = stringResourceCustom(id = R.string.week),
            title = stringResourceCustom(id = R.string.weekly_premium),
            autoRenewText = stringResourceCustom(id = R.string.auto_renews_weekly),
            firstPeriod = stringResourceCustom(id = R.string.first_week),
        )

        "P1M" -> PaywallPeriodInfo(
            period = stringResourceCustom(id = R.string.month),
            title = stringResourceCustom(id = R.string.monthly_premium),
            autoRenewText = stringResourceCustom(id = R.string.auto_renews_monthly),
            firstPeriod = stringResourceCustom(id = R.string.first_month),
        )

        "P1Y", "P12M" -> PaywallPeriodInfo(
            period = stringResourceCustom(id = R.string.year),
            title = stringResourceCustom(id = R.string.yearly_premium),
            autoRenewText = stringResourceCustom(id = R.string.auto_renews_yearly),
            firstPeriod = stringResourceCustom(id = R.string.first_year),
        )

        else -> {
            val productName = item.productDetails.name.ifBlank { item.productDetails.title }
            val period = billingPeriod ?: productName

            PaywallPeriodInfo(
                period = period,
                title = productName,
                autoRenewText = stringResourceCustom(
                    id = R.string.auto_renews_cancel_anytime,
                    formatArgs = arrayOf(item.priceStr, period),
                ),
                firstPeriod = period,
            )
        }
    }
}

private fun ProductDetailItem.recurringBillingPeriod(): String? {
    val phases = subsOfferDetails?.pricingPhases?.pricingPhaseList.orEmpty()
    val recurringPhase = phases.firstOrNull { phase ->
        phase.recurrenceMode == ProductDetails.RecurrenceMode.INFINITE_RECURRING &&
            phase.billingPeriod.isNotBlank()
    }

    if (recurringPhase != null) {
        return recurringPhase.billingPeriod
    }

    // Mapped prices can differ between SDK versions; never select the initial free trial.
    val recurringPricing = listOfNotNull(pricing, originalPricing).firstOrNull { price ->
        price.recurrenceMode == ProductDetails.RecurrenceMode.INFINITE_RECURRING &&
            !price.billingPeriod.isNullOrBlank()
    }

    if (recurringPricing != null) {
        return recurringPricing.billingPeriod
    }

    val paidPhase = phases.lastOrNull { phase ->
        phase.priceAmountMicros > 0L && phase.billingPeriod.isNotBlank()
    }
    val paidPricing = listOfNotNull(originalPricing, pricing).firstOrNull { price ->
        price.priceAmountMicros > 0L && !price.billingPeriod.isNullOrBlank()
    }

    return paidPhase?.billingPeriod ?: paidPricing?.billingPeriod
}
