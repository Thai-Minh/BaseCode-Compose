/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui

import android.app.Activity
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.looper.base.base.storage.LanguageCode
import com.looper.base.base.ui.BaseActivity
import com.looper.base.iap.IAPOwner
import com.looper.base.utils.getActivity
import com.looper.base.utils.tracking_event.data.EntryPoint
import com.looper.iap.data.StartIAPType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.firstOrNull
import org.koin.compose.koinInject

/** How the paywall was closed. */
enum class IapResult {
    Purchased,

    /** The user dismissed the paywall but chose to watch a rewarded ad in the close dialog. */
    WatchRewardedAd,

    Dismissed,
}

/** Opens the in-app paywall and lets the caller suspend until it is closed. */
@Stable
class IapLauncher internal constructor(
    private val activity: ComponentActivity,
    private val activityResultLauncher: ActivityResultLauncher<Intent>,
    private val pendingResult: PendingIapResult,
) {

    /**
     * @param offerRewardedAdOnClose when true, closing the paywall first asks whether to watch a
     * rewarded ad instead, and [IapResult.WatchRewardedAd] is returned if the user accepts.
     */
    suspend fun launch(
        entryPoint: EntryPoint,
        offerRewardedAdOnClose: Boolean = false,
    ): IapResult {
        val result = pendingResult.start()
        val languageCode = LanguageCode.firstOrNull() ?: "en"

        MainIAPActivity.start(
            activity = activity,
            launcher = activityResultLauncher,
            type = StartIAPType.InApp,
            languageCode = languageCode,
            entryPoint = entryPoint,
            offerRewardedAdOnClose = offerRewardedAdOnClose,
        )

        return result.await()
    }
}

/** Hands the paywall result from the Activity Result callback to the suspended [IapLauncher.launch]. */
internal class PendingIapResult {
    private var deferred: CompletableDeferred<IapResult>? = null

    fun start(): CompletableDeferred<IapResult> {
        // A previous launch that never got its result (e.g. a double tap) is treated as dismissed.
        deferred?.complete(IapResult.Dismissed)

        val newDeferred = CompletableDeferred<IapResult>()
        deferred = newDeferred

        return newDeferred
    }

    fun complete(result: IapResult) {
        deferred?.complete(result)
        deferred = null
    }
}

@Composable
fun rememberIapLauncher(): IapLauncher {
    val owner = koinInject<IAPOwner>()
    val activity = LocalContext.current.getActivity()
    val pendingResult = remember { PendingIapResult() }

    val activityResultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        val data = activityResult.data.takeIf { activityResult.resultCode == Activity.RESULT_OK }
        val isPurchased = data?.getBooleanExtra(BaseActivity.IAP_SUCCESS, false) == true
        val shouldWatchRewardedAd = data?.getBooleanExtra(MainIAPActivity.WATCH_REWARDED_AD, false) == true

        if (isPurchased) {
            owner.recordSuccessfulPurchase()
        }

        val result = when {
            isPurchased -> IapResult.Purchased
            shouldWatchRewardedAd -> IapResult.WatchRewardedAd
            else -> IapResult.Dismissed
        }

        pendingResult.complete(result = result)
    }

    return remember(
        activity,
        activityResultLauncher,
    ) {
        IapLauncher(
            activity = activity,
            activityResultLauncher = activityResultLauncher,
            pendingResult = pendingResult,
        )
    }
}
