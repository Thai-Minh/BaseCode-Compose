/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.base.BuildConfig
import com.looper.base.base.ui.BaseActivity.Companion.IAP_SUCCESS
import com.looper.base.iap.finishActivityFadeOutAnimation
import com.looper.base.iap.setStartActivityFadeInAnimation
import com.looper.base.screen.AppStateProvider
import com.looper.base.screen.dialog.DialogScreen
import com.looper.base.screen.dialog.LocalDialogState
import com.looper.base.ui.theme.BaseCodeComposeTheme
import com.looper.base.utils.tracking_event.TrackEvent
import com.looper.base.utils.tracking_event.data.EntryPoint
import com.looper.iap.data.StartIAPType
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

class MainIAPActivity : AppCompatActivity() {
    private val viewModel: MainIAPViewModel by viewModel()
    private var startIapType = StartIAPType.Onboarding
    private var entryPoint = EntryPoint.HomeNavigation
    private var offerRewardedAdOnClose = false

    override fun attachBaseContext(newBase: Context?) {
        val languageCode = getLanguageCodeFromIntent(intent)

        if (newBase == null || languageCode == null) {
            super.attachBaseContext(newBase)
        } else {
            super.attachBaseContext(updateLocale(newBase, languageCode))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.navigationBars())
        windowInsetsController.isAppearanceLightStatusBars = false

        initStartIapType()
        viewModel.showPaywall(
            id = intent.getStringExtra(EXTRA_PAYWALL_ID)
                ?: if (startIapType == StartIAPType.Onboarding) {
                    "onboarding"
                } else {
                    "in_app"
                },
        )

        onBackPressedDispatcher.addCallback(this) {
            finishWithIAPState(isSuccess = false)
        }

        setContent {
            AppStateProvider {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val dialogState = LocalDialogState.current
                val scope = rememberCoroutineScope()

                LaunchedEffect(state.isPurchaseSuccessful) {
                    if (state.isPurchaseSuccessful) {
                        finishWithIAPState(isSuccess = true)
                    }
                }

                fun closePaywall() {
                    if (!offerRewardedAdOnClose) {
                        finishWithIAPState(isSuccess = false)
                        return
                    }

                    scope.launch {
                        val shouldWatchRewardedAd = dialogState.showConfirmDismissIAPDialog()

                        finishWithIAPState(
                            isSuccess = false,
                            shouldWatchRewardedAd = shouldWatchRewardedAd,
                        )
                    }
                }

                // Registered after the Activity's own back callback, so it takes priority and the
                // system back asks the same question as the close button.
                BackHandler(enabled = offerRewardedAdOnClose) {
                    closePaywall()
                }

                BaseCodeComposeTheme {
                    MainIAPScreen(
                        state = state,
                        entryPoint = entryPoint,
                        onClose = {
                            closePaywall()
                        },
                        onBuyClick = {
                            viewModel.buy(
                                activity = this@MainIAPActivity,
                                startBuy = startIapType,
                            )
                        },
                        onRetry = {
                            viewModel.reconnect()
                        },
                    )

                    DialogScreen()
                }
            }
        }
    }

    fun finishWithIAPState(
        isSuccess: Boolean,
        shouldWatchRewardedAd: Boolean = false,
    ) {
        if (isFinishing) {
            return
        }

        val data = Intent().apply {
            putExtra(IAP_SUCCESS, isSuccess)
            putExtra(WATCH_REWARDED_AD, shouldWatchRewardedAd)
        }
        setResult(RESULT_OK, data)

        TrackEvent.logPayWallDismissed(
            entrypoint = entryPoint,
            paywallVersion = BuildConfig.VERSION_NAME
        )

        finishActivityFadeOutAnimation()
    }

    private fun initStartIapType() {
        startIapType = intent?.getStringExtra(EXTRA_START_IAP_TYPE)
            ?.let { runCatching { StartIAPType.valueOf(it) }.getOrNull() }
            ?: StartIAPType.Onboarding

        entryPoint = intent?.getStringExtra(ENTRY_POINT)
            ?.let { runCatching { EntryPoint.valueOf(it) }.getOrNull() }
            ?: EntryPoint.HomeNavigation

        offerRewardedAdOnClose =
            intent?.getBooleanExtra(EXTRA_OFFER_REWARDED_AD_ON_CLOSE, false) == true
    }

    private fun getLanguageCodeFromIntent(intent: Intent?): String? {
        return intent?.getStringExtra(LANGUAGE_CODE_KEY)
    }

    private fun updateLocale(context: Context, language: String): Context {
        val locale = Locale(language)
        Locale.setDefault(locale)

        val configuration: Configuration = context.resources.configuration
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)

        return context.createConfigurationContext(configuration)
    }

    companion object {
        /** Result extra: the user closed the paywall by choosing to watch a rewarded ad instead. */
        const val WATCH_REWARDED_AD = "WATCH_REWARDED_AD"

        private const val EXTRA_OFFER_REWARDED_AD_ON_CLOSE = "EXTRA_OFFER_REWARDED_AD_ON_CLOSE"
        private const val EXTRA_PAYWALL_ID = "EXTRA_PAYWALL_ID"
        private const val EXTRA_START_IAP_TYPE = "EXTRA_START_IAP_TYPE"
        private const val LANGUAGE_CODE_KEY = "language_code_key"
        private const val ENTRY_POINT = "ENTRY_POINT"

        fun start(
            activity: ComponentActivity,
            launcher: ActivityResultLauncher<Intent>,
            type: StartIAPType,
            languageCode: String? = null,
            entryPoint: EntryPoint,
            paywallId: String? = null,
            offerRewardedAdOnClose: Boolean = false,
        ) {
            val intent = Intent(activity, MainIAPActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_START_IAP_TYPE, type.name)
                putExtra(ENTRY_POINT, entryPoint.name)
                putExtra(EXTRA_PAYWALL_ID, paywallId)
                putExtra(EXTRA_OFFER_REWARDED_AD_ON_CLOSE, offerRewardedAdOnClose)

                languageCode?.let {
                    putExtra(LANGUAGE_CODE_KEY, it)
                }
            }

            launcher.launch(intent)
            activity.setStartActivityFadeInAnimation()
        }
    }
}
