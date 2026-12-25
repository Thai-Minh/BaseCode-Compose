/**
*Created by: ThaiND
*/

package com.looper.base.iap.data

/** Local catalog fallback; prices and trial duration come from Google Play. */
object DefaultSubscriptionConfig {
    val payload: String = """
        {
          "products": [
            {
              "productId": "week_399",
              "entitlementId": "premium",
              "plan": [{
                "basePlanId": "weekly",
                "offer": [
                  {"key": "Weekly399Original", "offerId": null, "kind": "BASE", "tags": []},
                  {"key": "Weekly399Sale", "offerId": "sale-off-week", "kind": "SALE", "tags": ["premium", "sale", "week"]}
                ]
              }]
            },
            {
              "productId": "week_499",
              "entitlementId": "premium",
              "plan": [{
                "basePlanId": "weekly",
                "offer": [
                  {"key": "Weekly499Original", "offerId": null, "kind": "BASE", "tags": []},
                  {"key": "Weekly499Sale", "offerId": "sale-off-week", "kind": "SALE", "tags": ["premium", "sale", "week"]}
                ]
              }]
            },
            {
              "productId": "week_599",
              "entitlementId": "premium",
              "plan": [{
                "basePlanId": "weekly",
                "offer": [
                  {"key": "Weekly599Original", "offerId": null, "kind": "BASE", "tags": []},
                  {"key": "Weekly599Sale", "offerId": "sale-off-week", "kind": "SALE", "tags": ["premium", "sale", "week"]}
                ]
              }]
            },
            {
              "productId": "week_499_trial",
              "entitlementId": "premium",
              "plan": [{
                "basePlanId": "weekly",
                "offer": [
                  {"key": "Weekly499TrialOriginal", "offerId": null, "kind": "BASE", "tags": []},
                  {"key": "Weekly499Trial", "offerId": "trial-3-days", "kind": "TRIAL", "tags": ["premium", "trial", "week"]}
                ]
              }]
            },
            {
              "productId": "month_399",
              "entitlementId": "premium",
              "plan": [{
                "basePlanId": "monthly",
                "offer": [
                  {"key": "Monthly399Original", "offerId": null, "kind": "BASE", "tags": []},
                  {"key": "Monthly399Trial", "offerId": "trial-month", "kind": "TRIAL", "tags": ["premium", "trial", "month"]}
                ]
              }]
            },
            {
              "productId": "month_599",
              "entitlementId": "premium",
              "plan": [{
                "basePlanId": "monthly",
                "offer": [
                  {"key": "Monthly599Original", "offerId": null, "kind": "BASE", "tags": []},
                  {"key": "Monthly599Trial", "offerId": "trial-month", "kind": "TRIAL", "tags": ["premium", "trial", "month"]}
                ]
              }]
            },
            {
              "productId": "month_799",
              "entitlementId": "premium",
              "plan": [{
                "basePlanId": "monthly",
                "offer": [
                  {"key": "Monthly799Original", "offerId": null, "kind": "BASE", "tags": []},
                  {"key": "Monthly799Trial", "offerId": "trial-month", "kind": "TRIAL", "tags": ["premium", "trial", "month"]}
                ]
              }]
            }
          ]
        }
    """.trimIndent()
}
