/**
*Created by: ThaiND
*/

package com.looper.base.screen.dialog.child

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontWeight.Companion.W400
import androidx.compose.ui.text.font.FontWeight.Companion.W600
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.looper.base.R
import com.looper.base.base.ui.stringResourceCustom
import com.looper.base.ui.theme.Color0A0A0A
import com.looper.base.ui.theme.Color0D70F3
import com.looper.base.ui.theme.Color666666
import com.looper.base.ui.theme.ColorF4F4F4
import com.looper.base.ui.theme.ColorFFFFFF
import com.looper.base.ui.theme.Typography
import com.looper.base.ui.theme.titleSemiBold

@Composable
fun UnlockThisFeatureDialog(
    onWatchAdsClick: () -> Unit,
    onDismiss: () -> Unit
) {

    Dialog(
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
        onDismissRequest = {

        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = ColorF4F4F4,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                modifier = Modifier.padding(top = 16.dp).size(82.dp),
                painter = painterResource(R.drawable.ic_film_confirm_iap_dialog),
                contentDescription = null
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResourceCustom(R.string.unlock_this_feature),
                style = Typography.titleMedium.copy(
                    color = Color0A0A0A,
                    fontSize = 16.sp,
                    fontWeight = W600
                ),
                textAlign = TextAlign.Center
            )

            Text(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth(),
                text = stringResourceCustom(R.string.watch_ads_to_unlock_this_feature),
                style = Typography.titleMedium.copy(
                    color = Color666666,
                    fontSize = 14.sp,
                    fontWeight = W400
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth()
                    .height(56.dp),
                onClick = onWatchAdsClick,
                colors = ButtonDefaults.buttonColors(Color0D70F3)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_watch_ad),
                    contentDescription = null
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = stringResourceCustom(R.string.watch_ads),
                    style = Typography.titleSemiBold.copy(
                        color = ColorFFFFFF,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.W500
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 16.dp)
                    .fillMaxWidth()
                    .height(56.dp),
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(ColorF4F4F4)
            ) {
                Text(
                    text = stringResourceCustom(R.string.maybe_later),
                    style = Typography.titleSemiBold.copy(
                        color = Color666666,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.W500
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
