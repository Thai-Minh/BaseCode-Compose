/**
*Created by: ThaiND
*/

package com.looper.base.iap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.wrapper.LooperAds

/** true while ads may be shown: remote allows ads and the user is not premium (owned by LooperAds). */
@Composable
fun canShowIapAds(): Boolean {
    val isSupportAds by LooperAds.isSupportAdState.collectAsStateWithLifecycle()

    return isSupportAds
}
