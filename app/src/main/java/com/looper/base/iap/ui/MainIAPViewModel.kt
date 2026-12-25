package com.looper.base.iap.ui

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looper.base.iap.IAPOwner
import com.looper.base.iap.data.IapActionResult
import com.looper.base.iap.data.IapReadiness
import com.looper.base.iap.data.MainIAPState
import com.looper.iap.data.BillingState
import com.looper.iap.data.StartIAPType
import com.looper.iap.data.ProductDetailItem
import com.looper.iap.paywall.PaywallState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainIAPViewModel(private val owner: IAPOwner) : ViewModel() {
    val state: StateFlow<MainIAPState>
        field = MutableStateFlow(MainIAPState())

    init {
        viewModelScope.launch {
            owner.purchaseEvents.collect { result ->
                state.update { current ->
                    current.onPurchaseResult(result = result)
                }
            }
        }
    }

    private var paywallJob: Job? = null
    private var paywallId: String? = null

    fun showPaywall(id: String) {
        if (paywallId == id) {
            return
        }

        paywallId = id
        paywallJob?.cancel()
        state.update { current ->
            current.copy(
                billing = BillingState.Loading,
                products = emptyList(),
            )
        }
        paywallJob = viewModelScope.launch {
            combine(
                flow = owner.state,
                flow2 = owner.observePaywall(id = id),
                flow3 = owner.isPremium,
            ) { session, paywall, premium ->
                Triple(first = session, second = paywall, third = premium)
            }.collect { (session, paywall, premium) ->
                state.update { current ->
                    val ready = paywall as? PaywallState.Ready<ProductDetailItem>
                    val selected = ready?.defaultSelected?.item
                        ?: ready?.products?.firstOrNull()?.item
                    val products = listOfNotNull(element = selected)
                    val billing = when {
                        session.readiness == IapReadiness.Unavailable || paywall is PaywallState.Error -> BillingState.Error
                        session.readiness != IapReadiness.Ready || paywall is PaywallState.Loading -> BillingState.Loading
                        else -> BillingState.Success
                    }

                    current.copy(
                        billing = billing,
                        products = products,
                        premium = premium,
                    )
                }
            }
        }
    }

    fun buy(activity: Activity, startBuy: StartIAPType) {
        val item = state.value.selectedItem ?: return

        if (
            state.value.busy
            || state.value.billing != BillingState.Success
            || item !in state.value.products
            || item.priceStr.isBlank()
            || (item.identity.productType == "subs" && item.identity.offerToken.isNullOrBlank())
        ) {
            return
        }

        state.update { it.copy(pending = item.identity, isPurchaseSuccessful = false) }

        val result = owner.buy(
            activity = activity,
            item = item,
            startBuy = startBuy,
        )

        if (result != IapActionResult.Started) {
            state.update { current ->
                current.copy(
                    pending = null,
                    message = "Purchases unavailable. Retry.",
                )
            }
        }
    }

    fun restore() {
        if (state.value.busy) {
            return
        }

        state.update { it.copy(restoring = true) }
        viewModelScope.launch {
            val result = owner.restore()

            state.update { current ->
                current.copy(
                    restoring = false,
                    message = when (result) {
                        IapActionResult.Started -> "Restore completed."
                        IapActionResult.NotReady -> "Restore unavailable. Retry."
                        IapActionResult.Failed -> "Restore failed. Check Play account and connection."
                    },
                )
            }
        }
    }

    fun reconnect() {
        if (!state.value.busy) {
            owner.retry()
        }
    }

    fun dismiss() {
        state.update { it.copy(message = null) }
    }
}
