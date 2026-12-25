/**
*Created by: ThaiND
*/

package com.looper.ads.nativead.list

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.looper.ads.nativead.NativeAdType
import com.looper.ads.nativead.layout.NativeAdLayouts
import com.looper.wrapper.nativead.list.NativeAdListConfig

/**
 * Native ads inserted in the app's lists (columns and grids): look and position. One entry per
 * list, each with its own [NativeAdType] placement.
 *
 * - Column: `LazyAdColumn(config = NativeAdListType.HomeList.config) { items(...) }`
 * - Grid: `LazyAdVerticalGrid(nativeType = NativeAdGridType(items, NativeAdListType.HomeList.config))`
 *
 * See `sample/NativeAdListSample.kt` in `ads/src/debug`.
 */
enum class NativeAdListType(val config: NativeAdListConfig) {
    HomeList(
        config = listConfig(
            placement = NativeAdType.HomeList,
            itemHeightDp = 72,
        ),
    ),
}

/**
 * @param itemHeightDp height of one list item (grid: one row); the wrapper uses it to put about one
 * screen of items between two ads.
 */
private fun listConfig(
    placement: NativeAdType,
    itemHeightDp: Int,
    startAdIndex: Int = 1,
): NativeAdListConfig {
    return NativeAdListConfig(
        placement = placement,
        layout = NativeAdLayouts.LanguageV1,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape = RoundedCornerShape(size = 8.dp)),
        startAdIndex = startAdIndex,
        itemHeightDp = itemHeightDp,
    )
}
