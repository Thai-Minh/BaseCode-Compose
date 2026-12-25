/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Typography

@Composable
fun FeatureGroup(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        FeatureItem(
            modifier = Modifier.weight(1f),
            iconId = R.drawable.ic_all_theme,
            titleId = R.string.all_language
        )

        FeatureItem(
            modifier = Modifier.weight(1f),
            iconId = R.drawable.ic_custom_widget,
            titleId = R.string.custom_widgets
        )

        FeatureItem(
            modifier = Modifier.weight(1f),
            iconId = R.drawable.ic_no_ad,
            titleId = R.string.no_ads
        )
    }
}

@Composable
private fun FeatureItem(
    modifier: Modifier = Modifier,
    iconId: Int,
    titleId: Int,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(iconId),
            contentDescription = null
        )

        Text(
            modifier = Modifier.padding(top = 4.dp).fillMaxWidth().basicMarquee(),
            text = stringResourceCustom(titleId),
            style = Typography.titleMedium.copy(
                color = Color000000,
                fontSize = 14.sp,
                fontWeight = W600
            ),
            maxLines = 1,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
