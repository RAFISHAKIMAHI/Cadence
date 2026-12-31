package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.data.model.Playlist
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.data.preferences.MornyeMixPlayButtonShape
import com.lostf1sh.pixelplayeross.presentation.utils.LocalUseRedesignedTabletInterface
import com.lostf1sh.pixelplayeross.presentation.utils.rememberIsTabletLayout
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val MornyeCardHeight = 252.dp
private val MornyePlayDiameter = 76.dp
private val MornyePlayRadius = MornyePlayDiameter / 2f
private val MornyePlayOverhangBottom = 10.dp
private val MornyeNotchGap = 8.dp
private val MornyeTotalHeight = 264.dp
private val MornyeCardCorner = 30.dp
private val MornyeMinStripWidth = 64.dp

internal data class MornyeNotchGeometry(
    val isActive: Boolean,
    val cx: Float,
    val cy: Float,
    val notchR: Float,
    val yRight: Float,
    val xBottom: Float,
    val startArcDeg: Float,
    val sweepDeg: Float,
    val arcStartX: Float,
    val arcStartY: Float,
    val ease: Float
)

/**
 * Pure geometry solver for Mornye's bottom-right concave circular notch with smooth quadratic
 * Bezier fillets into the right and bottom card edges.
 */
internal fun computeMornyeNotchGeometry(
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    playRadiusPx: Float,
    playOverhangBottomPx: Float,
    notchGapPx: Float,
    notchProgress: Float
): MornyeNotchGeometry {
    val clampedProgress = notchProgress.coerceIn(0f, 1f)
    val cx = widthPx - playRadiusPx
    val cy = heightPx - playRadiusPx + playOverhangBottomPx
    val notchR = (playRadiusPx + notchGapPx) * clampedProgress
    val dx = widthPx - cx
    val dy = heightPx - cy

    val inactive = MornyeNotchGeometry(
        isActive = false,
        cx = cx,
        cy = cy,
        notchR = 0f,
        yRight = heightPx,
        xBottom = widthPx,
        startArcDeg = 0f,
        sweepDeg = 0f,
        arcStartX = widthPx,
        arcStartY = heightPx,
        ease = 0f
    )

    if (
        clampedProgress <= 0.02f ||
        widthPx <= 0f ||
        heightPx <= 0f ||
        notchR <= dx + 1f ||
        notchR <= dy + 1f ||
        widthPx <= cornerRadiusPx * 2f + notchR
    ) {
        return inactive
    }

    val yRightSq = (notchR * notchR - dx * dx).coerceAtLeast(0f)
    val xBottomSq = (notchR * notchR - dy * dy).coerceAtLeast(0f)
    val yRight = (cy - sqrt(yRightSq)).coerceIn(cornerRadiusPx, heightPx)
    val xBottom = (cx - sqrt(xBottomSq)).coerceIn(cornerRadiusPx, widthPx)

    val ease = minOf(
        cornerRadiusPx * 0.6f,
        (yRight - cornerRadiusPx) * 0.45f,
        (xBottom - cornerRadiusPx) * 0.45f
    ).coerceAtLeast(0f)

    val alphaR = Math.toDegrees(atan2((yRight - cy).toDouble(), (widthPx - cx).toDouble())).toFloat()
    val alphaB = Math.toDegrees(atan2((heightPx - cy).toDouble(), (xBottom - cx).toDouble())).toFloat()
    val filletDeg = Math.toDegrees((ease / notchR).toDouble()).toFloat().coerceIn(0f, 16f)

    val startArcDeg = alphaR - filletDeg
    val endArcDeg = alphaB + filletDeg
    var sweepDeg = (endArcDeg - 360f) - startArcDeg
    if (sweepDeg > -10f) {
        return inactive
    }
    if (sweepDeg < -260f) {
        sweepDeg = -260f
    }

    val startRad = Math.toRadians(startArcDeg.toDouble())
    val arcStartX = cx + notchR * cos(startRad).toFloat()
    val arcStartY = cy + notchR * sin(startRad).toFloat()

    return MornyeNotchGeometry(
        isActive = true,
        cx = cx,
        cy = cy,
        notchR = notchR,
        yRight = yRight,
        xBottom = xBottom,
        startArcDeg = startArcDeg,
        sweepDeg = sweepDeg,
        arcStartX = arcStartX,
        arcStartY = arcStartY,
        ease = ease
    )
}

internal fun computeMornyeHeroWidthDp(availableWidthDp: Float, itemCount: Int): Float {
    if (availableWidthDp <= 0f) return 280f
    if (itemCount <= 1) return (availableWidthDp - 32f).coerceAtLeast(240f)
    return when {
        availableWidthDp < 540f -> (availableWidthDp - 32f - 8f - 64f).coerceIn(220f, 360f)
        availableWidthDp < 840f -> minOf(availableWidthDp - 32f - 16f - 152f, 400f).coerceAtLeast(280f)
        else -> minOf(availableWidthDp - 32f - 24f - 220f, 420f).coerceAtLeast(320f)
    }
}

private class MornyeStageNotchedShape(
    private val cornerRadius: Dp,
    private val playRadius: Dp,
    private val playOverhangBottom: Dp,
    private val notchGap: Dp,
    private val minStripWidth: Dp,
    private val heroWidth: Dp
) : Shape {
    override fun createOutline(
        size: ComposeSize,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = with(density) {
        val w = size.width
        val h = size.height
        val corner = cornerRadius.toPx().coerceAtMost(minOf(w, h) * 0.45f)
        val minStripPx = minStripWidth.toPx()
        val heroPx = heroWidth.toPx().coerceAtLeast(minStripPx + 1f)
        val notchProgress = ((w - minStripPx) / (heroPx - minStripPx)).coerceIn(0f, 1f)
        val g = computeMornyeNotchGeometry(
            widthPx = w,
            heightPx = h,
            cornerRadiusPx = corner,
            playRadiusPx = playRadius.toPx(),
            playOverhangBottomPx = playOverhangBottom.toPx(),
            notchGapPx = notchGap.toPx(),
            notchProgress = notchProgress
        )

        if (!g.isActive) {
            return@with Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = w,
                    bottom = h,
                    cornerRadius = CornerRadius(corner, corner)
                )
            )
        }

        val path = Path().apply {
            moveTo(corner, 0f)
            lineTo(w - corner, 0f)
            arcTo(
                rect = Rect(w - 2f * corner, 0f, w, 2f * corner),
                startAngleDegrees = -90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            lineTo(w, (g.yRight - g.ease).coerceAtLeast(corner))
            quadraticTo(w, g.yRight, g.arcStartX, g.arcStartY)
            arcTo(
                rect = Rect(
                    g.cx - g.notchR,
                    g.cy - g.notchR,
                    g.cx + g.notchR,
                    g.cy + g.notchR
                ),
                startAngleDegrees = g.startArcDeg,
                sweepAngleDegrees = g.sweepDeg,
                forceMoveTo = false
            )
            quadraticTo(g.xBottom, h, (g.xBottom - g.ease).coerceAtLeast(corner), h)
            lineTo(corner, h)
            arcTo(
                rect = Rect(0f, h - 2f * corner, 2f * corner, h),
                startAngleDegrees = 90f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            lineTo(0f, corner)
            arcTo(
                rect = Rect(0f, 0f, 2f * corner, 2f * corner),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            close()
        }
        Outline.Generic(path)
    }
}

private class MornyeCookieShape(
    private val lobes: Int,
    private val amplitude: Float,
    private val phaseOffsetRad: Float = 0f
) : Shape {
    override fun createOutline(
        size: ComposeSize,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = minOf(cx, cy) / (1f + amplitude)
        val steps = 144
        val path = Path()
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseR * (1f + amplitude * cos(lobes * theta + phaseOffsetRad).toFloat())
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

private val MornyeCookie9Shape: Shape = MornyeCookieShape(lobes = 9, amplitude = 0.08f)
private val MornyeCookie4Shape: Shape = MornyeCookieShape(
    lobes = 4,
    amplitude = 0.11f,
    phaseOffsetRad = (PI / 4.0).toFloat()
)
private val MornyeCloverShape: Shape = MornyeCookieShape(
    lobes = 4,
    amplitude = 0.17f,
    phaseOffsetRad = PI.toFloat()
)
private val MornyeRoundedSquareButtonShape: Shape = RoundedCornerShape(22.dp)

private enum class MornyePlayButtonStyle {
    WAVY_COOKIE_9,
    ROUNDED_SQUARE,
    CIRCLE
}

private fun String.toMornyeMixButtonStyle(): MornyePlayButtonStyle =
    when (this) {
        MornyeMixPlayButtonShape.CIRCLE -> MornyePlayButtonStyle.CIRCLE
        else -> MornyePlayButtonStyle.ROUNDED_SQUARE
    }

@Composable
private fun MornyePlayButton(
    style: MornyePlayButtonStyle,
    isActive: Boolean,
    isPlaying: Boolean,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "mornyePlayBtnScale"
    )

    val rotationAnim = remember { Animatable(0f) }
    LaunchedEffect(style, isActive, isPlaying) {
        if (style == MornyePlayButtonStyle.WAVY_COOKIE_9 && isActive && isPlaying) {
            while (isActive && isPlaying && coroutineContext.isActive) {
                val start = rotationAnim.value % 360f
                rotationAnim.snapTo(start)
                rotationAnim.animateTo(
                    targetValue = start + 360f,
                    animationSpec = tween(durationMillis = 18000, easing = LinearEasing)
                )
            }
        }
    }

    val shape = when (style) {
        MornyePlayButtonStyle.WAVY_COOKIE_9 -> MornyeCookie9Shape
        MornyePlayButtonStyle.ROUNDED_SQUARE -> MornyeRoundedSquareButtonShape
        MornyePlayButtonStyle.CIRCLE -> CircleShape
    }
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Box(
        modifier = modifier
            .size(MornyePlayDiameter)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics { this.contentDescription = contentDescription }
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (style == MornyePlayButtonStyle.WAVY_COOKIE_9) {
                        rotationZ = rotationAnim.value
                    }
                },
            shape = shape,
            color = containerColor,
            shadowElevation = 3.dp,
            tonalElevation = 0.dp
        ) {}
        Icon(
            imageVector = if (isActive && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
private fun MornyeMixCollageArtwork(
    artUris: List<String?>,
    gradientColors: List<Color>,
    fallback: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val validArts = remember(artUris) { artUris.filterNotNull().filter { it.isNotBlank() }.distinct() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
    ) {
        if (validArts.isEmpty()) {
            fallback()
        } else {
            val primaryArt = validArts[0]
            val secondArt = validArts.getOrElse(1) { primaryArt }
            val thirdArt = validArts.getOrElse(2) { secondArt }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val reach = minOf(maxWidth.value, maxHeight.value)

                // Large hero left cookie9 piece: (0.37, 0.37, r=0.30)
                val r1 = (reach * 0.30f).dp
                SmartImage(
                    model = primaryArt,
                    contentDescription = null,
                    targetSize = OtoAlbumArtSize,
                    contentScale = ContentScale.Crop,
                    shape = MornyeCookie9Shape,
                    modifier = Modifier
                        .size(r1 * 2f)
                        .offset(
                            x = (reach * 0.37f).dp - r1,
                            y = (reach * 0.37f).dp - r1
                        )
                )

                // Top-right clover piece: (0.81, 0.17, r=0.145)
                val r2 = (reach * 0.145f).dp
                SmartImage(
                    model = secondArt,
                    contentDescription = null,
                    targetSize = OtoAlbumArtSize,
                    contentScale = ContentScale.Crop,
                    shape = MornyeCloverShape,
                    modifier = Modifier
                        .size(r2 * 2f)
                        .offset(
                            x = (reach * 0.81f).dp - r2,
                            y = (reach * 0.17f).dp - r2
                        )
                )

                // Mid-right cookie4 piece: (0.83, 0.50, r=0.125)
                val r3 = (reach * 0.125f).dp
                SmartImage(
                    model = thirdArt,
                    contentDescription = null,
                    targetSize = OtoAlbumArtSize,
                    contentScale = ContentScale.Crop,
                    shape = MornyeCookie4Shape,
                    modifier = Modifier
                        .size(r3 * 2f)
                        .offset(
                            x = (reach * 0.83f).dp - r3,
                            y = (reach * 0.50f).dp - r3
                        )
                )
            }
        }
    }
}

private sealed interface MornyeMixEntry {
    data object TimeOfDay : MornyeMixEntry
    data object Rediscover : MornyeMixEntry
    data object YourMix : MornyeMixEntry
    data class Pinned(val pinned: PinnedHomePlaylistCard) : MornyeMixEntry
}

/**
 * Mornye-inspired notched hero stage carousel for Featured mixes and pinned playlists.
 * Uses the user-selected [mixPlayButtonShape] (Rounded square or Circle) in the bottom-right notch.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MornyeFeaturedMixesStageSection(
    dailyMixSongs: ImmutableList<Song>,
    rediscoverSongs: ImmutableList<Song>,
    yourMixSongs: ImmutableList<Song>,
    pinnedPlaylists: ImmutableList<PinnedHomePlaylistCard> = persistentListOf(),
    mixPlayButtonShape: String = MornyeMixPlayButtonShape.ROUNDED_SQUARE,
    currentSongId: String?,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onTimeOfDayMixClick: () -> Unit,
    onPlayTimeOfDayMix: () -> Unit,
    onRediscoverClick: () -> Unit,
    onPlayRediscover: () -> Unit,
    onYourMixClick: () -> Unit,
    onPlayYourMix: () -> Unit,
    onPinnedPlaylistClick: (Playlist) -> Unit,
    onPlayPinnedPlaylist: (Playlist) -> Unit,
    onPinnedPlaylistLongClick: (Playlist) -> Unit,
    archEffectEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val currentTime = remember { LocalTime.now() }
    val timeOfDayTitleRes = remember(currentTime.hour) {
        when (currentTime.hour) {
            in 5..11 -> R.string.home_oto_mix_morning
            in 12..16 -> R.string.home_oto_mix_afternoon
            in 17..20 -> R.string.home_oto_mix_evening
            else -> R.string.home_oto_mix_late_night
        }
    }
    val hasTimeMix = dailyMixSongs.isNotEmpty() || yourMixSongs.isNotEmpty()
    val hasRediscover = rediscoverSongs.isNotEmpty()
    val hasYourMix = yourMixSongs.isNotEmpty()
    val entries = remember(hasTimeMix, hasRediscover, hasYourMix, pinnedPlaylists) {
        buildList {
            if (hasTimeMix) add(MornyeMixEntry.TimeOfDay)
            if (hasRediscover) add(MornyeMixEntry.Rediscover)
            if (hasYourMix) add(MornyeMixEntry.YourMix)
            pinnedPlaylists.forEach { add(MornyeMixEntry.Pinned(it)) }
        }
    }
    if (entries.isEmpty()) return

    val buttonStyle = remember(mixPlayButtonShape) { mixPlayButtonShape.toMornyeMixButtonStyle() }
    val useTabletEdgeFade = LocalUseRedesignedTabletInterface.current || rememberIsTabletLayout()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val playBtnDiameterPx = with(density) { MornyePlayDiameter.toPx() }
    val cardHeightPx = with(density) { MornyeCardHeight.toPx() }
    val overhangPx = with(density) { MornyePlayOverhangBottom.toPx() }
    val minStripPx = with(density) { MornyeMinStripWidth.toPx() }
    val timeMixSongs = if (dailyMixSongs.isNotEmpty()) dailyMixSongs else yourMixSongs

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val heroWidth = computeMornyeHeroWidthDp(maxWidth.value, entries.size).dp
        val heroPx = with(density) { heroWidth.toPx() }
        val notchedShape = remember(heroWidth) {
            MornyeStageNotchedShape(
                cornerRadius = MornyeCardCorner,
                playRadius = MornyePlayRadius,
                playOverhangBottom = MornyePlayOverhangBottom,
                notchGap = MornyeNotchGap,
                minStripWidth = MornyeMinStripWidth,
                heroWidth = heroWidth
            )
        }

        if (entries.size == 1) {
            val singleCardWidthPx = with(density) { (maxWidth - 32.dp).toPx() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MornyeTotalHeight)
                    .padding(horizontal = 16.dp)
            ) {
                MornyeMixStageItem(
                    entry = entries[0],
                    timeOfDayTitleRes = timeOfDayTitleRes,
                    currentHour = currentTime.hour,
                    currentMinute = currentTime.minute,
                    timeMixSongs = timeMixSongs,
                    rediscoverSongs = rediscoverSongs,
                    yourMixSongs = yourMixSongs,
                    currentSongId = currentSongId,
                    isPlaying = isPlaying,
                    buttonStyle = buttonStyle,
                    cardClipModifier = Modifier.clip(notchedShape),
                    textLayerModifier = Modifier,
                    playButtonModifier = Modifier.offset {
                        IntOffset(
                            (singleCardWidthPx - playBtnDiameterPx).roundToInt(),
                            (cardHeightPx - playBtnDiameterPx + overhangPx).roundToInt()
                        )
                    },
                    isHeroProvider = { true },
                    onStripTap = {},
                    onPlayPause = onPlayPause,
                    onTimeOfDayMixClick = onTimeOfDayMixClick,
                    onPlayTimeOfDayMix = onPlayTimeOfDayMix,
                    onRediscoverClick = onRediscoverClick,
                    onPlayRediscover = onPlayRediscover,
                    onYourMixClick = onYourMixClick,
                    onPlayYourMix = onPlayYourMix,
                    onPinnedPlaylistClick = onPinnedPlaylistClick,
                    onPlayPinnedPlaylist = onPlayPinnedPlaylist,
                    onPinnedPlaylistLongClick = onPinnedPlaylistLongClick
                )
            }
        } else {
            val carouselState = rememberCarouselState { entries.size }
            val containerModifier = if (archEffectEnabled) {
                Modifier
                    .fillMaxWidth()
                    .height(MornyeTotalHeight)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(MornyeCardCorner))
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(MornyeTotalHeight)
                    .padding(horizontal = 16.dp)
                    .horizontalEdgeFade(
                        enabled = useTabletEdgeFade,
                        fadeWidth = 20.dp,
                        startStrength = { if (carouselState.currentItem > 0 || carouselState.isScrollInProgress) 1f else 0f },
                        endStrength = {
                            if (entries.size > 1 && (carouselState.currentItem < entries.size - 1 || carouselState.isScrollInProgress)) {
                                1f
                            } else {
                                0f
                            }
                        }
                    )
            }

            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = heroWidth,
                itemSpacing = 8.dp,
                minSmallItemWidth = 56.dp,
                maxSmallItemWidth = 72.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = containerModifier
            ) { index ->
                val entry = entries.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
                val cardClipModifier = Modifier.maskClip(notchedShape)
                val textLayerModifier = Modifier.graphicsLayer {
                    val maxSize = carouselItemDrawInfo.maxSize.coerceAtLeast(1f)
                    val frac = (carouselItemDrawInfo.size / maxSize).coerceIn(0f, 1f)
                    alpha = ((frac - 0.50f) / 0.30f).coerceIn(0f, 1f)
                    translationX = carouselItemDrawInfo.maskRect.left
                }
                val playButtonModifier = Modifier
                    .offset {
                        IntOffset(
                            (carouselItemDrawInfo.maskRect.right - playBtnDiameterPx).roundToInt(),
                            (cardHeightPx - playBtnDiameterPx + overhangPx).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        val np = ((carouselItemDrawInfo.size - minStripPx) / (heroPx - minStripPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        val btnScale = ((np - 0.12f) / 0.88f).coerceIn(0f, 1f)
                        scaleX = 0.6f + 0.4f * btnScale
                        scaleY = 0.6f + 0.4f * btnScale
                        alpha = btnScale
                    }
                val isHeroProvider: () -> Boolean = {
                    val maxSize = carouselItemDrawInfo.maxSize.coerceAtLeast(1f)
                    carouselItemDrawInfo.size >= maxSize * 0.72f
                }

                MornyeMixStageItem(
                    entry = entry,
                    timeOfDayTitleRes = timeOfDayTitleRes,
                    currentHour = currentTime.hour,
                    currentMinute = currentTime.minute,
                    timeMixSongs = timeMixSongs,
                    rediscoverSongs = rediscoverSongs,
                    yourMixSongs = yourMixSongs,
                    currentSongId = currentSongId,
                    isPlaying = isPlaying,
                    buttonStyle = buttonStyle,
                    cardClipModifier = cardClipModifier,
                    textLayerModifier = textLayerModifier,
                    playButtonModifier = playButtonModifier,
                    isHeroProvider = isHeroProvider,
                    onStripTap = { scope.launch { carouselState.animateScrollToItem(index) } },
                    onPlayPause = onPlayPause,
                    onTimeOfDayMixClick = onTimeOfDayMixClick,
                    onPlayTimeOfDayMix = onPlayTimeOfDayMix,
                    onRediscoverClick = onRediscoverClick,
                    onPlayRediscover = onPlayRediscover,
                    onYourMixClick = onYourMixClick,
                    onPlayYourMix = onPlayYourMix,
                    onPinnedPlaylistClick = onPinnedPlaylistClick,
                    onPlayPinnedPlaylist = onPlayPinnedPlaylist,
                    onPinnedPlaylistLongClick = onPinnedPlaylistLongClick
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MornyeMixStageItem(
    entry: MornyeMixEntry,
    timeOfDayTitleRes: Int,
    currentHour: Int,
    currentMinute: Int,
    timeMixSongs: ImmutableList<Song>,
    rediscoverSongs: ImmutableList<Song>,
    yourMixSongs: ImmutableList<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    buttonStyle: MornyePlayButtonStyle,
    cardClipModifier: Modifier,
    textLayerModifier: Modifier,
    playButtonModifier: Modifier,
    isHeroProvider: () -> Boolean,
    onStripTap: () -> Unit,
    onPlayPause: () -> Unit,
    onTimeOfDayMixClick: () -> Unit,
    onPlayTimeOfDayMix: () -> Unit,
    onRediscoverClick: () -> Unit,
    onPlayRediscover: () -> Unit,
    onYourMixClick: () -> Unit,
    onPlayYourMix: () -> Unit,
    onPinnedPlaylistClick: (Playlist) -> Unit,
    onPlayPinnedPlaylist: (Playlist) -> Unit,
    onPinnedPlaylistLongClick: (Playlist) -> Unit
) {
    val eyebrow: String
    val title: String
    val subtitle: String
    val gradientColors: List<Color>
    val artUris: List<String?>
    val isActiveMix: Boolean
    val onCardClick: () -> Unit
    val onCardLongClick: (() -> Unit)?
    val onPlayAction: () -> Unit
    val fallbackArtwork: @Composable () -> Unit

    when (entry) {
        MornyeMixEntry.TimeOfDay -> {
            eyebrow = stringResource(R.string.home_oto_mix_for_this_hour)
            title = stringResource(timeOfDayTitleRes)
            subtitle = timeMixSongs.take(3).map { it.displayArtist }.distinct().joinToString(", ")
                .ifBlank { "${timeMixSongs.size} songs" }
            gradientColors = listOf(Color(0xFF5D3C36), Color(0xFF422824), Color(0xFF261716))
            artUris = timeMixSongs.take(3).map { it.albumArtUriString }
            isActiveMix = currentSongId != null && timeMixSongs.any { it.id == currentSongId }
            onCardClick = onTimeOfDayMixClick
            onCardLongClick = null
            onPlayAction = if (isActiveMix) onPlayPause else onPlayTimeOfDayMix
            fallbackArtwork = {
                ClockMixArtwork(
                    hour = currentHour,
                    minute = currentMinute,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        MornyeMixEntry.Rediscover -> {
            eyebrow = stringResource(R.string.home_oto_mix_from_your_past)
            title = stringResource(R.string.home_oto_mix_rediscover)
            subtitle = rediscoverSongs.take(3).map { it.displayArtist }.distinct().joinToString(", ")
                .ifBlank { "${rediscoverSongs.size} songs" }
            gradientColors = listOf(Color(0xFF493B5B), Color(0xFF322741), Color(0xFF1C1626))
            artUris = rediscoverSongs.take(3).map { it.albumArtUriString }
            isActiveMix = currentSongId != null && rediscoverSongs.any { it.id == currentSongId }
            onCardClick = onRediscoverClick
            onCardLongClick = null
            onPlayAction = if (isActiveMix) onPlayPause else onPlayRediscover
            fallbackArtwork = { VinylMixArtwork(modifier = Modifier.fillMaxSize()) }
        }
        MornyeMixEntry.YourMix -> {
            eyebrow = stringResource(R.string.home_oto_mix_made_for_you)
            title = stringResource(R.string.home_oto_mix_your_mix)
            subtitle = yourMixSongs.take(3).map { it.displayArtist }.distinct().joinToString(", ")
                .ifBlank { "${yourMixSongs.size} songs" }
            gradientColors = listOf(Color(0xFF25484E), Color(0xFF1A3338), Color(0xFF112126))
            artUris = yourMixSongs.take(3).map { it.albumArtUriString }
            isActiveMix = currentSongId != null && yourMixSongs.any { it.id == currentSongId }
            onCardClick = onYourMixClick
            onCardLongClick = null
            onPlayAction = if (isActiveMix) onPlayPause else onPlayYourMix
            fallbackArtwork = { PulseRingsMixArtwork(modifier = Modifier.fillMaxSize()) }
        }
        is MornyeMixEntry.Pinned -> {
            val playlist = entry.pinned.playlist
            val baseColor = playlist.coverColorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.secondaryContainer
            eyebrow = "PLAYLIST"
            title = playlist.name
            val count = playlist.songIds.size
            subtitle = if (count == 1) "1 song" else "$count songs"
            gradientColors = listOf(
                lerp(baseColor, Color.Black, 0.25f),
                lerp(baseColor, Color.Black, 0.55f),
                lerp(baseColor, Color.Black, 0.80f)
            )
            artUris = buildList {
                if (!playlist.coverImageUri.isNullOrBlank()) {
                    add(playlist.coverImageUri)
                }
                entry.pinned.coverSongs.take(3).forEach { add(it.albumArtUriString) }
            }
            isActiveMix = currentSongId != null && playlist.songIds.contains(currentSongId)
            onCardClick = { onPinnedPlaylistClick(playlist) }
            onCardLongClick = { onPinnedPlaylistLongClick(playlist) }
            onPlayAction = if (isActiveMix) onPlayPause else { { onPlayPinnedPlaylist(playlist) } }
            fallbackArtwork = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.42f),
                        modifier = Modifier.size(64.dp)
                    )
                }
            }
        }
    }

    val shadeTop = gradientColors.last()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MornyeTotalHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(MornyeCardHeight)
                .then(cardClipModifier)
                .combinedClickable(
                    onClick = { if (isHeroProvider()) onCardClick() else onStripTap() },
                    onLongClick = onCardLongClick?.let { cb -> { if (isHeroProvider()) cb() } }
                )
        ) {
            MornyeMixCollageArtwork(
                artUris = artUris,
                gradientColors = gradientColors,
                fallback = fallbackArtwork
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.38f to Color.Transparent,
                            0.78f to shadeTop.copy(alpha = 0.84f),
                            1.0f to shadeTop.copy(alpha = 0.96f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(textLayerModifier)
                    .padding(start = 20.dp, bottom = 18.dp, end = 94.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        MornyePlayButton(
            style = buttonStyle,
            isActive = isActiveMix,
            isPlaying = isPlaying,
            enabled = true,
            contentDescription = if (isActiveMix && isPlaying) "Pause $title" else "Play $title",
            onClick = { if (isHeroProvider()) onPlayAction() else onStripTap() },
            modifier = playButtonModifier
        )
    }
}

/**
 * Mornye-inspired notched hero stage carousel for Favorites songs.
 * Always keeps Mornye's default 9-petal wavy cookie play/pause button in the bottom-right notch.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MornyeFavoritesStageSection(
    songs: ImmutableList<Song>,
    currentSongId: String?,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visibleSongs = remember(songs) { songs.take(20) }
    if (visibleSongs.isEmpty()) return

    val useTabletEdgeFade = LocalUseRedesignedTabletInterface.current || rememberIsTabletLayout()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val playBtnDiameterPx = with(density) { MornyePlayDiameter.toPx() }
    val cardHeightPx = with(density) { MornyeCardHeight.toPx() }
    val overhangPx = with(density) { MornyePlayOverhangBottom.toPx() }
    val minStripPx = with(density) { MornyeMinStripWidth.toPx() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OtoSectionHeader(
            title = stringResource(R.string.home_oto_favorites),
            onActionClick = onSeeAllClick
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val heroWidth = computeMornyeHeroWidthDp(maxWidth.value, visibleSongs.size).dp
            val heroPx = with(density) { heroWidth.toPx() }
            val notchedShape = remember(heroWidth) {
                MornyeStageNotchedShape(
                    cornerRadius = MornyeCardCorner,
                    playRadius = MornyePlayRadius,
                    playOverhangBottom = MornyePlayOverhangBottom,
                    notchGap = MornyeNotchGap,
                    minStripWidth = MornyeMinStripWidth,
                    heroWidth = heroWidth
                )
            }

            if (visibleSongs.size == 1) {
                val singleCardWidthPx = with(density) { (maxWidth - 32.dp).toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MornyeTotalHeight)
                        .padding(horizontal = 16.dp)
                ) {
                    MornyeFavoriteStageItem(
                        song = visibleSongs[0],
                        isCurrentSong = currentSongId == visibleSongs[0].id,
                        isPlaying = isPlaying,
                        cardClipModifier = Modifier.clip(notchedShape),
                        textLayerModifier = Modifier,
                        playButtonModifier = Modifier.offset {
                            IntOffset(
                                (singleCardWidthPx - playBtnDiameterPx).roundToInt(),
                                (cardHeightPx - playBtnDiameterPx + overhangPx).roundToInt()
                            )
                        },
                        isHeroProvider = { true },
                        onStripTap = {},
                        onPlayPause = onPlayPause,
                        onSongClick = onSongClick,
                        onSongLongClick = onSongLongClick
                    )
                }
            } else {
                val carouselState = rememberCarouselState { visibleSongs.size }
                val containerModifier = if (archEffectEnabled) {
                    Modifier
                        .fillMaxWidth()
                        .height(MornyeTotalHeight)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(MornyeCardCorner))
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(MornyeTotalHeight)
                        .padding(horizontal = 16.dp)
                        .horizontalEdgeFade(
                            enabled = useTabletEdgeFade,
                            fadeWidth = 20.dp,
                            startStrength = { if (carouselState.currentItem > 0 || carouselState.isScrollInProgress) 1f else 0f },
                            endStrength = {
                                if (visibleSongs.size > 1 && (carouselState.currentItem < visibleSongs.size - 1 || carouselState.isScrollInProgress)) {
                                    1f
                                } else {
                                    0f
                                }
                            }
                        )
                }

                HorizontalMultiBrowseCarousel(
                    state = carouselState,
                    preferredItemWidth = heroWidth,
                    itemSpacing = 8.dp,
                    minSmallItemWidth = 56.dp,
                    maxSmallItemWidth = 72.dp,
                    contentPadding = PaddingValues(0.dp),
                    modifier = containerModifier
                ) { index ->
                    val song = visibleSongs.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
                    val cardClipModifier = Modifier.maskClip(notchedShape)
                    val textLayerModifier = Modifier.graphicsLayer {
                        val maxSize = carouselItemDrawInfo.maxSize.coerceAtLeast(1f)
                        val frac = (carouselItemDrawInfo.size / maxSize).coerceIn(0f, 1f)
                        alpha = ((frac - 0.50f) / 0.30f).coerceIn(0f, 1f)
                        translationX = carouselItemDrawInfo.maskRect.left
                    }
                    val playButtonModifier = Modifier
                        .offset {
                            IntOffset(
                                (carouselItemDrawInfo.maskRect.right - playBtnDiameterPx).roundToInt(),
                                (cardHeightPx - playBtnDiameterPx + overhangPx).roundToInt()
                            )
                        }
                        .graphicsLayer {
                            val np = ((carouselItemDrawInfo.size - minStripPx) / (heroPx - minStripPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val btnScale = ((np - 0.12f) / 0.88f).coerceIn(0f, 1f)
                            scaleX = 0.6f + 0.4f * btnScale
                            scaleY = 0.6f + 0.4f * btnScale
                            alpha = btnScale
                        }
                    val isHeroProvider: () -> Boolean = {
                        val maxSize = carouselItemDrawInfo.maxSize.coerceAtLeast(1f)
                        carouselItemDrawInfo.size >= maxSize * 0.72f
                    }

                    MornyeFavoriteStageItem(
                        song = song,
                        isCurrentSong = currentSongId == song.id,
                        isPlaying = isPlaying,
                        cardClipModifier = cardClipModifier,
                        textLayerModifier = textLayerModifier,
                        playButtonModifier = playButtonModifier,
                        isHeroProvider = isHeroProvider,
                        onStripTap = { scope.launch { carouselState.animateScrollToItem(index) } },
                        onPlayPause = onPlayPause,
                        onSongClick = onSongClick,
                        onSongLongClick = onSongLongClick
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MornyeFavoriteStageItem(
    song: Song,
    isCurrentSong: Boolean,
    isPlaying: Boolean,
    cardClipModifier: Modifier,
    textLayerModifier: Modifier,
    playButtonModifier: Modifier,
    isHeroProvider: () -> Boolean,
    onStripTap: () -> Unit,
    onPlayPause: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MornyeTotalHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(MornyeCardHeight)
                .then(cardClipModifier)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .combinedClickable(
                    onClick = { if (isHeroProvider()) onSongClick(song) else onStripTap() },
                    onLongClick = { if (isHeroProvider()) onSongLongClick(song) }
                )
        ) {
            SmartImage(
                model = song.albumArtUriString,
                contentDescription = stringResource(R.string.cd_album_art_for_title, song.title),
                targetSize = OtoAlbumArtSize,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.38f to Color.Transparent,
                            0.78f to Color.Black.copy(alpha = 0.72f),
                            1.0f to Color.Black.copy(alpha = 0.90f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(textLayerModifier)
                    .padding(start = 20.dp, bottom = 18.dp, end = 94.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.displayArtist,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        MornyePlayButton(
            style = MornyePlayButtonStyle.WAVY_COOKIE_9,
            isActive = isCurrentSong,
            isPlaying = isPlaying,
            enabled = true,
            contentDescription = if (isCurrentSong && isPlaying) "Pause ${song.title}" else "Play ${song.title}",
            onClick = {
                if (isHeroProvider()) {
                    if (isCurrentSong) onPlayPause() else onSongClick(song)
                } else {
                    onStripTap()
                }
            },
            modifier = playButtonModifier
        )
    }
}

/**
 * Mornye-inspired notched hero stage carousel for Top Albums (enabled by default).
 * Uses Mornye's 9-petal wavy cookie play button in the bottom-right notch.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MornyeTopAlbumsStageSection(
    albums: ImmutableList<Album>,
    currentAlbumId: Long?,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onPlayAlbumClick: (Album) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visibleAlbums = remember(albums) { albums.take(16) }
    if (visibleAlbums.isEmpty()) return

    val useTabletEdgeFade = LocalUseRedesignedTabletInterface.current || rememberIsTabletLayout()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val playBtnDiameterPx = with(density) { MornyePlayDiameter.toPx() }
    val cardHeightPx = with(density) { MornyeCardHeight.toPx() }
    val overhangPx = with(density) { MornyePlayOverhangBottom.toPx() }
    val minStripPx = with(density) { MornyeMinStripWidth.toPx() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OtoSectionHeader(
            title = stringResource(R.string.home_oto_top_albums),
            onActionClick = onSeeAllClick
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val heroWidth = computeMornyeHeroWidthDp(maxWidth.value, visibleAlbums.size).dp
            val heroPx = with(density) { heroWidth.toPx() }
            val notchedShape = remember(heroWidth) {
                MornyeStageNotchedShape(
                    cornerRadius = MornyeCardCorner,
                    playRadius = MornyePlayRadius,
                    playOverhangBottom = MornyePlayOverhangBottom,
                    notchGap = MornyeNotchGap,
                    minStripWidth = MornyeMinStripWidth,
                    heroWidth = heroWidth
                )
            }

            if (visibleAlbums.size == 1) {
                val singleCardWidthPx = with(density) { (maxWidth - 32.dp).toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MornyeTotalHeight)
                        .padding(horizontal = 16.dp)
                ) {
                    MornyeTopAlbumStageItem(
                        album = visibleAlbums[0],
                        isCurrentAlbum = currentAlbumId == visibleAlbums[0].id,
                        isPlaying = isPlaying,
                        cardClipModifier = Modifier.clip(notchedShape),
                        textLayerModifier = Modifier,
                        playButtonModifier = Modifier.offset {
                            IntOffset(
                                (singleCardWidthPx - playBtnDiameterPx).roundToInt(),
                                (cardHeightPx - playBtnDiameterPx + overhangPx).roundToInt()
                            )
                        },
                        isHeroProvider = { true },
                        onStripTap = {},
                        onPlayPause = onPlayPause,
                        onAlbumClick = onAlbumClick,
                        onPlayAlbumClick = onPlayAlbumClick
                    )
                }
            } else {
                val carouselState = rememberCarouselState { visibleAlbums.size }
                val containerModifier = if (archEffectEnabled) {
                    Modifier
                        .fillMaxWidth()
                        .height(MornyeTotalHeight)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(MornyeCardCorner))
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(MornyeTotalHeight)
                        .padding(horizontal = 16.dp)
                        .horizontalEdgeFade(
                            enabled = useTabletEdgeFade,
                            fadeWidth = 20.dp,
                            startStrength = { if (carouselState.currentItem > 0 || carouselState.isScrollInProgress) 1f else 0f },
                            endStrength = {
                                if (visibleAlbums.size > 1 && (carouselState.currentItem < visibleAlbums.size - 1 || carouselState.isScrollInProgress)) {
                                    1f
                                } else {
                                    0f
                                }
                            }
                        )
                }

                HorizontalMultiBrowseCarousel(
                    state = carouselState,
                    preferredItemWidth = heroWidth,
                    itemSpacing = 8.dp,
                    minSmallItemWidth = 56.dp,
                    maxSmallItemWidth = 72.dp,
                    contentPadding = PaddingValues(0.dp),
                    modifier = containerModifier
                ) { index ->
                    val album = visibleAlbums.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
                    val cardClipModifier = Modifier.maskClip(notchedShape)
                    val textLayerModifier = Modifier.graphicsLayer {
                        val maxSize = carouselItemDrawInfo.maxSize.coerceAtLeast(1f)
                        val frac = (carouselItemDrawInfo.size / maxSize).coerceIn(0f, 1f)
                        alpha = ((frac - 0.50f) / 0.30f).coerceIn(0f, 1f)
                        translationX = carouselItemDrawInfo.maskRect.left
                    }
                    val playButtonModifier = Modifier
                        .offset {
                            IntOffset(
                                (carouselItemDrawInfo.maskRect.right - playBtnDiameterPx).roundToInt(),
                                (cardHeightPx - playBtnDiameterPx + overhangPx).roundToInt()
                            )
                        }
                        .graphicsLayer {
                            val np = ((carouselItemDrawInfo.size - minStripPx) / (heroPx - minStripPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            val btnScale = ((np - 0.12f) / 0.88f).coerceIn(0f, 1f)
                            scaleX = 0.6f + 0.4f * btnScale
                            scaleY = 0.6f + 0.4f * btnScale
                            alpha = btnScale
                        }
                    val isHeroProvider: () -> Boolean = {
                        val maxSize = carouselItemDrawInfo.maxSize.coerceAtLeast(1f)
                        carouselItemDrawInfo.size >= maxSize * 0.72f
                    }

                    MornyeTopAlbumStageItem(
                        album = album,
                        isCurrentAlbum = currentAlbumId == album.id,
                        isPlaying = isPlaying,
                        cardClipModifier = cardClipModifier,
                        textLayerModifier = textLayerModifier,
                        playButtonModifier = playButtonModifier,
                        isHeroProvider = isHeroProvider,
                        onStripTap = { scope.launch { carouselState.animateScrollToItem(index) } },
                        onPlayPause = onPlayPause,
                        onAlbumClick = onAlbumClick,
                        onPlayAlbumClick = onPlayAlbumClick
                    )
                }
            }
        }
    }
}

@Composable
private fun MornyeTopAlbumStageItem(
    album: Album,
    isCurrentAlbum: Boolean,
    isPlaying: Boolean,
    cardClipModifier: Modifier,
    textLayerModifier: Modifier,
    playButtonModifier: Modifier,
    isHeroProvider: () -> Boolean,
    onStripTap: () -> Unit,
    onPlayPause: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onPlayAlbumClick: (Album) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MornyeTotalHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(MornyeCardHeight)
                .then(cardClipModifier)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = { if (isHeroProvider()) onAlbumClick(album) else onStripTap() })
        ) {
            SmartImage(
                model = album.albumArtUriString,
                contentDescription = stringResource(R.string.cd_album_art_for_title, album.title),
                targetSize = OtoAlbumArtSize,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.38f to Color.Transparent,
                            0.78f to Color.Black.copy(alpha = 0.72f),
                            1.0f to Color.Black.copy(alpha = 0.90f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(textLayerModifier)
                    .padding(start = 20.dp, bottom = 18.dp, end = 94.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = album.artist,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        MornyePlayButton(
            style = MornyePlayButtonStyle.WAVY_COOKIE_9,
            isActive = isCurrentAlbum,
            isPlaying = isPlaying,
            enabled = true,
            contentDescription = if (isCurrentAlbum && isPlaying) "Pause ${album.title}" else "Play ${album.title}",
            onClick = {
                if (isHeroProvider()) {
                    if (isCurrentAlbum) onPlayPause() else onPlayAlbumClick(album)
                } else {
                    onStripTap()
                }
            },
            modifier = playButtonModifier
        )
    }
}
