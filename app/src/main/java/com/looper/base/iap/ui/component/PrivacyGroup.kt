/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight.Companion.W400
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.iap.goToPolicy
import com.looper.base.iap.ui.LocalMainIAPState
import com.looper.base.ui.theme.Color454545
import com.looper.base.ui.theme.Typography
import com.looper.iap.data.OfferKind
import kotlin.math.roundToInt

@Composable
fun ColumnScope.PrivacyGroup() {
    val context = LocalContext.current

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

    val period = paywallPeriodInfo(item = item).period

    val detail = when {
        trialDays > 0 -> stringResourceCustom(
            id = R.string.days_free_auto_renews_cancel_anytime,
            formatArgs = arrayOf(trialDays.toString()),
        )

        saleOff > 0 -> stringResourceCustom(
            id = R.string.first_auto_renews_cancel_anytime,
            formatArgs = arrayOf(period, item.originalPriceStr),
        )

        else -> stringResourceCustom(
            id = R.string.auto_renews_cancel_anytime,
            formatArgs = arrayOf(item.priceStr, period),
        )
    }

    Text(
        modifier = Modifier.fillMaxWidth(),
        text = detail,
        style = Typography.titleMedium.copy(
            color = Color454545,
            fontSize = 12.sp,
            fontWeight = W400
        ),
        textAlign = TextAlign.Center
    )

    Row(
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier
                .weight(1f)
                .wrapContentSize()
                .clip(CircleShape)
                .clickable(onClick = { context.goToPolicy() })
                .padding(horizontal = 6.dp, vertical = 4.dp),
            text = stringResourceCustom(R.string.terms_of_use),
            style = Typography.titleMedium.copy(
                color = Color454545,
                fontSize = 12.sp,
                fontWeight = W400,
                textDecoration = TextDecoration.Underline
            ),
            textAlign = TextAlign.Center
        )

        Text(
            modifier = Modifier
                .weight(1f)
                .wrapContentSize()
                .clip(CircleShape)
                .clickable(onClick = { context.goToPolicy() })
                .padding(horizontal = 6.dp, vertical = 4.dp),
            text = stringResourceCustom(R.string.privacy_policy),
            style = Typography.titleMedium.copy(
                color = Color454545,
                fontSize = 12.sp,
                fontWeight = W400,
                textDecoration = TextDecoration.Underline
            ),
            textAlign = TextAlign.Center
        )
    }
}
