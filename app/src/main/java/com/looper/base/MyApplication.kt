package com.looper.base

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.multidex.MultiDexApplication
import com.looper.ads.config.BaseAdsUi
import com.looper.ads.revenue.AdRevenueMetadata
import com.looper.ads.revenue.AdjustRevenueTracker
import com.looper.base.activities.MainActivity
import com.looper.base.base.storage.CurrentLanguageCode
import com.looper.base.base.storage.firstOpen
import com.looper.base.di.appModule
import com.looper.base.di.iapModule
import com.looper.base.di.networkModule
import com.looper.base.di.notificationModule
import com.looper.base.di.repositoryModule
import com.looper.base.di.viewModelModule
import com.looper.base.iap.IAPOwner
import com.looper.base.iap.ui.MainIAPActivity
import com.looper.base.tracking.AppAdjustTokens
import com.looper.base.utils.firebase.FRRemoteConfig
import com.looper.base.utils.isNetworkAvailable
import com.looper.base.utils.tracking_event.TrackEvent
import com.looper.wrapper.LooperAds
import com.looper.wrapper.LooperAdsConfig
import com.looper.wrapper.core.AdFormat
import com.looper.wrapper.core.AdRevenueEvent
import com.zenith.adsdk.MediationAd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import kotlin.time.Duration.Companion.milliseconds

class MyApplication : MultiDexApplication(), DefaultLifecycleObserver {
    companion object {
        lateinit var instance: MyApplication
            private set

        private const val MAX_ADS_CONFIG_RETRIES = 3
        private const val ADS_CONFIG_RETRY_DELAY_MS = 3_000L

        // Must outlast the Remote Config fetch timeout, otherwise a slow first fetch disables ads
        // for the whole session.
        private const val ADS_DECISION_TIMEOUT_MS = FRRemoteConfig.FETCH_ALL_CONFIGS_TIMEOUT_MS + 5_000L
    }

    private val applicationScope =
        CoroutineScope(context = SupervisorJob() + Dispatchers.Main.immediate)

    private val adRevenueTracker = AdjustRevenueTracker(tokens = AppAdjustTokens)

    @Volatile
    private var hasStartedOnlineInitialization = false

    private var adsConfigRetryCount = 0

    override fun onCreate() {
        super<MultiDexApplication>.onCreate()

        instance = this

        adRevenueTracker.initialize(
            application = this,
            isDebug = BuildConfig.DEBUG,
        )

        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        installLooperAds()

        FRRemoteConfig.fetchAllConfigs()

        startKoin {
            androidLogger()
            androidContext(this@MyApplication)
            modules(
                appModule,
                networkModule,
                repositoryModule,
                viewModelModule,
                notificationModule,
                iapModule(applicationScope = applicationScope),
            )
        }

        val iapOwner = GlobalContext.get().get<IAPOwner>()
        iapOwner.start()

        LooperAds.bindAdEligibility(
            scope = ProcessLifecycleOwner.get().lifecycleScope,
            remoteAllowsAds = FRRemoteConfig.fetchShowAdsWhenReview,
            isPremium = iapOwner.isPremium,
        )
    }

    private fun installLooperAds() {
        LooperAds.install(
            application = this,
            config = LooperAdsConfig(
                ui = BaseAdsUi(languageCode = CurrentLanguageCode),
                // Resume app-open ad is off, as before. Pass AppOpenAdType.Resume to enable it.
                appOpenResume = null,
                onRevenue = ::trackAdRevenue,
            ),
        )

        // Every Activity of the app; any other resumed Activity is an ad the auto-close may finish.
        LooperAds.setAppActivities(
            activityClasses = listOf(
                MainActivity::class,
                MainIAPActivity::class,
            ),
        )
    }

    private fun trackAdRevenue(event: AdRevenueEvent) {
        adRevenueTracker.trackAdRevenue(
            valueMicros = event.valueMicros,
            currencyCode = event.currencyCode,
            metadata = AdRevenueMetadata(
                adFormat = event.format.toMetadataFormat(),
                placement = event.adUnitId,
            ),
        )

        TrackEvent.logAdImpressionTaichi(
            currencyCode = event.currencyCode,
            valueMicros = event.valueMicros,
        )
    }

    private fun AdFormat.toMetadataFormat(): String {
        return when (this) {
            AdFormat.Native -> "native"
            AdFormat.Interstitial -> "interstitial"
            AdFormat.Rewarded -> "rewarded"
            AdFormat.Banner -> "banner"
            AdFormat.AppOpen -> "app_open"
        }
    }

    /** Called by the splash once the network is available (see SplashViewModel). */
    @Synchronized
    fun startOnlineInitialization() {
        if (hasStartedOnlineInitialization) {
            return
        }

        hasStartedOnlineInitialization = true

        val owner = GlobalContext.get().get<IAPOwner>()

        warmUpAdmobIfNeeded(owner = owner)

        FRRemoteConfig.fetchAllConfigs()

        applicationScope.launch {
            val isSupportAd = awaitAdDecision(owner = owner)

            initAds(isSupportAd = isSupportAd)
        }

        applicationScope.launch(context = Dispatchers.IO) {
            val isFirstOpen = firstOpen.firstOrNull() ?: true

            if (isFirstOpen) {
                TrackEvent.logFirstOpen()
            }
        }
    }

    private fun warmUpAdmobIfNeeded(owner: IAPOwner) {
        if (owner.isPremium.value) {
            return
        }

        MediationAd.warmUpAdmob(this)
    }

    /**
     * One-time decision whether Mediation starts at all, with the rule of
     * LooperAds.bindAdEligibility. It cannot read LooperAds.isSupportAdState: the wrapper updates it
     * in its own coroutine, so right after the remote config arrives it may still hold the previous
     * value. Every later check uses LooperAds.isSupportAdState.
     */
    private suspend fun awaitAdDecision(owner: IAPOwner): Boolean {
        return withTimeoutOrNull(timeMillis = ADS_DECISION_TIMEOUT_MS) {
            // Wait for the Remote Config fetch, so the review flag is the fetched one.
            FRRemoteConfig.remoteConfigReady.first()

            combine(
                flow = FRRemoteConfig.fetchShowAdsWhenReview.filterNotNull(),
                flow2 = owner.isPremium,
            ) { isShowAdsWhenReview, isPremium ->
                isShowAdsWhenReview && !isPremium
            }.first()
        } ?: false
    }

    private fun initAds(isSupportAd: Boolean) {
        if (!isSupportAd) {
            FRRemoteConfig.updateStateRemoteConfigAd(value = true)

            return
        }

        val remoteConfigKey = BuildConfig.REMOTE_CONFIG_ADS_KEY

        // Mediation reads its ad units from Remote Config, first once, then on every refresh.
        LooperAds.initialize(
            fetchFirstRemoteConfig = {
                FRRemoteConfig.fetchAdsRemoteConfig(key = remoteConfigKey)
            },
            fetcher = { callback ->
                FRRemoteConfig.fetchAdsRemoteConfig(
                    key = remoteConfigKey,
                    onComplete = callback,
                )
            },
            onInitializeSuccess = {
                adRevenueTracker.trackAdsInitialized()
                FRRemoteConfig.updateStateRemoteConfigAd(value = true)
            },
            onInitializeFailed = { error ->
                handleAdsInitializationFailed(
                    error = error,
                    remoteConfigKey = remoteConfigKey,
                )
            },
        )
    }

    private fun handleAdsInitializationFailed(
        error: MediationAd.InitializationError?,
        remoteConfigKey: String,
    ) {
        val isAdsConfigMissing =
            error == MediationAd.InitializationError.JSON_CONFIG_NULL && isNetworkAvailable()

        if (isAdsConfigMissing) {
            retryMissingAdsConfig(remoteConfigKey = remoteConfigKey)
        } else {
            FRRemoteConfig.updateStateRemoteConfigAd(value = true)
        }
    }

    private fun retryMissingAdsConfig(remoteConfigKey: String) {
        if (adsConfigRetryCount >= MAX_ADS_CONFIG_RETRIES) {
            FRRemoteConfig.updateStateRemoteConfigAd(value = true)

            return
        }

        adsConfigRetryCount++

        applicationScope.launch {
            delay(duration = ADS_CONFIG_RETRY_DELAY_MS.milliseconds)

            val jsonConfig = FRRemoteConfig.fetchAdsRemoteConfig(key = remoteConfigKey)

            if (jsonConfig == null) {
                retryMissingAdsConfig(remoteConfigKey = remoteConfigKey)

                return@launch
            }

            MediationAd.reloadJsonConfigWithFirebase(jsonConfig)
        }
    }
}