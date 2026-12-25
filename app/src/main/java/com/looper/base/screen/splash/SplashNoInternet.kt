/**
*Created by: ThaiND
*/

package com.looper.base.screen.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.ui.theme.Color171717
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.ui.theme.titleSemiBold

/** Sample screen shown by the splash while it waits for the network. Replace with the app design. */
@Composable
fun SplashNoInternet(
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = ColorFFFFFF)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_network_error),
            contentDescription = null,
        )

        Spacer(modifier = Modifier.height(height = 12.dp))

        Text(
            text = stringResourceCustom(id = R.string.oops_connection_lost),
            style = Typography.titleSemiBold.copy(
                color = Color171717,
                fontSize = 16.sp,
                fontWeight = FontWeight.W600,
            ),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(height = 4.dp))

        Text(
            text = stringResourceCustom(
                id = R.string.this_app_requires_an_internet_connection_please_connect_to_wi_fi_or_mobile_data,
            ),
            style = Typography.titleSemiBold.copy(
                color = Color171717,
                fontSize = 12.sp,
                fontWeight = FontWeight.W500,
            ),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(height = 24.dp))

        Text(
            modifier = Modifier
                .clip(shape = CircleShape)
                .background(color = Color171717)
                .clickable(onClick = onOpenSettings)
                .padding(
                    vertical = 16.dp,
                    horizontal = 24.dp,
                ),
            text = stringResourceCustom(id = R.string.open_settings),
            style = Typography.titleSemiBold.copy(
                color = ColorFFFFFF,
                fontSize = 16.sp,
                fontWeight = FontWeight.W500,
            ),
            textAlign = TextAlign.Center,
        )
    }
}
