/**
*Created by: ThaiND
*/

package com.looper.base.screen.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looper.base.MyApplication
import com.looper.base.screen.splash.data.SplashPhase
import com.looper.base.screen.splash.data.SplashUiState
import com.looper.base.utils.NetworkManager
import com.looper.base.utils.firebase.FRRemoteConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * Splash flow (same as Control Center): wait for the network, start Remote Config + Mediation,
 * then wait until both are ready before leaving the splash.
 */
class SplashViewModel(
    private val networkManager: NetworkManager,
) : ViewModel() {

    // Every wait on the splash is bounded so the user always reaches the next screen.
    private companion object {
        const val REMOTE_CONFIG_TIMEOUT_MS = FRRemoteConfig.FETCH_ALL_CONFIGS_TIMEOUT_MS + 5_000L
        const val ADS_INITIALIZATION_TIMEOUT_MS = 10_000L
    }

    val uiState: StateFlow<SplashUiState>
        field = MutableStateFlow(
            SplashUiState(
                phase = if (networkManager.isCurrentlyConnected()) {
                    SplashPhase.Loading
                } else {
                    SplashPhase.WaitingForNetwork
                },
            ),
        )

    init {
        if (uiState.value.phase == SplashPhase.Loading) {
            startLoading()
        } else {
            waitForNetwork()
        }
    }

    private fun waitForNetwork() {
        viewModelScope.launch {
            networkManager.isConnected.first { isConnected -> isConnected }

            uiState.update { currentState ->
                currentState.copy(
                    phase = SplashPhase.Loading,
                )
            }

            startLoading()
        }
    }

    private fun startLoading() {
        MyApplication.instance.startOnlineInitialization()

        viewModelScope.launch {
            awaitRemoteReady()

            uiState.update { currentState ->
                currentState.copy(
                    phase = SplashPhase.ReadyToNavigate,
                )
            }
        }
    }

    private suspend fun awaitRemoteReady() {
        val remoteConfigResult = withTimeoutOrNull(timeout = REMOTE_CONFIG_TIMEOUT_MS.milliseconds) {
            FRRemoteConfig.remoteConfigReady.first()
        }

        // Without Remote Config the ads cannot be initialized either, so do not wait for them.
        if (remoteConfigResult == null) {
            return
        }

        withTimeoutOrNull(timeout = ADS_INITIALIZATION_TIMEOUT_MS.milliseconds) {
            FRRemoteConfig.listenerFinal.first()
        }
    }
}
