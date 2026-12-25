/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight.Companion.W400
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.font.FontWeight.Companion.W700
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.iap.ui.LocalMainIAPState
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.Color666666
import com.looper.base.ui.theme.ColorEDF3FB
import com.looper.base.ui.theme.ColorFFCD03
import com.looper.base.ui.theme.Typography
import com.looper.iap.data.OfferKind
import kotlin.math.roundToInt

@Composable
fun PriceGroup() {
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

    val priceInfo = paywallPeriodInfo(item = item)

    val subTitle = when {
        trialDays > 0 -> stringResourceCustom(
            id = R.string.day_free_trial,
            formatArgs = arrayOf(trialDays.toString()),
        )

        saleOff > 0 -> stringResourceCustom(
            id = R.string.then,
            formatArgs = arrayOf(item.priceStr, priceInfo.period),
        )

        else -> priceInfo.autoRenewText
    }

    val priceDetail = if (saleOff > 0) {
        priceInfo.firstPeriod
    } else {
        "/" + priceInfo.period
    }

    val badge = when {
        trialDays > 0 -> stringResourceCustom(id = R.string.free_trial)

        saleOff > 0 -> stringResourceCustom(
            id = R.string.save,
            formatArgs = arrayOf(saleOff.toString()),
        )

        else -> null
    }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape = RoundedCornerShape(size = 16.dp))
                .background(color = ColorEDF3FB)
                .border(
                    width = 2.dp,
                    color = Color0D70F3,
                    shape = RoundedCornerShape(size = 16.dp),
                )
                .padding(all = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_radio_selected),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color = Color0D70F3),
            )

            Column(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .weight(weight = 1f),
            ) {
                Text(
                    modifier = Modifier.basicMarquee(),
                    text = priceInfo.title,
                    style = Typography.titleMedium.copy(
                        color = Color000000,
                        fontSize = 16.sp,
                        fontWeight = W600,
                    ),
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    modifier = Modifier.basicMarquee(),
                    text = subTitle,
                    style = Typography.titleMedium.copy(
                        color = Color666666,
                        fontSize = 14.sp,
                        fontWeight = W400,
                    ),
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = item.originalPriceStr,
                    style = Typography.titleMedium.copy(
                        color = Color000000,
                        fontSize = 20.sp,
                        fontWeight = W700,
                    ),
                )

                Text(
                    text = priceDetail,
                    style = Typography.titleMedium.copy(
                        color = Color666666,
                        fontSize = 14.sp,
                        fontWeight = W400,
                    ),
                )
            }
        }

        if (badge != null) {
            Text(
                text = badge,
                modifier = Modifier
                    .align(alignment = Alignment.TopEnd)
                    .offset(
                        y = (-12).dp,
                        x = (-12).dp,
                    )
                    .background(
                        color = ColorFFCD03,
                        shape = CircleShape,
                    )
                    .padding(
                        horizontal = 8.dp,
                        vertical = 4.dp,
                    ),
                style = Typography.titleMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = W600,
                    color = Color000000,
                ),
            )
        }
    }
}
