/**
*Created by: ThaiND
*/

package com.looper.base.iap.data

import com.looper.iap.config.json.IapJsonParser
import com.looper.iap.paywall.PaywallConfig

/** App-owned selling policy, including defaults for missing named paywalls. */
object DefaultPaywallConfig {
    val payload: String = """
        {
          "paywalls": {
            "onboarding": {
              "packages": [
                "Weekly399Sale"
              ],
              "recommendedPackage": "Weekly399Sale",
              "defaultSelectedPackage": "Weekly399Sale",
              "fallbacks": {
                "Weekly399Sale": [
                  "Weekly399Original"
                ]
              }
            },
            "in_app": {
              "packages": [
                "Weekly499Trial"
              ],
              "recommendedPackage": "Weekly499Trial",
              "defaultSelectedPackage": "Weekly499Trial",
              "fallbacks": {
                "Weekly499Trial": [
                  "Weekly499TrialOriginal"
                ]
              }
            },
            "sale_dialog": {
              "packages": [
                "Monthly399Trial"
              ],
              "recommendedPackage": "Monthly399Trial",
              "defaultSelectedPackage": "Monthly399Trial",
              "fallbacks": {
                "Monthly399Trial": [
                  "Monthly399Original"
                ]
              }
            }
          }
        }
    """.trimIndent()

    fun merge(json: String): Map<String, PaywallConfig> {
        val defaults = IapJsonParser.parsePaywalls(paywallsJson = payload).getOrThrow()

        return defaults + IapJsonParser.parsePaywalls(paywallsJson = json).getOrDefault(defaultValue = emptyMap())
    }
}
