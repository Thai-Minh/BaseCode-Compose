/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.font.FontWeight.Companion.W700
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looper.base.BuildConfig
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.iap.data.MainIAPState
import com.looper.base.iap.ui.component.ErrorGroup
import com.looper.base.iap.ui.component.FeatureGroup
import com.looper.base.iap.ui.component.PriceGroup
import com.looper.base.iap.ui.component.PrivacyGroup
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickableWhiteColor
import com.looper.base.utils.doubleStripeShimmer
import com.looper.base.utils.tracking_event.TrackEvent
import com.looper.base.utils.tracking_event.data.EntryPoint
import com.looper.iap.data.BillingState
import com.looper.iap.data.OfferKind
import kotlin.math.roundToInt

val LocalMainIAPState = compositionLocalOf<MainIAPState> {
    error("No Data")
}

@Composable
fun MainIAPScreen(
    state: MainIAPState,
    entryPoint: EntryPoint,
    onClose: () -> Unit,
    onBuyClick: () -> Unit,
    onRetry: () -> Unit,
) {

    BackHandler {
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .paint(
                painterResource(R.drawable.bg_iap),
                contentScale = ContentScale.Crop,
            )
            .statusBarsPadding(),
    ) {
        Image(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(56.dp)
                .clip(shape = CircleShape)
                .clickableWhiteColor(onClick = onClose),
            painter = painterResource(R.drawable.ic_close_ad),
            contentDescription = null,
            contentScale = ContentScale.Inside,
            colorFilter = ColorFilter.tint(ColorFFFFFF),
        )

        when (state.billing) {
            BillingState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color0D70F3,
                )
            }

            BillingState.Error -> {
                ErrorGroup(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp),
                    onRetry = onRetry,
                )
            }

            BillingState.Success -> {
                if (state.finalItem.isEmpty()) {
                    ErrorGroup(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 16.dp),
                        onRetry = onRetry,
                    )
                } else {
                    CompositionLocalProvider(LocalMainIAPState provides state) {
                        Success(
                            entryPoint = entryPoint,
                            onBuyClick = onBuyClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Success(
    entryPoint: EntryPoint,
    onBuyClick: () -> Unit,
) {
    val item = LocalMainIAPState.current.selectedItem ?: return
    val trialDays = if (item.offerKind == OfferKind.TRIAL) {
        item.freeTrialDay ?: 0
    } else {
        0
    }
    val saleOff = if (item.offerKind == OfferKind.SALE && item.price > item.originalPrice && item.price > 0L) {
        (100 - item.originalPrice * 100.0 / item.price).roundToInt()
    } else {
        0
    }

    LaunchedEffect(Unit) {
        TrackEvent.logPayWallViewed(
            entrypoint = entryPoint,
            paywallVersion = BuildConfig.VERSION_NAME,
            productId = item.identity.productId,
            trialAvailable = item.offerKind == OfferKind.TRIAL,
            saleAvailable = item.offerKind == OfferKind.SALE
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = stringResourceCustom(R.string.unlock_control_center_pro),
            style = Typography.titleMedium.copy(
                color = Color000000,
                fontSize = 36.sp,
                fontWeight = W700
            ),
            textAlign = TextAlign.Center
        )

        FeatureGroup(modifier = Modifier
            .padding(top = 16.dp, bottom = 24.dp)
            .fillMaxWidth())

        PriceGroup()

        Text(
            modifier = Modifier
                .padding(top = 24.dp, bottom = 12.dp)
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color0D70F3)
                .doubleStripeShimmer()
                .clickable(
                    enabled = !LocalMainIAPState.current.busy && item.priceStr.isNotBlank(),
                    onClick = {
                        TrackEvent.logPayWallCTATapped(
                            entrypoint = entryPoint,
                            paywallVersion = BuildConfig.VERSION_NAME,
                            productId = item.identity.productId,
                            offerType = item.offerKind.name,
                            trialDays = trialDays,
                            discountPct = saleOff
                        )

                        onBuyClick()
                    }
                )
                .padding(16.dp)
                .basicMarquee(iterations = Int.MAX_VALUE),
            text = if (trialDays > 0) {
                stringResourceCustom(
                    id = R.string.start_day_free_trial,
                    formatArgs = arrayOf(trialDays.toString()),
                )
            } else {
                stringResourceCustom(id = R.string._continue)
            },
            style = Typography.titleMedium.copy(
                color = ColorFFFFFF,
                fontSize = 18.sp,
                fontWeight = W600,
            ),
            maxLines = 1,
            textAlign = TextAlign.Center,
        )

        PrivacyGroup()
    }
}
