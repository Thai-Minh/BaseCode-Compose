/**
*Created by: ThaiND
*/

package com.looper.ads.revenue

/** Sends ad revenue and ad events to an attribution service. */
interface AdRevenueTracker {

    fun trackAdRevenue(
        valueMicros: Long,
        currencyCode: String,
        metadata: AdRevenueMetadata,
    )

    /** Mediation finished its initialization. */
    fun trackAdsInitialized()
}
