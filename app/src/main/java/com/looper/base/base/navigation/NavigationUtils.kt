package com.looper.base.base.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.livedata.observeAsState
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.navOptions
import com.looper.ads.fullscreen.interstitial.InterstitialAdType
import com.looper.wrapper.LooperAds

inline fun <reified T : Any> NavController.safeNavigate(
    activity: ComponentActivity,
    route: T,
    showLoadingDialog: Boolean = true,
    ignoreShowAds: Boolean = false
) {
    if (!isCurrentBackStack<T>()) {
        try {
            activity.withInterstitialAds(
                ignoreShowAds = ignoreShowAds,
                showLoadingDialog = showLoadingDialog
            ) {
                navigate(route)
            }
        } catch (_: Exception) {}
    }
}

// T: là current Route mình truyền vào
inline fun <reified T : Any> NavController.popBackStackSingle(
    activity: ComponentActivity,
    showLoadingDialog: Boolean = true,
    ignoreShowAds: Boolean = false
) {
    if (isCurrentBackStack<T>()) {
        try {
            activity.withInterstitialAds(
                ignoreShowAds = ignoreShowAds,
                showLoadingDialog = showLoadingDialog
            ) {
                popBackStack()
            }
        } catch (_: Exception) {}
    }
}

inline fun <reified T : Any> NavController.safeNavigate(
    activity: ComponentActivity,
    route: T,
    showLoadingDialog: Boolean = true,
    type: InterstitialAdType = InterstitialAdType.InApp,
    ignoreShowAds: Boolean = false,
    noinline builder: NavOptionsBuilder.() -> Unit
) {
    if (!isCurrentBackStack<T>()) {
        try {
            activity.withInterstitialAds(
                ignoreShowAds = ignoreShowAds,
                type = type,
                showLoadingDialog = showLoadingDialog
            ) {
                navigate(route, navOptions(builder))
            }
        } catch (_: Exception) {}
    }
}

inline fun <reified T : Any> NavController.navigateFromSplash(
    activity: ComponentActivity,
    route: T,
    ignoreShowAds: Boolean = false,
    noinline builder: NavOptionsBuilder.() -> Unit
) {
    safeNavigate(
        activity = activity,
        route = route,
        type = InterstitialAdType.Splash,
        showLoadingDialog = false,
        ignoreShowAds = ignoreShowAds,
        builder = builder
    )
}

fun NavController.navigateActivity(
    activity: ComponentActivity,
    navigate: () -> Unit = {}
) {
    try {
        activity.withInterstitialAds(
            ignoreShowAds = false,
            type = InterstitialAdType.Splash,
            showLoadingDialog = false
        ) {
            navigate()
        }
    } catch (_: Exception) {

    }
}

inline fun <reified T : Any> NavController.navigateSingle(route: Any) {
    if (!isCurrentBackStack<T>())
        try {
            navigate(route)
        } catch (_: Exception) {

        }
}

inline fun <reified T : Any> NavController.navigateSingle(
    route: Any,
    noinline builder: NavOptionsBuilder.() -> Unit
) {
    if (!isCurrentBackStack<T>()) {
        navigate(route, navOptions(builder))
    }
}

inline fun <reified T : Any> NavController.isCurrentBackStack(): Boolean {
    return currentBackStackEntry?.destination?.hasRoute<T>() == true
}

inline fun <reified T : Any> NavController.popBackStackSingle(currentRoute: Any) {
    if (isCurrentBackStack<T>())
        try {
            popBackStack()
        } catch (e: Exception) {
            e.printStackTrace()
        }
}

@Composable
fun <T> NavController.ObserveResult(
    resultKey: String = "result_key",
    onResult: (T) -> Unit
) {
    val result = currentBackStackEntry
        ?.savedStateHandle
        ?.getLiveData<T>(resultKey)
        ?.observeAsState()

    var value = result?.value

    LaunchedEffect(value) {
        if (value != null) {
            onResult(value)
            currentBackStackEntry?.savedStateHandle?.remove<T>(resultKey)
        }
    }
}

fun <T : Any> NavController.sendBackResult(result: T, resultKey: String = "result_key") {
    this.previousBackStackEntry
        ?.savedStateHandle
        ?.set(resultKey, result)

    this.popBackStack()
}

fun ComponentActivity.withInterstitialAds(
    type: InterstitialAdType = InterstitialAdType.InApp,
    showLoadingDialog: Boolean = true,
    ignoreShowAds: Boolean,
    callback: (isShown: Boolean) -> Unit
) {
    if (ignoreShowAds) {
        callback(false)
        return
    }

    LooperAds.showInterstitialAd(
        activity = this,
        placement = type,
        showLoadingDialog = showLoadingDialog,
        onLoadAdCallback = {
            if (it) return@showInterstitialAd

            callback(false)
        },
        onShowAdCallback = {
            callback(it)
        }
    )
}