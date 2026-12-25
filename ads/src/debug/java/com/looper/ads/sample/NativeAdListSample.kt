/**
*Created by: ThaiND
*/

package com.looper.ads.sample

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.looper.ads.nativead.list.NativeAdListType
import com.looper.wrapper.core.list.Fixed
import com.looper.wrapper.nativead.list.LazyAdColumn
import com.looper.wrapper.nativead.list.LazyAdVerticalGrid
import com.looper.wrapper.nativead.list.NativeAdGridSpan
import com.looper.wrapper.nativead.list.NativeAdGridType

/*
 * Sample usage of native ads in lists (debug builds only). Copy into a screen and replace the item
 * UI. Without ads (premium, remote off, ad unit missing) both are plain lists.
 */

/** A LazyColumn with native ads between items: write `item` / `items` as in a normal LazyColumn. */
@Composable
fun NativeAdColumnSample(
    items: List<String>,
    modifier: Modifier = Modifier,
) {
    LazyAdColumn(
        config = NativeAdListType.HomeList.config,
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

/**
 * A LazyVerticalGrid with native ads between rows. The grid takes its items in [NativeAdGridType]
 * and draws each one in `onItemBuilder` (ad slots are inserted by the wrapper).
 */
@Composable
fun NativeAdGridSample(
    items: List<String>,
    modifier: Modifier = Modifier,
) {
    LazyAdVerticalGrid(
        type = Fixed(count = 2),
        nativeType = NativeAdGridType(
            items = items,
            config = NativeAdListType.HomeList.config,
            adSpan = NativeAdGridSpan.FullRow,
        ),
        modifier = modifier.fillMaxSize(),
        canScroll = true,
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        onKey = { item -> item as String },
        onItemBuilder = { item ->
            if (item is String) {
                SampleListItem(text = item)
            }
        },
    )
}

@Composable
internal fun SampleListItem(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height = 72.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text = text)
    }
}
