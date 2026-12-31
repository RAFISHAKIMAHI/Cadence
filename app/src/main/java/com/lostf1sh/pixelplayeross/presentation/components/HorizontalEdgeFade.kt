package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Applies smooth leading and trailing horizontal alpha fade gradients without triggering
 * recomposition during scrolling. Uses an offscreen compositing layer with [BlendMode.DstIn]
 * so content fades cleanly over any background surface.
 */
fun Modifier.horizontalEdgeFade(
    enabled: Boolean,
    fadeWidth: Dp = 22.dp,
    startStrength: () -> Float,
    endStrength: () -> Float
): Modifier {
    if (!enabled) return this
    return this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            if (size.width <= 0f) return@drawWithContent

            val s = startStrength().coerceIn(0f, 1f)
            val e = endStrength().coerceIn(0f, 1f)
            val leftStrength = if (layoutDirection == LayoutDirection.Rtl) e else s
            val rightStrength = if (layoutDirection == LayoutDirection.Rtl) s else e
            if (leftStrength <= 0.001f && rightStrength <= 0.001f) return@drawWithContent

            val fadePx = fadeWidth.toPx().coerceAtMost(size.width * 0.25f)
            val frac = (fadePx / size.width).coerceIn(0.001f, 0.25f)
            val brush = Brush.horizontalGradient(
                0f to Color.Black.copy(alpha = 1f - leftStrength),
                frac to Color.Black,
                (1f - frac) to Color.Black,
                1f to Color.Black.copy(alpha = 1f - rightStrength)
            )
            drawRect(brush = brush, blendMode = BlendMode.DstIn)
        }
}

/**
 * Convenience [horizontalEdgeFade] overload driven by a [ScrollState], progressively ramping
 * edge fade strength over 40px at each scrollable edge.
 */
fun Modifier.horizontalEdgeFade(
    enabled: Boolean,
    scrollState: ScrollState,
    fadeWidth: Dp = 22.dp
): Modifier = horizontalEdgeFade(
    enabled = enabled,
    fadeWidth = fadeWidth,
    startStrength = {
        if (scrollState.maxValue <= 0) 0f else (scrollState.value / 40f).coerceIn(0f, 1f)
    },
    endStrength = {
        if (scrollState.maxValue <= 0) 0f else ((scrollState.maxValue - scrollState.value) / 40f).coerceIn(0f, 1f)
    }
)

/**
 * Convenience [horizontalEdgeFade] overload driven by a [LazyListState].
 */
fun Modifier.horizontalEdgeFade(
    enabled: Boolean,
    listState: LazyListState,
    fadeWidth: Dp = 22.dp
): Modifier = horizontalEdgeFade(
    enabled = enabled,
    fadeWidth = fadeWidth,
    startStrength = { if (listState.canScrollBackward) 1f else 0f },
    endStrength = { if (listState.canScrollForward) 1f else 0f }
)

/**
 * Draws subtle soft edge shadows over the leading and/or trailing edges of a horizontally
 * scrollable row without erasing or fading the underlying artwork.
 */
fun Modifier.horizontalEdgeLightShadow(
    enabled: Boolean,
    shadowColor: Color,
    shadowWidth: Dp = 18.dp,
    startStrength: () -> Float,
    endStrength: () -> Float
): Modifier {
    if (!enabled) return this
    return this.drawWithContent {
        drawContent()
        if (size.width <= 0f || size.height <= 0f) return@drawWithContent

        val s = startStrength().coerceIn(0f, 1f)
        val e = endStrength().coerceIn(0f, 1f)
        val leftStrength = if (layoutDirection == LayoutDirection.Rtl) e else s
        val rightStrength = if (layoutDirection == LayoutDirection.Rtl) s else e
        if (leftStrength <= 0.001f && rightStrength <= 0.001f) return@drawWithContent

        val shadowPx = shadowWidth.toPx().coerceAtMost(size.width * 0.25f)
        if (shadowPx <= 0.5f) return@drawWithContent

        if (leftStrength > 0.001f) {
            val peakAlpha = shadowColor.alpha * leftStrength
            val leftBrush = Brush.horizontalGradient(
                0f to shadowColor.copy(alpha = peakAlpha),
                0.45f to shadowColor.copy(alpha = peakAlpha * 0.35f),
                1f to Color.Transparent,
                startX = 0f,
                endX = shadowPx
            )
            drawRect(
                brush = leftBrush,
                topLeft = Offset.Zero,
                size = Size(shadowPx, size.height)
            )
        }

        if (rightStrength > 0.001f) {
            val peakAlpha = shadowColor.alpha * rightStrength
            val rightStartX = size.width - shadowPx
            val rightBrush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.55f to shadowColor.copy(alpha = peakAlpha * 0.35f),
                1f to shadowColor.copy(alpha = peakAlpha),
                startX = rightStartX,
                endX = size.width
            )
            drawRect(
                brush = rightBrush,
                topLeft = Offset(rightStartX, 0f),
                size = Size(shadowPx, size.height)
            )
        }
    }
}

/**
 * Convenience [horizontalEdgeLightShadow] overload driven by a [ScrollState].
 */
fun Modifier.horizontalEdgeLightShadow(
    showStartShadow: Boolean,
    showEndShadow: Boolean,
    scrollState: ScrollState,
    shadowColor: Color,
    shadowWidth: Dp = 18.dp
): Modifier = horizontalEdgeLightShadow(
    enabled = showStartShadow || showEndShadow,
    shadowColor = shadowColor,
    shadowWidth = shadowWidth,
    startStrength = {
        if (!showStartShadow || scrollState.maxValue <= 0) {
            0f
        } else {
            (scrollState.value / 40f).coerceIn(0f, 1f)
        }
    },
    endStrength = {
        if (!showEndShadow || scrollState.maxValue <= 0) {
            0f
        } else {
            ((scrollState.maxValue - scrollState.value) / 40f).coerceIn(0f, 1f)
        }
    }
)

/**
 * Convenience [horizontalEdgeLightShadow] overload driven by a [LazyListState].
 */
fun Modifier.horizontalEdgeLightShadow(
    showStartShadow: Boolean,
    showEndShadow: Boolean,
    listState: LazyListState,
    shadowColor: Color,
    shadowWidth: Dp = 18.dp
): Modifier = horizontalEdgeLightShadow(
    enabled = showStartShadow || showEndShadow,
    shadowColor = shadowColor,
    shadowWidth = shadowWidth,
    startStrength = { if (showStartShadow && listState.canScrollBackward) 1f else 0f },
    endStrength = { if (showEndShadow && listState.canScrollForward) 1f else 0f }
)
