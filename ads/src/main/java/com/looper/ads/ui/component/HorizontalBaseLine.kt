/**
*Created by: ThaiND
*/

package com.looper.ads.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looper.wrapper.LooperAds

private val BaseLineColor = Color(0xFF2E2E2E)

/** Divider shown above / below an ad slot (`viewAbove` / `viewBelow`); hidden when ads are off. */
@Composable
fun HorizontalBaseLine(
    height: Dp = 1.dp,
    color: Color = BaseLineColor,
    paddingContent: PaddingValues = PaddingValues(),
    paddingLine: PaddingValues = PaddingValues(),
) {
    val isSupportAds by LooperAds.isSupportAdState.collectAsStateWithLifecycle()

    if (!isSupportAds) {
        return
    }

    Column(modifier = Modifier.padding(paddingValues = paddingContent)) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues = paddingLine)
                .height(height = height)
                .background(color = color),
        )
    }
}
