package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * End inset reserved for a lateral scrollbar. Scrollbars and scroll indicators are completely
 * disabled in Cadence, so lists never reserve extra horizontal inset space.
 */
@Composable
fun animatedScrollbarInset(visible: Boolean, shown: Dp, hidden: Dp = 0.dp): Dp = hidden

/**
 * Scroll bar, scroll indicator, and section letter bubble are intentionally removed in Cadence.
 */
@Composable
fun ExpressiveScrollBar(
    modifier: Modifier = Modifier,
    listState: LazyListState? = null,
    gridState: LazyGridState? = null,
    minHeight: Dp = 52.dp,
    thickness: Dp = 32.dp,
    indicatorExpandedWidth: Dp = 34.dp,
    indicatorExpandedWidthBoost: Dp = 2.dp,
    indicatorRightCornerRadius: Dp = 0.dp,
    paddingEnd: Dp = 0.dp,
    trackGap: Dp = 0.dp,
    dragLabelProvider: ((Int) -> String?)? = null,
    dragLabelSize: Dp = 48.dp,
    dragLabelGap: Dp = 14.dp
) {
    // Intentionally empty: scroll bar and scroll indicator removed completely.
}
