/**
*Created by: ThaiND
*/

package com.looper.base.tracking

import com.looper.ads.revenue.AdjustTokens

/** Tokens from the Adjust dashboard of this app. An empty event token skips that event. */
val AppAdjustTokens = AdjustTokens(
    appToken = "", // TODO
    adImpressionEventToken = "", // TODO
    adsInitializedEventToken = "", // TODO
)

/** Adjust event token for a user-initiated subscription purchase (used by IAPTracker). */
const val ADJUST_PURCHASE = "" // TODO
