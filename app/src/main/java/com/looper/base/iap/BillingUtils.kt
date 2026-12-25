/**
*Created by: ThaiND
*/

package com.looper.base.iap

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.net.toUri
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import com.looper.base.R
import kotlinx.coroutines.flow.first
import java.util.Locale
import kotlin.reflect.KClass

const val GOOGLE_PLAY_URL = "https://play.google.com/"
const val GOOGLE_PLAY_STORE_SUBSCRIPTION_PACKAGE_URL =
    "https://play.google.com/store/account/subscriptions?package=%s"
const val PRIVACY_POLICY_URL = "https://sites.google.com/view/privacy-policy-of-controlify"
const val TERM_OF_SERVICE_URL = "https://sites.google.com/view/privacy-policy-of-controlify"

fun Context.openSubscriptionGooglePlay(url: String) {
    try {
        val intent = Intent().apply {
            action = Intent.ACTION_VIEW
            data = url.toUri()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        startActivity(intent)
    } catch (e: Exception) {
        Log.d("MTHAI", "openGooglePlay error: $e")
    }
}

fun Activity.openMySubscription() {
    val url = String.format(
        Locale.ENGLISH,
        GOOGLE_PLAY_STORE_SUBSCRIPTION_PACKAGE_URL,
        application.packageName
    )
    openSubscriptionGooglePlay(url)
}

fun Context.goToPolicy() {
    openUrl(PRIVACY_POLICY_URL)
}

fun Context.goToTermOfService() {
    openUrl(TERM_OF_SERVICE_URL)
}

fun Context.goToGooglePlay() {
    openUrl(GOOGLE_PLAY_URL)
}

private fun Context.openUrl(url: String) {
    try {
        startActivity(
            Intent(
                Intent.ACTION_VIEW,
                url.toUri()
            )
        )
    } catch (_: Exception) {

    }
}


fun Activity.finishActivityFadeOutAnimation() {
    finish()
    setAnimationTransition(isStartActivity = false)
}

fun Activity.setStartActivityFadeInAnimation() {
    setAnimationTransition(isStartActivity = true)
}

@SuppressLint("WrongConstant")
private fun Activity.setAnimationTransition(isStartActivity: Boolean) {

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val overrideType = if (isStartActivity)
            Activity.OVERRIDE_TRANSITION_OPEN
        else
            Activity.OVERRIDE_TRANSITION_CLOSE

        overrideActivityTransition(
            overrideType,
            R.anim.iap_slide_in_anim,
            R.anim.iap_slide_out_anim
        )
    } else {
        overridePendingTransition(R.anim.iap_slide_in_anim, R.anim.iap_slide_out_anim)
    }
}

suspend fun NavHostController.awaitRoute(vararg targetRoutes: KClass<*>) {
    val isExist = targetRoutes.any { routeClass ->
        currentDestination?.hasRoute(routeClass) == true
    }

    if (isExist) return

    currentBackStackEntryFlow.first { entry ->
        targetRoutes.any { routeClass ->
            entry.destination.hasRoute(routeClass)
        }
    }
}
