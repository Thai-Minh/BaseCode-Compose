/**
*Created by: ThaiND
*/

package com.looper.ads.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.looper.ads.banner.list.BannerAdListType
import com.looper.ads.banner.ui.BannerHomeAd
import com.looper.wrapper.banner.list.LazyInlineColumn

/*
 * Sample usage of banners (debug builds only). Copy into a screen and replace the content.
 */

/** A screen with its content on top and a full-width banner at the bottom. */
@Composable
fun BannerAdScreenSample(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            content()
        }

        BannerHomeAd(modifier = Modifier.fillMaxWidth())
    }
}

/**
 * A LazyColumn with an inline banner between items. The 16dp horizontal content padding matches
 * `BannerAdType.BannerHomeList.horizontalPaddingDp` (16 + 16), so the banner fits the list width.
 */
@Composable
fun BannerAdListSample(
    items: List<String>,
    modifier: Modifier = Modifier,
) {
    LazyInlineColumn(
        config = BannerAdListType.HomeList.config,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        items(
            items = items,
            key = { item -> item },
        ) { item ->
            SampleListItem(text = item)
        }
    }
}
