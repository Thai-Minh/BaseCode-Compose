/**
 *Created by: ThaiND
 */

package com.looper.base.iap

import android.app.Activity
import android.content.Context
import android.util.Log
import com.looper.base.iap.data.DefaultPaywallConfig
import com.looper.base.iap.data.IapActionResult
import com.looper.base.iap.data.IapReadiness
import com.looper.base.iap.data.IapSessionState
import com.looper.iap.manager.BillingManagerImpl
import com.looper.iap.manager.OrigoIapSdk
import com.looper.iap.manager.observePaywall
import com.looper.iap.paywall.PaywallConfig
import com.looper.iap.paywall.PaywallState
import com.looper.base.utils.firebase.FRRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.looper.iap.data.BillingState
import com.looper.iap.data.IapConfig
import com.looper.iap.data.ProductDetailItem
import com.looper.iap.data.PurchaseResult
import com.looper.iap.data.PurchaseStatus
import com.looper.iap.data.StartIAPType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** Stable, synchronous facade; only this application-owned object can create or access the SDK. */
class IAPOwner(
    context: Context,
    private val scope: CoroutineScope,
    private val catalogLoader: SessionCatalogLoader,
) {
    private val applicationContext = context.applicationContext
    private val reconciliationMutex = Mutex()
    private val tracker = IAPTracker()
    private var manager: BillingManagerImpl? = null
    private var initialization: Job? = null
    private val paywallSessions = MutableStateFlow<PaywallSession?>(value = null)

    private data class PaywallSession(
        val manager: BillingManagerImpl,
        val catalog: com.looper.iap.data.IapCatalog,
        val configurations: Map<String, PaywallConfig>,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observePaywall(id: String): Flow<PaywallState<ProductDetailItem>> =
        paywallSessions.flatMapLatest { session ->
            session?.manager?.observePaywall(
                id = id,
                catalog = session.catalog,
                configurations = session.configurations,
            )
                ?: flowOf(value = PaywallState.Loading)
        }

    val state: StateFlow<IapSessionState>
        field = MutableStateFlow(value = IapSessionState())

    val isPremium: StateFlow<Boolean>
        field = MutableStateFlow(value = false)

    val products: StateFlow<List<ProductDetailItem>>
        field = MutableStateFlow(value = emptyList())

    val purchaseEvents: SharedFlow<PurchaseResult>
        field = MutableSharedFlow(extraBufferCapacity = 1)

    val pendingPurchaseSuccesses: StateFlow<Int>
        field = MutableStateFlow(value = 0)

    fun recordSuccessfulPurchase() {
        pendingPurchaseSuccesses.update { count -> count + 1 }
    }

    fun consumeSuccessfulPurchase() {
        pendingPurchaseSuccesses.update { count -> (count - 1).coerceAtLeast(minimumValue = 0) }
    }

    @Synchronized
    fun start() {
        if (initialization?.isActive == true || manager != null) {
            return
        }

        initialization = scope.launch {
            try {
                val session = catalogLoader.load()
                val configurations = loadPaywalls()
                state.update { current -> current.copy(readiness = IapReadiness.Connecting) }

                val queriedIds = session.catalog.queryProducts.map { product -> product.productId }
                Log.i(
                    "AppIapCatalog",
                    "Session catalog source=${session.origin}, count=${queriedIds.size}, productIds=$queriedIds",
                )

                val sdk = OrigoIapSdk.create(
                    context = applicationContext,
                    config = IapConfig(
                        catalog = session.catalog,
                        dataStoreName = "iap_v2",
                        tracker = tracker,
                        // Do not promote a legacy boolean or stale SDK cache into premium.
                        cacheEntitlements = false,
                    ),
                )
                manager = sdk
                paywallSessions.value = PaywallSession(
                    manager = sdk,
                    catalog = session.catalog,
                    configurations = configurations,
                )
                observe(sdk = sdk)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("AppIapCatalog", "IAP initialization failed", exception)

                state.update { current ->
                    current.copy(
                        readiness = IapReadiness.Unavailable,
                        message = "Purchases unavailable. Retry."
                    )
                }
            }
        }
    }

    private suspend fun loadPaywalls(): Map<String, PaywallConfig> {
        val payload = try {
            withTimeoutOrNull(timeMillis = 5_000L) {
                FRRemoteConfig.readActivatedPaywallsPayload()
            }.orEmpty()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.w("AppIapCatalog", "Paywall config unavailable; using local defaults", exception)
            ""
        }

        return DefaultPaywallConfig.merge(json = payload)
    }

    fun retry() {
        val sdk = manager

        if (sdk == null) {
            start()
            return
        }

        state.update { current ->
            current.copy(
                readiness = IapReadiness.Connecting,
                message = null
            )
        }
        sdk.reConnection()
    }

    fun buy(
        activity: Activity,
        item: ProductDetailItem,
        startBuy: StartIAPType = StartIAPType.Onboarding,
    ): IapActionResult {
        val sdk = manager

        if (sdk == null || state.value.readiness != IapReadiness.Ready || item !in products.value) {
            return IapActionResult.NotReady
        }

        tracker.select(item = item)
        sdk.buy(
            activity = activity,
            startBuy = startBuy,
            item = item,
        )

        return IapActionResult.Started
    }

    suspend fun restore(): IapActionResult {
        val sdk = manager

        if (sdk == null || state.value.readiness != IapReadiness.Ready) {
            return IapActionResult.NotReady
        }

        return reconcile(sdk = sdk)
    }

    private fun observe(sdk: BillingManagerImpl) {
        scope.launch {
            sdk.purchaseEvents.collect { result ->
                purchaseEvents.emit(result)
            }
        }

        scope.launch {
            sdk.productDetailItemsFlow.collect { items ->
                products.value = items.orEmpty()

                val availablePackages = products.value.map { item ->
                    "${item.packageType.key} (productId=${item.identity.productId}, " +
                            "basePlanId=${item.identity.basePlanId}, offerId=${item.identity.offerId}, " +
                            "kind=${item.offerKind}, trialDays=${item.freeTrialDay ?: 0})"
                }

                Log.i("AppIapCatalog", "Available paywall packages: $availablePackages")
            }
        }

        scope.launch {
            sdk.entitlementStateFlow.collect { entitlement ->
                if (entitlement.sources.any { source -> source.entitlementId == "premium" && source.verified }) {
                    isPremium.value = true
                }
            }
        }

        scope.launch {
            sdk.billingStateFlow.collectLatest { billing ->
                when (billing) {
                    BillingState.Loading -> state.update { current ->
                        current.copy(readiness = IapReadiness.Connecting)
                    }

                    BillingState.Error -> state.update { current ->
                        current.copy(
                            readiness = IapReadiness.Unavailable,
                            message = "Google Play unavailable. Retry."
                        )
                    }

                    BillingState.Success -> onBillingReady(sdk = sdk)
                }
            }
        }
    }

    private fun onBillingReady(sdk: BillingManagerImpl) {
        // The SDK reports Success only after it has queried owned purchases (iap-manager >= 1.0.9),
        // so a second queryPurchases round-trip here would only add Play IPC load and timeouts.
        isPremium.value = hasVerifiedPremium(sdk = sdk)

        state.update { current ->
            current.copy(
                readiness = IapReadiness.Ready,
                message = null,
            )
        }
    }

    private suspend fun reconcile(sdk: BillingManagerImpl): IapActionResult =
        reconciliationMutex.withLock {
            val result = withTimeoutOrNull(timeMillis = RESTORE_TIMEOUT_MILLIS) { sdk.restorePurchases() }
            val purchases = result?.getOrNull()

            // Only a failed query is a restore failure. The billing connection is still usable, so the
            // paywall stays Ready and the user can simply retry the restore.
            if (purchases == null) {
                Log.w("AppIapCatalog", "Restore query failed or timed out", result?.exceptionOrNull())

                return@withLock IapActionResult.Failed
            }

            logIgnoredPurchases(purchases = purchases)

            isPremium.value = hasVerifiedPremium(sdk = sdk)

            IapActionResult.Started
        }

    private fun hasVerifiedPremium(sdk: BillingManagerImpl): Boolean =
        sdk.entitlementStateFlow.value.sources.any { source ->
            source.entitlementId == "premium" && source.verified
        }

    private fun logIgnoredPurchases(purchases: List<PurchaseResult>) {
        // A single unusable purchase (e.g. a product no longer in the catalog, or a failed acknowledge)
        // must not lock the whole store; valid purchases have already granted their entitlements.
        val ignored = purchases.filter { purchase ->
            purchase.status == PurchaseStatus.Failed || purchase.status == PurchaseStatus.Unspecified
        }

        if (ignored.isEmpty()) {
            return
        }

        val reasons = ignored.map { purchase -> "${purchase.status}: ${purchase.message}" }
        Log.w("AppIapCatalog", "Ignored ${ignored.size} purchase(s) without entitlement: $reasons")
    }

    private companion object {
        // Play Billing already reports SERVICE_TIMEOUT itself; this only bounds a hung restore.
        const val RESTORE_TIMEOUT_MILLIS = 20_000L
    }
}
