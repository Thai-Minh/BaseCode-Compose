/**
*Created by: ThaiND
*/

package com.looper.ads.revenue

import android.app.Application
import com.adjust.sdk.Adjust
import com.adjust.sdk.AdjustAdRevenue
import com.adjust.sdk.AdjustConfig
import com.adjust.sdk.AdjustEvent
import com.adjust.sdk.LogLevel

/** Adjust tokens of the app, from the Adjust dashboard. An empty event token skips that event. */
data class AdjustTokens(
    val appToken: String,
    val adImpressionEventToken: String = "",
    val adsInitializedEventToken: String = "",
)

class AdjustRevenueTracker(
    private val tokens: AdjustTokens,
) : AdRevenueTracker {

    fun initialize(
        application: Application,
        isDebug: Boolean,
    ) {
        val environment = if (isDebug) {
            AdjustConfig.ENVIRONMENT_SANDBOX
        } else {
            AdjustConfig.ENVIRONMENT_PRODUCTION
        }

        val config = AdjustConfig(application, tokens.appToken, environment)
        config.setLogLevel(LogLevel.VERBOSE)

        Adjust.initSdk(config)
    }

    override fun trackAdRevenue(
        valueMicros: Long,
        currencyCode: String,
        metadata: AdRevenueMetadata,
    ) {
        val adRevenue = AdjustAdRevenue(ADMOB_SOURCE)
        adRevenue.setRevenue(revenueInCurrency(valueMicros = valueMicros), currencyCode)

        Adjust.trackAdRevenue(adRevenue)

        trackRevenueEvent(
            eventToken = tokens.adImpressionEventToken,
            valueMicros = valueMicros,
            currencyCode = currencyCode,
        )
    }

    override fun trackAdsInitialized() {
        if (tokens.adsInitializedEventToken.isEmpty()) {
            return
        }

        Adjust.trackEvent(AdjustEvent(tokens.adsInitializedEventToken))
    }

    private fun trackRevenueEvent(
        eventToken: String,
        valueMicros: Long,
        currencyCode: String,
    ) {
        if (eventToken.isEmpty()) {
            return
        }

        val adjustEvent = AdjustEvent(eventToken)
        adjustEvent.setRevenue(revenueInCurrency(valueMicros = valueMicros), currencyCode)

        Adjust.trackEvent(adjustEvent)
    }

    private companion object {
        const val ADMOB_SOURCE = "admob_sdk"
    }
}
