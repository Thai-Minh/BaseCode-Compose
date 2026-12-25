/**
*Created by: ThaiND
*/

package com.looper.base.iap.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight.Companion.W500
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.ui.theme.Color000000
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.utils.clickableWhiteColor

@Composable
fun ErrorGroup(
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResourceCustom(R.string.service_unavailable),
            style = Typography.titleMedium.copy(
                color = Color000000,
                fontSize = 16.sp,
                fontWeight = W500,
            ),
        )

        Text(
            modifier = Modifier
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color0D70F3)
                .clickableWhiteColor(onClick = onRetry)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            text = stringResourceCustom(R.string.try_again),
            style = Typography.titleMedium.copy(
                color = ColorFFFFFF,
                fontSize = 16.sp,
                fontWeight = W600,
            ),
            textAlign = TextAlign.Center,
        )
    }
}
