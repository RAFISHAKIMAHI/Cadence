package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.data.model.Artist
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.presentation.components.subcomps.PlayingEqIcon
import com.lostf1sh.pixelplayeross.presentation.utils.LocalIsTabletSidePanelOpen
import com.lostf1sh.pixelplayeross.presentation.utils.LocalTabletHomeEdgeShadows
import com.lostf1sh.pixelplayeross.presentation.utils.LocalUseRedesignedTabletInterface
import com.lostf1sh.pixelplayeross.presentation.utils.rememberIsTabletLayout
import com.lostf1sh.pixelplayeross.ui.theme.LocalPixelPlayerDarkTheme
import com.lostf1sh.pixelplayeross.ui.theme.RoundedSans
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.collections.immutable.ImmutableList

private val OtoMixCardWidth = 190.dp
private val OtoMixCardHeight = 250.dp
private val OtoAlbumCardSize = 158.dp
private val OtoArtistAvatarSize = 144.dp
private val OtoCompactArtSize = Size(240, 240)
internal val OtoAlbumArtSize = Size(420, 420)
internal const val OTO_TOP_ALBUM_BANNER_HEIGHT_DP = 158f

@Composable
private fun rememberHomeEdgeShadowState(): Triple<Boolean, Boolean, Color> {
    val edgeShadows = LocalTabletHomeEdgeShadows.current
    val isSidePanelOpen = LocalIsTabletSidePanelOpen.current
    val isDark = LocalPixelPlayerDarkTheme.current
    val showLeft = edgeShadows.leftEnabled
    val showRight = edgeShadows.rightEnabled && isSidePanelOpen
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.14f)
    return Triple(showLeft, showRight, shadowColor)
}

internal fun computeTopAlbumBannerWidthDp(availableWidthDp: Float): Float {
    if (availableWidthDp <= 0f) return 286f
    return when {
        availableWidthDp < 520f -> (availableWidthDp - 84f).coerceIn(248f, 324f)
        else -> minOf(310f, availableWidthDp * 0.48f).coerceAtLeast(276f)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberExpressivePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Float {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "homeExpressivePressScale"
    )
    return scale
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberExpressiveCornerRadius(
    interactionSource: MutableInteractionSource,
    idleCorner: Dp,
    pressedCorner: Dp
): Dp {
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed) pressedCorner else idleCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "homeExpressiveCornerRadius"
    )
    return corner
}

internal data class ExpressiveEdgeTransform(
    val scale: Float,
    val alpha: Float,
    val pivotX: Float,
    val pivotY: Float
)

internal fun computeExpressiveEdgeTransform(
    itemOffset: Int,
    itemSize: Int,
    viewportStart: Int,
    viewportEnd: Int,
    isCircular: Boolean
): ExpressiveEdgeTransform {
    if (itemSize <= 0) return ExpressiveEdgeTransform(1f, 1f, 0.5f, 0.5f)
    val itemEnd = itemOffset + itemSize
    val visibleStart = maxOf(itemOffset, viewportStart)
    val visibleEnd = minOf(itemEnd, viewportEnd)
    val visibleFraction = ((visibleEnd - visibleStart).toFloat() / itemSize.toFloat()).coerceIn(0f, 1f)
    if (visibleFraction >= 0.995f) return ExpressiveEdgeTransform(1f, 1f, 0.5f, 0.5f)

    val isExitingLeading = itemOffset < viewportStart
    val isExitingTrailing = itemEnd > viewportEnd
    val pivotX = when {
        isExitingLeading && !isExitingTrailing -> if (isCircular) 0.88f else 0.92f
        isExitingTrailing && !isExitingLeading -> if (isCircular) 0.12f else 0.08f
        else -> 0.5f
    }
    val pivotY = if (isCircular) 0.40f else 0.45f
    val eased = visibleFraction * visibleFraction * (3f - 2f * visibleFraction)

    return if (isCircular) {
        ExpressiveEdgeTransform(
            scale = 0.16f + 0.84f * eased,
            alpha = ((visibleFraction - 0.06f) / 0.58f).coerceIn(0f, 1f),
            pivotX = pivotX,
            pivotY = pivotY
        )
    } else {
        ExpressiveEdgeTransform(
            scale = 0.52f + 0.48f * eased,
            alpha = ((visibleFraction - 0.08f) / 0.54f).coerceIn(0f, 1f),
            pivotX = pivotX,
            pivotY = pivotY
        )
    }
}

private fun Modifier.expressiveEdgeShrink(
    listState: LazyListState,
    itemKey: Any,
    enabled: Boolean,
    isCircular: Boolean
): Modifier {
    if (!enabled) return this
    return this.graphicsLayer {
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
            ?: return@graphicsLayer
        val transform = computeExpressiveEdgeTransform(
            itemOffset = itemInfo.offset,
            itemSize = itemInfo.size,
            viewportStart = layoutInfo.viewportStartOffset,
            viewportEnd = layoutInfo.viewportEndOffset,
            isCircular = isCircular
        )
        scaleX = transform.scale
        scaleY = transform.scale
        alpha = transform.alpha
        transformOrigin = TransformOrigin(transform.pivotX, transform.pivotY)
    }
}

/**
 * Title-style Home header matching Songs/Playlists/Folders:
 * bold "Music" title on the left, circular action buttons on the right.
 */
@Composable
fun OtoHomeTitleHeader(
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAudioOutputClick: () -> Unit,
    modifier: Modifier = Modifier,
    showMenuButton: Boolean = true,
    isWideAdaptive: Boolean = false,
    isCompactHeight: Boolean = false
) {
    val buttonSize = if (isWideAdaptive) 40.dp else 44.dp
    val iconSize = if (isWideAdaptive) 20.dp else 22.dp
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Music",
            fontFamily = RoundedSans,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            fontSize = when {
                !isWideAdaptive -> 34.sp
                isCompactHeight -> 25.sp
                else -> 29.sp
            },
            letterSpacing = if (!isWideAdaptive) 0.5.sp else 0.2.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (!isWideAdaptive) 6.dp else 0.dp)
        )
        FilledIconButton(
            onClick = onAudioOutputClick,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.size(buttonSize)
        ) {
            Icon(
                imageVector = Icons.Rounded.Speaker,
                contentDescription = stringResource(R.string.player_audio_output_title),
                modifier = Modifier.size(iconSize)
            )
        }
        FilledIconButton(
            onClick = onSearchClick,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.size(buttonSize)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search),
                modifier = Modifier.size(iconSize)
            )
        }
        if (showMenuButton) {
            FilledIconButton(
                onClick = onMenuClick,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.size(buttonSize)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.sidebar_open),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Pill search bar on the left with two separate circular action buttons on the right
 * ([Speaker] and [3-bar Menu] in portrait), matching the normal circular icon style.
 */
@Composable
fun OtoHomeSearchBar(
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAudioOutputClick: () -> Unit,
    modifier: Modifier = Modifier,
    showMenuButton: Boolean = true,
    horizontalPadding: Dp = 16.dp,
    barHeight: Dp = MiniPlayerHeight
) {
    val effectiveHeight = minOf(barHeight, 52.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val searchInteraction = remember { MutableInteractionSource() }
        val searchScale = rememberExpressivePressScale(searchInteraction, pressedScale = 0.97f)
        val searchCorner = rememberExpressiveCornerRadius(searchInteraction, idleCorner = 26.dp, pressedCorner = 16.dp)
        val searchShape = RoundedCornerShape(searchCorner)
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(effectiveHeight)
                .graphicsLayer {
                    scaleX = searchScale
                    scaleY = searchScale
                }
                .clip(searchShape)
                .clickable(
                    interactionSource = searchInteraction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onSearchClick
                ),
            shape = searchShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.home_oto_search_placeholder),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        FilledIconButton(
            onClick = onAudioOutputClick,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.size(effectiveHeight)
        ) {
            Icon(
                imageVector = Icons.Rounded.Speaker,
                contentDescription = stringResource(R.string.player_audio_output_title),
                modifier = Modifier.size(21.dp)
            )
        }
        if (showMenuButton) {
            FilledIconButton(
                onClick = onMenuClick,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.size(effectiveHeight)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.sidebar_open),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Four quick-action shortcuts:
 * History, Favorites, Most played, and Shuffle.
 * Uses compact horizontal chips when [compactChips] is true (landscape phone & tablet).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OtoQuickActionsRow(
    onHistoryClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onMostPlayedClick: () -> Unit,
    onMostPlayedLongClick: () -> Unit,
    onShuffleClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactChips: Boolean = false
) {
    val isDark = LocalPixelPlayerDarkTheme.current

    val historyBg = if (isDark) Color(0xFF193152) else Color(0xFFDCE8FF)
    val historyIcon = if (isDark) Color(0xFF8AB4F8) else Color(0xFF1A4B94)

    val favoritesBg = if (isDark) Color(0xFF4D1D34) else Color(0xFFFCE0EC)
    val favoritesIcon = if (isDark) Color(0xFFF48FB1) else Color(0xFFA3245C)

    val mostPlayedBg = if (isDark) Color(0xFF44340C) else Color(0xFFFFF0C2)
    val mostPlayedIcon = if (isDark) Color(0xFFFFD54F) else Color(0xFF8A6100)

    val shuffleBg = if (isDark) Color(0xFF0F4636) else Color(0xFFD2F5E7)
    val shuffleIcon = if (isDark) Color(0xFF69F0AE) else Color(0xFF0B6B4F)

    if (compactChips) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OtoQuickActionCompactChip(
                label = stringResource(R.string.home_oto_action_history),
                icon = Icons.Rounded.History,
                containerColor = historyBg,
                iconTint = historyIcon,
                onClick = onHistoryClick,
                modifier = Modifier.weight(1f)
            )
            OtoQuickActionCompactChip(
                label = stringResource(R.string.home_oto_action_favorites),
                icon = Icons.Rounded.FavoriteBorder,
                containerColor = favoritesBg,
                iconTint = favoritesIcon,
                onClick = onFavoritesClick,
                modifier = Modifier.weight(1f)
            )
            OtoQuickActionCompactChip(
                label = stringResource(R.string.home_oto_action_most_played),
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                containerColor = mostPlayedBg,
                iconTint = mostPlayedIcon,
                onClick = onMostPlayedClick,
                onLongClick = onMostPlayedLongClick,
                modifier = Modifier.weight(1f)
            )
            OtoQuickActionCompactChip(
                label = stringResource(R.string.home_oto_action_shuffle),
                icon = Icons.Rounded.Shuffle,
                containerColor = shuffleBg,
                iconTint = shuffleIcon,
                onClick = onShuffleClick,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OtoQuickActionItem(
            label = stringResource(R.string.home_oto_action_history),
            icon = Icons.Rounded.History,
            containerColor = historyBg,
            iconTint = historyIcon,
            onClick = onHistoryClick,
            modifier = Modifier.weight(1f)
        )
        OtoQuickActionItem(
            label = stringResource(R.string.home_oto_action_favorites),
            icon = Icons.Rounded.FavoriteBorder,
            containerColor = favoritesBg,
            iconTint = favoritesIcon,
            onClick = onFavoritesClick,
            modifier = Modifier.weight(1f)
        )
        OtoQuickActionItem(
            label = stringResource(R.string.home_oto_action_most_played),
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            containerColor = mostPlayedBg,
            iconTint = mostPlayedIcon,
            onClick = onMostPlayedClick,
            onLongClick = onMostPlayedLongClick,
            modifier = Modifier.weight(1f)
        )
        OtoQuickActionItem(
            label = stringResource(R.string.home_oto_action_shuffle),
            icon = Icons.Rounded.Shuffle,
            containerColor = shuffleBg,
            iconTint = shuffleIcon,
            onClick = onShuffleClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OtoQuickActionCompactChip(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberExpressivePressScale(interactionSource, pressedScale = 0.94f)
    val corner = rememberExpressiveCornerRadius(interactionSource, idleCorner = 22.dp, pressedCorner = 12.dp)
    val shape = RoundedCornerShape(corner)
    Surface(
        modifier = modifier
            .height(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = shape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = iconTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OtoQuickActionItem(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberExpressivePressScale(interactionSource, pressedScale = 0.91f)
    val corner = rememberExpressiveCornerRadius(interactionSource, idleCorner = 28.dp, pressedCorner = 16.dp)
    val shape = RoundedCornerShape(corner)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick,
                    onLongClick = onLongClick
                ),
            shape = shape,
            color = containerColor
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

data class PinnedHomePlaylistCard(
    val playlist: com.lostf1sh.pixelplayeross.data.model.Playlist,
    val coverSongs: ImmutableList<Song>
)

private sealed interface FeaturedMixEntry {
    data object TimeOfDay : FeaturedMixEntry
    data object Rediscover : FeaturedMixEntry
    data object YourMix : FeaturedMixEntry
    data class Pinned(val pinned: PinnedHomePlaylistCard) : FeaturedMixEntry
}

/**
 * Horizontal carousel of tall gradient mix cards:
 * Time-of-day Mix (with live analog clock artwork), Rediscover (with vinyl artwork), Your Mix,
 * followed by any user-pinned playlists in the exact same tall rounded card shape.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtoFeaturedMixesCarousel(
    hasDailyMix: Boolean,
    hasRediscover: Boolean,
    hasYourMix: Boolean,
    onTimeOfDayMixClick: () -> Unit,
    onRediscoverClick: () -> Unit,
    onYourMixClick: () -> Unit,
    pinnedPlaylists: ImmutableList<PinnedHomePlaylistCard> = kotlinx.collections.immutable.persistentListOf(),
    onPinnedPlaylistClick: (com.lostf1sh.pixelplayeross.data.model.Playlist) -> Unit = {},
    onPinnedPlaylistLongClick: (com.lostf1sh.pixelplayeross.data.model.Playlist) -> Unit = {},
    cardWidth: Dp = OtoMixCardWidth,
    archEffectEnabled: Boolean = false,
    expressiveCarouselEnabled: Boolean = true,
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

    val entries = remember(hasDailyMix, hasRediscover, hasYourMix, pinnedPlaylists) {
        buildList {
            if (hasDailyMix) add(FeaturedMixEntry.TimeOfDay)
            if (hasRediscover) add(FeaturedMixEntry.Rediscover)
            if (hasYourMix) add(FeaturedMixEntry.YourMix)
            pinnedPlaylists.forEach { add(FeaturedMixEntry.Pinned(it)) }
        }
    }

    val (showLeftShadow, showRightShadow, edgeShadowColor) = rememberHomeEdgeShadowState()
    if (expressiveCarouselEnabled && entries.size >= 2) {
        val carouselState = rememberCarouselState { entries.size }
        val carouselShape = RoundedCornerShape(28.dp)
        val containerModifier = if (archEffectEnabled) {
            modifier
                .fillMaxWidth()
                .height(OtoMixCardHeight)
                .padding(horizontal = 16.dp)
                .clip(carouselShape)
        } else {
            modifier
                .fillMaxWidth()
                .height(OtoMixCardHeight)
                .horizontalEdgeLightShadow(
                    enabled = showLeftShadow || showRightShadow,
                    shadowColor = edgeShadowColor,
                    shadowWidth = 18.dp,
                    startStrength = { if (showLeftShadow && (carouselState.currentItem > 0 || carouselState.isScrollInProgress)) 1f else 0f },
                    endStrength = {
                        if (showRightShadow && entries.size > 1 && (carouselState.currentItem < entries.size - 1 || carouselState.isScrollInProgress)) {
                            1f
                        } else {
                            0f
                        }
                    }
                )
        }

        HorizontalMultiBrowseCarousel(
            state = carouselState,
            preferredItemWidth = maxOf(cardWidth + 56.dp, 248.dp),
            itemSpacing = 12.dp,
            contentPadding = if (archEffectEnabled) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp),
            modifier = containerModifier
        ) { index ->
            val entry = entries.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
            val textLayerModifier = Modifier.graphicsLayer {
                val maxSize = carouselItemDrawInfo.maxSize
                val frac = if (maxSize > 0f) (carouselItemDrawInfo.size / maxSize).coerceIn(0f, 1f) else 1f
                alpha = ((frac - 0.55f) / 0.27f).coerceIn(0f, 1f)
                translationX = carouselItemDrawInfo.maskRect.left
            }
            val slotModifier = Modifier
                .fillMaxSize()
                .maskClip(carouselShape)

            when (entry) {
                FeaturedMixEntry.TimeOfDay -> OtoEditorialMixCard(
                    eyebrow = stringResource(R.string.home_oto_mix_for_this_hour),
                    title = stringResource(timeOfDayTitleRes),
                    gradientColors = listOf(
                        Color(0xFF5D3C36),
                        Color(0xFF422824),
                        Color(0xFF261716)
                    ),
                    accentColor = Color(0xFFEBCBC5),
                    onClick = onTimeOfDayMixClick,
                    cardWidth = cardWidth,
                    cardModifier = slotModifier,
                    textLayerModifier = textLayerModifier,
                    artwork = {
                        ClockMixArtwork(
                            hour = currentTime.hour,
                            minute = currentTime.minute,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                )
                FeaturedMixEntry.Rediscover -> OtoEditorialMixCard(
                    eyebrow = stringResource(R.string.home_oto_mix_from_your_past),
                    title = stringResource(R.string.home_oto_mix_rediscover),
                    gradientColors = listOf(
                        Color(0xFF493B5B),
                        Color(0xFF322741),
                        Color(0xFF1C1626)
                    ),
                    accentColor = Color(0xFFD9CBEB),
                    onClick = onRediscoverClick,
                    cardWidth = cardWidth,
                    cardModifier = slotModifier,
                    textLayerModifier = textLayerModifier,
                    artwork = {
                        VinylMixArtwork(modifier = Modifier.fillMaxSize())
                    }
                )
                FeaturedMixEntry.YourMix -> OtoEditorialMixCard(
                    eyebrow = stringResource(R.string.home_oto_mix_made_for_you),
                    title = stringResource(R.string.home_oto_mix_your_mix),
                    gradientColors = listOf(
                        Color(0xFF25484E),
                        Color(0xFF1A3338),
                        Color(0xFF112126)
                    ),
                    accentColor = Color(0xFFBEE3E8),
                    onClick = onYourMixClick,
                    cardWidth = cardWidth,
                    cardModifier = slotModifier,
                    textLayerModifier = textLayerModifier,
                    artwork = {
                        PulseRingsMixArtwork(modifier = Modifier.fillMaxSize())
                    }
                )
                is FeaturedMixEntry.Pinned -> OtoPinnedPlaylistMixCard(
                    pinned = entry.pinned,
                    cardWidth = cardWidth,
                    cardModifier = slotModifier,
                    textLayerModifier = textLayerModifier,
                    onClick = { onPinnedPlaylistClick(entry.pinned.playlist) },
                    onLongClick = { onPinnedPlaylistLongClick(entry.pinned.playlist) }
                )
            }
        }
        return
    }

    val listState = rememberLazyListState()
    val rowModifier = if (archEffectEnabled) {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(28.dp))
    } else {
        modifier
            .fillMaxWidth()
            .horizontalEdgeLightShadow(
                showStartShadow = showLeftShadow,
                showEndShadow = showRightShadow,
                listState = listState,
                shadowColor = edgeShadowColor,
                shadowWidth = 18.dp
            )
    }

    LazyRow(
        state = listState,
        modifier = rowModifier,
        contentPadding = if (archEffectEnabled) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (hasDailyMix) {
            item(key = "oto_mix_time_of_day", contentType = "oto_mix_card") {
                OtoEditorialMixCard(
                    eyebrow = stringResource(R.string.home_oto_mix_for_this_hour),
                    title = stringResource(timeOfDayTitleRes),
                    gradientColors = listOf(
                        Color(0xFF5D3C36),
                        Color(0xFF422824),
                        Color(0xFF261716)
                    ),
                    accentColor = Color(0xFFEBCBC5),
                    onClick = onTimeOfDayMixClick,
                    cardWidth = cardWidth,
                    artwork = {
                        ClockMixArtwork(
                            hour = currentTime.hour,
                            minute = currentTime.minute,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                )
            }
        }

        if (hasRediscover) {
            item(key = "oto_mix_rediscover", contentType = "oto_mix_card") {
                OtoEditorialMixCard(
                    eyebrow = stringResource(R.string.home_oto_mix_from_your_past),
                    title = stringResource(R.string.home_oto_mix_rediscover),
                    gradientColors = listOf(
                        Color(0xFF493B5B),
                        Color(0xFF322741),
                        Color(0xFF1C1626)
                    ),
                    accentColor = Color(0xFFD9CBEB),
                    onClick = onRediscoverClick,
                    cardWidth = cardWidth,
                    artwork = {
                        VinylMixArtwork(modifier = Modifier.fillMaxSize())
                    }
                )
            }
        }

        if (hasYourMix) {
            item(key = "oto_mix_your_mix", contentType = "oto_mix_card") {
                OtoEditorialMixCard(
                    eyebrow = stringResource(R.string.home_oto_mix_made_for_you),
                    title = stringResource(R.string.home_oto_mix_your_mix),
                    gradientColors = listOf(
                        Color(0xFF25484E),
                        Color(0xFF1A3338),
                        Color(0xFF112126)
                    ),
                    accentColor = Color(0xFFBEE3E8),
                    onClick = onYourMixClick,
                    cardWidth = cardWidth,
                    artwork = {
                        PulseRingsMixArtwork(modifier = Modifier.fillMaxSize())
                    }
                )
            }
        }

        items(
            items = pinnedPlaylists,
            key = { "oto_pinned_playlist_${it.playlist.id}" },
            contentType = { "oto_pinned_playlist_card" }
        ) { pinned ->
            OtoPinnedPlaylistMixCard(
                pinned = pinned,
                cardWidth = cardWidth,
                onClick = { onPinnedPlaylistClick(pinned.playlist) },
                onLongClick = { onPinnedPlaylistLongClick(pinned.playlist) }
            )
        }
    }
}

private fun scallopedPolygonShape(lobes: Int, amplitudeFraction: Float = 0.085f): GenericShape =
    GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = minOf(cx, cy) * (1f - amplitudeFraction)
        val amp = minOf(cx, cy) * amplitudeFraction
        val steps = lobes * 12
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
            val r = baseRadius + amp * cos(lobes * theta)
            val x = cx + r * cos(theta)
            val y = cy + r * sin(theta)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

private val ExpressiveScallop12Shape = scallopedPolygonShape(lobes = 12, amplitudeFraction = 0.065f)
private val ExpressiveClover4Shape = scallopedPolygonShape(lobes = 4, amplitudeFraction = 0.14f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OtoPinnedPlaylistMixCard(
    pinned: PinnedHomePlaylistCard,
    cardWidth: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    cardModifier: Modifier? = null,
    textLayerModifier: Modifier = Modifier
) {
    val playlist = pinned.playlist
    val hasCustomCover = remember(playlist.coverImageUri, playlist.coverColorArgb, playlist.coverIconName) {
        !playlist.coverImageUri.isNullOrBlank() || playlist.coverColorArgb != null || !playlist.coverIconName.isNullOrBlank()
    }
    val hashSeed = remember(playlist.id, playlist.name) {
        ((playlist.id.hashCode() * 31) xor playlist.name.hashCode()) and Int.MAX_VALUE
    }
    val paletteIndex = hashSeed % 6
    val layoutVariant = (hashSeed / 6) % 4

    val gradientColors = remember(paletteIndex, playlist.coverColorArgb) {
        val customArgb = playlist.coverColorArgb
        if (customArgb != null) {
            val base = Color(customArgb)
            listOf(
                lerp(base, Color.Black, 0.25f),
                lerp(base, Color.Black, 0.55f),
                lerp(base, Color.Black, 0.78f)
            )
        } else {
            when (paletteIndex) {
                0 -> listOf(Color(0xFF28536B), Color(0xFF1B3A4B), Color(0xFF10222D)) // Deep Ocean
                1 -> listOf(Color(0xFF6B3A4E), Color(0xFF4B2635), Color(0xFF2B151E)) // Berry Plum
                2 -> listOf(Color(0xFF2D5B47), Color(0xFF1E3F31), Color(0xFF11261D)) // Forest Sage
                3 -> listOf(Color(0xFF6A4C2A), Color(0xFF49341C), Color(0xFF2A1D10)) // Warm Amber
                4 -> listOf(Color(0xFF464270), Color(0xFF2F2C4E), Color(0xFF1B192E)) // Indigo Dusk
                else -> listOf(Color(0xFF683E35), Color(0xFF492A23), Color(0xFF2B1713)) // Terracotta
            }
        }
    }
    val accentColor = remember(paletteIndex, playlist.coverColorArgb) {
        val customArgb = playlist.coverColorArgb
        if (customArgb != null) {
            lerp(Color(customArgb), Color.White, 0.65f)
        } else {
            when (paletteIndex) {
                0 -> Color(0xFFBFE6FA)
                1 -> Color(0xFFF6C7DA)
                2 -> Color(0xFFBDF0D8)
                3 -> Color(0xFFF7DEB7)
                4 -> Color(0xFFD5D1FF)
                else -> Color(0xFFF8CFC5)
            }
        }
    }
    val uniqueArts = remember(pinned.coverSongs) {
        pinned.coverSongs.mapNotNull { it.albumArtUriString?.takeIf(String::isNotBlank) }.distinct().take(4)
    }
    val songCount = playlist.songIds.size

    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberExpressivePressScale(interactionSource, pressedScale = 0.96f)
    val cardCorner = rememberExpressiveCornerRadius(interactionSource, idleCorner = 28.dp, pressedCorner = 18.dp)
    val dynamicCardShape = RoundedCornerShape(cardCorner)

    val baseModifier = cardModifier ?: Modifier
        .width(cardWidth)
        .height(OtoMixCardHeight)
        .clip(dynamicCardShape)

    Box(
        modifier = baseModifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .background(
                brush = Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        // Soft M3 Expressive organic glow behind artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.30f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width * 0.78f, size.height * 0.30f)
            )
        }

        if (hasCustomCover) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp)
                    .size(116.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                PlaylistCover(
                    playlist = playlist,
                    playlistSongs = pinned.coverSongs,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else if (uniqueArts.isEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp)
                    .size(108.dp)
                    .clip(if (layoutVariant % 2 == 0) ExpressiveScallop12Shape else ExpressiveClover4Shape)
                    .background(accentColor.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(44.dp)
                )
            }
        } else {
            ExpressiveHomePlaylistArt(
                arts = uniqueArts,
                layoutVariant = layoutVariant,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(126.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.48f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.46f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .then(textLayerModifier)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = if (songCount == 1) "1 SONG" else "$songCount SONGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor.copy(alpha = 0.94f),
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 26.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpressiveHomePlaylistArt(
    arts: List<String>,
    layoutVariant: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val art0 = arts[0]
    val art1 = arts.getOrElse(1) { art0 }
    val art2 = arts.getOrElse(2) { art1 }

    Box(modifier = modifier) {
        when (layoutVariant) {
            // Variant 0: Tilted fanned card stack
            0 -> {
                if (arts.size >= 3) {
                    SmartImage(
                        model = art2,
                        contentDescription = null,
                        targetSize = OtoCompactArtSize,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = 4.dp, y = 14.dp)
                            .size(72.dp)
                            .graphicsLayer { rotationZ = -12f }
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
                if (arts.size >= 2) {
                    SmartImage(
                        model = art1,
                        contentDescription = null,
                        targetSize = OtoCompactArtSize,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-2).dp, y = (-4).dp)
                            .size(74.dp)
                            .graphicsLayer { rotationZ = 10f }
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
                SmartImage(
                    model = art0,
                    contentDescription = null,
                    targetSize = OtoCompactArtSize,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(84.dp)
                        .graphicsLayer { rotationZ = -2f }
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            // Variant 1: M3 Expressive 12-petal scalloped hero + circular satellite
            1 -> {
                SmartImage(
                    model = art0,
                    contentDescription = null,
                    targetSize = OtoCompactArtSize,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(104.dp)
                        .clip(ExpressiveScallop12Shape)
                )
                if (arts.size >= 2) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = 4.dp, y = (-2).dp)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.30f))
                            .padding(3.dp)
                    ) {
                        SmartImage(
                            model = art1,
                            contentDescription = null,
                            targetSize = OtoCompactArtSize,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // Variant 2: Staggered diagonal M3 capsule pills
            2 -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmartImage(
                        model = art2,
                        contentDescription = null,
                        targetSize = OtoCompactArtSize,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset(y = 10.dp)
                            .width(34.dp)
                            .height(84.dp)
                            .clip(CircleShape)
                    )
                    SmartImage(
                        model = art0,
                        contentDescription = null,
                        targetSize = OtoCompactArtSize,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset(y = (-8).dp)
                            .width(38.dp)
                            .height(104.dp)
                            .clip(CircleShape)
                    )
                    SmartImage(
                        model = art1,
                        contentDescription = null,
                        targetSize = OtoCompactArtSize,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset(y = 6.dp)
                            .width(34.dp)
                            .height(88.dp)
                            .clip(CircleShape)
                    )
                }
            }

            // Variant 3: Asymmetric clover + circle + rounded-square trio
            else -> {
                SmartImage(
                    model = art0,
                    contentDescription = null,
                    targetSize = OtoCompactArtSize,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(86.dp)
                        .clip(ExpressiveClover4Shape)
                )
                if (arts.size >= 2) {
                    SmartImage(
                        model = art1,
                        contentDescription = null,
                        targetSize = OtoCompactArtSize,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = 2.dp, y = (-4).dp)
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
                if (arts.size >= 3) {
                    SmartImage(
                        model = art2,
                        contentDescription = null,
                        targetSize = OtoCompactArtSize,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-6).dp, y = 0.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}

/**
 * Clean bottom sheet for reordering or unpinning pinned Home playlist cards.
 * Opened from the Playlists 3-dot menu / Playlist Detail menu so Home stays uncluttered.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderPinnedHomePlaylistsSheet(
    pinnedPlaylists: List<com.lostf1sh.pixelplayeross.data.model.Playlist>,
    onReorder: (List<String>) -> Unit,
    onUnpin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Reorder pinned Home cards",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Move pinned playlists up or down to change their order in the Home cards carousel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))

            if (pinnedPlaylists.isEmpty()) {
                Text(
                    text = "No playlists are pinned to Home yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        count = pinnedPlaylists.size,
                        key = { index -> pinnedPlaylists[index].id }
                    ) { index ->
                        val playlist = pinnedPlaylists[index]
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (playlist.songIds.size == 1) "1 song" else "${playlist.songIds.size} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    enabled = index > 0,
                                    onClick = {
                                        val ids = pinnedPlaylists.map { it.id }.toMutableList()
                                        java.util.Collections.swap(ids, index, index - 1)
                                        onReorder(ids)
                                    }
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Move up"
                                    )
                                }
                                IconButton(
                                    enabled = index < pinnedPlaylists.lastIndex,
                                    onClick = {
                                        val ids = pinnedPlaylists.map { it.id }.toMutableList()
                                        java.util.Collections.swap(ids, index, index + 1)
                                        onReorder(ids)
                                    }
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Move down"
                                    )
                                }
                                IconButton(onClick = { onUnpin(playlist.id) }) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Rounded.Close,
                                        contentDescription = "Unpin from Home",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OtoEditorialMixCard(
    eyebrow: String,
    title: String,
    gradientColors: List<Color>,
    accentColor: Color,
    onClick: () -> Unit,
    cardWidth: Dp,
    cardModifier: Modifier? = null,
    textLayerModifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberExpressivePressScale(interactionSource, pressedScale = 0.96f)
    val cardCorner = rememberExpressiveCornerRadius(interactionSource, idleCorner = 24.dp, pressedCorner = 16.dp)
    val cardShape = RoundedCornerShape(cardCorner)
    val baseModifier = cardModifier ?: Modifier
        .width(cardWidth)
        .height(OtoMixCardHeight)
        .clip(cardShape)
    Box(
        modifier = baseModifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .background(
                brush = Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        artwork()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.52f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.34f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(textLayerModifier)
                .padding(start = 18.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        letterSpacing = 1.15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = accentColor.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildScallopedPath(
    center: Offset,
    baseRadius: Float,
    amplitude: Float,
    lobes: Int,
    rotationRad: Float = 0f
): Path {
    val path = Path()
    val steps = lobes * 14
    for (i in 0..steps) {
        val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
        val r = baseRadius + amplitude * cos(lobes * theta)
        val angle = theta + rotationRad
        val x = center.x + r * cos(angle)
        val y = center.y + r * sin(angle)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
internal fun ClockMixArtwork(
    hour: Int,
    minute: Int,
    modifier: Modifier = Modifier
) {
    // Material 3 Expressive 12-petal scalloped cookie clock with live hands
    Canvas(modifier = modifier) {
        val baseRadius = size.width * 0.37f
        val center = Offset(size.width * 0.74f, size.height * 0.34f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55FFB8A8), Color.Transparent),
                center = center,
                radius = baseRadius * 1.65f
            ),
            radius = baseRadius * 1.65f,
            center = center
        )

        val outerScallop = buildScallopedPath(
            center = center,
            baseRadius = baseRadius,
            amplitude = baseRadius * 0.085f,
            lobes = 12
        )
        drawPath(
            path = outerScallop,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE5DF), Color(0xFFF3BEB3), Color(0xFFD69386)),
                start = Offset(center.x - baseRadius, center.y - baseRadius),
                end = Offset(center.x + baseRadius, center.y + baseRadius)
            )
        )

        // Recessed inner tonal dial
        drawCircle(
            color = Color(0x3048231D),
            radius = baseRadius * 0.78f,
            center = center
        )

        // Bold cardinal pill ticks (12, 3, 6, 9) and subtle intermediate dots
        val markerRadius = baseRadius * 0.65f
        val markerColor = Color(0xFF4A2520)
        for (i in 0 until 12) {
            val angleDeg = i * 30f - 90f
            val rad = angleDeg * PI.toFloat() / 180f
            val pt = Offset(
                x = center.x + cos(rad) * markerRadius,
                y = center.y + sin(rad) * markerRadius
            )
            if (i % 3 == 0) {
                rotate(degrees = angleDeg + 90f, pivot = pt) {
                    drawRoundRect(
                        color = markerColor.copy(alpha = 0.75f),
                        topLeft = Offset(pt.x - 2.2.dp.toPx(), pt.y - 5.dp.toPx()),
                        size = ComposeSize(4.4.dp.toPx(), 10.dp.toPx()),
                        cornerRadius = CornerRadius(2.2.dp.toPx(), 2.2.dp.toPx())
                    )
                }
            } else {
                drawCircle(
                    color = markerColor.copy(alpha = 0.35f),
                    radius = 1.6.dp.toPx(),
                    center = pt
                )
            }
        }

        // Expressive chunky hands reflecting live local time
        val hourRad = (((hour % 12) + minute / 60f) * 30f - 90f) * PI.toFloat() / 180f
        val minuteRad = (minute * 6f - 90f) * PI.toFloat() / 180f

        drawLine(
            color = Color(0xFF3E1C17),
            start = center,
            end = Offset(
                x = center.x + cos(hourRad) * baseRadius * 0.42f,
                y = center.y + sin(hourRad) * baseRadius * 0.42f
            ),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF6B2D24),
            start = center,
            end = Offset(
                x = center.x + cos(minuteRad) * baseRadius * 0.60f,
                y = center.y + sin(minuteRad) * baseRadius * 0.60f
            ),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFFFF4F1),
            radius = 5.dp.toPx(),
            center = center
        )
        drawCircle(
            color = Color(0xFF3E1C17),
            radius = 2.4.dp.toPx(),
            center = center
        )
    }
}

@Composable
internal fun VinylMixArtwork(modifier: Modifier = Modifier) {
    // Clean circular vinyl/CD emblem with segmented groove arcs and seated tonearm
    Canvas(modifier = modifier) {
        val baseRadius = size.width * 0.44f
        val center = Offset(size.width * 0.80f, size.height * 0.40f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x50D9BEFF), Color.Transparent),
                center = center,
                radius = baseRadius * 1.55f
            ),
            radius = baseRadius * 1.55f,
            center = center
        )

        // Clean circular outer rim (replaces scalloped flower shape)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFEDE0FF), Color(0xFFCBB1F2), Color(0xFF9E7FD1)),
                start = Offset(center.x - baseRadius, center.y - baseRadius),
                end = Offset(center.x + baseRadius, center.y + baseRadius)
            ),
            radius = baseRadius,
            center = center
        )

        // Sculpted dark vinyl inner disc
        drawCircle(
            color = Color(0xFF2B1F3D),
            radius = baseRadius * 0.72f,
            center = center
        )

        // Bold expressive segmented groove arcs
        val arcColor = Color(0xFFE7D7FF)
        listOf(0.60f to 2.2.dp.toPx(), 0.47f to 1.6.dp.toPx()).forEach { (frac, width) ->
            val r = baseRadius * frac
            val topLeft = Offset(center.x - r, center.y - r)
            val arcSize = ComposeSize(r * 2f, r * 2f)
            drawArc(
                color = arcColor.copy(alpha = 0.55f),
                startAngle = -140f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = width, cap = StrokeCap.Round)
            )
            drawArc(
                color = arcColor.copy(alpha = 0.35f),
                startAngle = 35f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = width, cap = StrokeCap.Round)
            )
        }

        // Clean circular center label & spindle
        drawCircle(color = Color(0xFFF3E8FF), radius = baseRadius * 0.27f, center = center)
        drawCircle(color = Color(0xFF2B1F3D), radius = baseRadius * 0.085f, center = center)

        // Tonearm anchored on the upper-left rim and resting cleanly across the vinyl grooves
        val armPivot = Offset(center.x - baseRadius * 0.56f, center.y - baseRadius * 0.58f)
        val armWidth = 6.dp.toPx()
        val armLength = baseRadius * 0.68f
        val headshellWidth = 10.dp.toPx()
        val headshellHeight = 14.dp.toPx()

        rotate(degrees = -12f, pivot = armPivot) {
            drawRoundRect(
                color = Color(0xFFF7EEFF),
                topLeft = Offset(armPivot.x - armWidth / 2f, armPivot.y),
                size = ComposeSize(armWidth, armLength),
                cornerRadius = CornerRadius(armWidth / 2f, armWidth / 2f)
            )
            // Cartridge / headshell resting on the grooves
            drawRoundRect(
                color = Color(0xFFF7EEFF),
                topLeft = Offset(armPivot.x - headshellWidth / 2f, armPivot.y + armLength - headshellHeight * 0.6f),
                size = ComposeSize(headshellWidth, headshellHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF493B5B),
                radius = 1.8.dp.toPx(),
                center = Offset(armPivot.x, armPivot.y + armLength + headshellHeight * 0.1f)
            )
        }
        drawCircle(color = Color(0xFFF7EEFF), radius = 6.5.dp.toPx(), center = armPivot)
        drawCircle(color = Color(0xFF493B5B), radius = 3.dp.toPx(), center = armPivot)
    }
}

@Composable
internal fun PulseRingsMixArtwork(modifier: Modifier = Modifier) {
    // Material 3 Expressive 4-leaf clover backdrop + pill equalizer soundwave bars
    Canvas(modifier = modifier) {
        val baseRadius = size.width * 0.41f
        val center = Offset(size.width * 0.75f, size.height * 0.36f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x509CEAF2), Color.Transparent),
                center = center,
                radius = baseRadius * 1.6f
            ),
            radius = baseRadius * 1.6f,
            center = center
        )

        val cloverPath = buildScallopedPath(
            center = center,
            baseRadius = baseRadius,
            amplitude = baseRadius * 0.17f,
            lobes = 4,
            rotationRad = (PI / 4.0).toFloat()
        )
        drawPath(
            path = cloverPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFCFF6FA), Color(0xFF8CD9E3), Color(0xFF53A8B5)),
                start = Offset(center.x - baseRadius, center.y - baseRadius),
                end = Offset(center.x + baseRadius, center.y + baseRadius)
            )
        )

        // Expressive vertical pill soundwave bars centered inside the clover
        val barHeights = floatArrayOf(0.32f, 0.64f, 0.86f, 0.52f, 0.38f)
        val barWidth = 8.5.dp.toPx()
        val gap = 6.dp.toPx()
        val totalWidth = barHeights.size * barWidth + (barHeights.size - 1) * gap
        val startX = center.x - totalWidth / 2f

        barHeights.forEachIndexed { index, frac ->
            val h = baseRadius * 1.05f * frac
            val x = startX + index * (barWidth + gap)
            val y = center.y - h / 2f
            drawRoundRect(
                color = if (index == 2) Color(0xFF102A30) else Color(0xFF14353D).copy(alpha = 0.78f),
                topLeft = Offset(x, y),
                size = ComposeSize(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Section header with title and optional action arrow.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OtoSectionHeader(
    title: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        val arrowInteraction = remember { MutableInteractionSource() }
        val arrowPressed by arrowInteraction.collectIsPressedAsState()
        val arrowScale = rememberExpressivePressScale(arrowInteraction, pressedScale = 0.88f)
        val arrowOffsetX by animateDpAsState(
            targetValue = if (arrowPressed) 3.dp else 0.dp,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "homeHeaderArrowNudge"
        )
        IconButton(
            onClick = onActionClick,
            interactionSource = arrowInteraction,
            modifier = Modifier.graphicsLayer {
                scaleX = arrowScale
                scaleY = arrowScale
            }
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.home_oto_see_all_cd),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.86f),
                modifier = Modifier
                    .size(22.dp)
                    .offset(x = arrowOffsetX)
            )
        }
    }
}

/**
 * Builds an arch clipping shape that rounds ONLY the upper artwork band and leaves
 * the lower label band square (CornerRadius.Zero) so text below artwork is never clipped.
 */
@Composable
private fun rememberTopBandArchShape(
    topBandHeight: Dp,
    topCornerRadius: Dp
): GenericShape {
    val density = LocalDensity.current
    return remember(density, topBandHeight, topCornerRadius) {
        val topBandHeightPx = with(density) { topBandHeight.toPx() }
        val topCornerPx = with(density) { topCornerRadius.toPx() }
        GenericShape { size, _ ->
            val clampedTopHeight = topBandHeightPx.coerceAtMost(size.height)
            val effectiveRadius = topCornerPx.coerceAtMost(clampedTopHeight / 2f)
            val topBand = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, size.width, clampedTopHeight),
                        cornerRadius = CornerRadius(effectiveRadius, effectiveRadius)
                    )
                )
            }
            val labelTop = (clampedTopHeight - 2f).coerceAtLeast(0f)
            if (size.height > labelTop + 1f) {
                val labelBand = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(0f, labelTop, size.width, size.height),
                            cornerRadius = CornerRadius.Zero
                        )
                    )
                }
                op(topBand, labelBand, PathOperation.Union)
            } else {
                addPath(topBand)
            }
        }
    }
}

internal data class BalancedRowPlacement(
    val index: Int,
    val row: Int,
    val x: Int
)

internal fun assignBalancedTwoRowPlacements(
    itemWidths: List<Int>,
    horizontalSpacing: Int
): Pair<List<BalancedRowPlacement>, Int> {
    var row0Width = 0
    var row1Width = 0
    val placements = ArrayList<BalancedRowPlacement>(itemWidths.size)
    itemWidths.forEachIndexed { index, width ->
        val targetRow = if (row0Width <= row1Width) 0 else 1
        val currentWidth = if (targetRow == 0) row0Width else row1Width
        val x = if (currentWidth == 0) 0 else currentWidth + horizontalSpacing
        placements.add(BalancedRowPlacement(index = index, row = targetRow, x = x))
        if (targetRow == 0) {
            row0Width = x + width
        } else {
            row1Width = x + width
        }
    }
    return placements to maxOf(row0Width, row1Width)
}

@Composable
private fun BalancedTwoRowSongShelf(
    horizontalSpacing: Dp,
    verticalSpacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(0, 0) {}
        }
        val hSpacingPx = horizontalSpacing.roundToPx()
        val vSpacingPx = verticalSpacing.roundToPx()
        val itemConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(itemConstraints) }
        val (placements, maxRowWidth) = assignBalancedTwoRowPlacements(
            itemWidths = placeables.map { it.width },
            horizontalSpacing = hSpacingPx
        )
        var row0Height = 0
        var row1Height = 0
        var hasRow1 = false
        placements.forEach { placement ->
            val h = placeables[placement.index].height
            if (placement.row == 0) {
                row0Height = maxOf(row0Height, h)
            } else {
                hasRow1 = true
                row1Height = maxOf(row1Height, h)
            }
        }
        val totalHeight = if (hasRow1) row0Height + vSpacingPx + row1Height else row0Height
        layout(maxRowWidth, totalHeight) {
            placements.forEach { placement ->
                val y = if (placement.row == 0) 0 else row0Height + vSpacingPx
                placeables[placement.index].placeRelative(x = placement.x, y = y)
            }
        }
    }
}

/**
 * 2-row horizontally scrollable shelf of variable-width compact rounded song pills
 * matching Oto Music's adaptive pill sizing, using greedy shortest-row balancing so
 * rows stay even regardless of song title length.
 */
@Composable
fun OtoVariableWidthSongShelfSection(
    title: String,
    songs: ImmutableList<Song>,
    currentSongId: String?,
    onSongClick: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onSeeAllClick: () -> Unit,
    isPlaying: Boolean = false,
    archEffectEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val visibleSongs = remember(songs) { songs.take(20) }
    if (visibleSongs.isEmpty()) return

    val scrollState = rememberScrollState()
    val (showLeftShadow, showRightShadow, edgeShadowColor) = rememberHomeEdgeShadowState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OtoSectionHeader(
            title = title,
            onActionClick = onSeeAllClick
        )

        val viewportModifier = if (archEffectEnabled) {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(18.dp))
        } else {
            Modifier
                .fillMaxWidth()
                .horizontalEdgeLightShadow(
                    showStartShadow = showLeftShadow,
                    showEndShadow = showRightShadow,
                    scrollState = scrollState,
                    shadowColor = edgeShadowColor,
                    shadowWidth = 18.dp
                )
        }

        Box(modifier = viewportModifier) {
            BalancedTwoRowSongShelf(
                horizontalSpacing = 10.dp,
                verticalSpacing = 10.dp,
                modifier = Modifier
                    .horizontalScroll(scrollState)
                    .padding(horizontal = if (archEffectEnabled) 0.dp else 16.dp)
            ) {
                visibleSongs.forEach { song ->
                    OtoCompactSongTile(
                        song = song,
                        isCurrentSong = currentSongId == song.id,
                        isPlaying = isPlaying,
                        onClick = { onSongClick(song) },
                        onLongClick = { onSongLongClick(song) }
                    )
                }
            }
        }
    }
}

/**
 * 2-row horizontally scrollable shelf of recently added songs.
 */
@Composable
fun OtoRecentlyAddedSection(
    songs: ImmutableList<Song>,
    currentSongId: String?,
    onSongClick: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onSeeAllClick: () -> Unit,
    isPlaying: Boolean = false,
    archEffectEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    OtoVariableWidthSongShelfSection(
        title = stringResource(R.string.home_oto_recently_added_songs),
        songs = songs,
        currentSongId = currentSongId,
        onSongClick = onSongClick,
        onSongLongClick = onSongLongClick,
        onSeeAllClick = onSeeAllClick,
        isPlaying = isPlaying,
        archEffectEnabled = archEffectEnabled,
        modifier = modifier
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OtoCompactSongTile(
    song: Song,
    isCurrentSong: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberExpressivePressScale(interactionSource, pressedScale = 0.96f)
    val baseCorner = rememberExpressiveCornerRadius(interactionSource, idleCorner = 18.dp, pressedCorner = 12.dp)
    val highlightProgress by animateFloatAsState(
        targetValue = if (isCurrentSong) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "homeSongTileHighlight"
    )
    val animatedCorner = lerpDp(baseCorner, 50.dp, highlightProgress)
    val animatedArtCorner = lerpDp(11.dp, 23.dp, highlightProgress)
    val shape = RoundedCornerShape(animatedCorner)
    val artShape = RoundedCornerShape(animatedArtCorner)
    val colors = MaterialTheme.colorScheme
    val isDarkTheme = LocalPixelPlayerDarkTheme.current
    val activePillContainer = if (isDarkTheme) {
        lerp(colors.primaryContainer, colors.surfaceContainerLowest, 0.36f)
    } else {
        lerp(colors.primaryContainer, colors.primary, 0.14f)
    }
    val containerColor = lerp(colors.surfaceContainerLow, activePillContainer, highlightProgress)
    val titleColor = lerp(colors.onSurface, colors.onPrimaryContainer, highlightProgress)
    val artistColor = lerp(
        colors.onSurfaceVariant,
        colors.onPrimaryContainer.copy(alpha = 0.78f),
        highlightProgress
    )

    Card(
        modifier = Modifier
            .widthIn(min = 164.dp, max = 268.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = null
    ) {
        Row(
            modifier = Modifier
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SmartImage(
                model = song.albumArtUriString,
                contentDescription = stringResource(R.string.cd_album_art_for_title, song.title),
                targetSize = OtoCompactArtSize,
                contentScale = ContentScale.Crop,
                shape = artShape,
                modifier = Modifier.size(46.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 184.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = if (isCurrentSong) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = song.displayArtist,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = artistColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isCurrentSong) {
                PlayingEqIcon(
                    modifier = Modifier
                        .padding(start = 2.dp, end = 2.dp)
                        .size(width = 18.dp, height = 16.dp),
                    color = titleColor,
                    isPlaying = isPlaying,
                    bars = 3
                )
            }
        }
    }
}

/**
 * Horizontal carousel of square album art cards with bottom-left quick play button
 * and top-right overflow icon for recently played albums.
 */
@Composable
fun OtoRecentlyPlayedAlbumsSection(
    albums: ImmutableList<Album>,
    onAlbumClick: (Album) -> Unit,
    onPlayAlbumClick: (Album) -> Unit,
    onAlbumOptionsClick: (Album) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean = false,
    edgeShrinkEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (albums.isEmpty()) return

    val listState = rememberLazyListState()
    val (showLeftShadow, showRightShadow, edgeShadowColor) = rememberHomeEdgeShadowState()
    val albumArchShape = rememberTopBandArchShape(
        topBandHeight = OtoAlbumCardSize,
        topCornerRadius = 18.dp
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OtoSectionHeader(
            title = stringResource(R.string.home_oto_recently_played_albums),
            onActionClick = onSeeAllClick
        )

        val rowModifier = if (archEffectEnabled) {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(albumArchShape)
        } else {
            Modifier
                .fillMaxWidth()
                .horizontalEdgeLightShadow(
                    showStartShadow = showLeftShadow,
                    showEndShadow = showRightShadow,
                    listState = listState,
                    shadowColor = edgeShadowColor,
                    shadowWidth = 18.dp
                )
        }

        LazyRow(
            state = listState,
            modifier = rowModifier,
            contentPadding = if (archEffectEnabled) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(
                items = albums,
                key = { it.id },
                contentType = { "oto_album_card" }
            ) { album ->
                OtoAlbumCard(
                    album = album,
                    onClick = { onAlbumClick(album) },
                    onPlayClick = { onPlayAlbumClick(album) },
                    onMoreClick = { onAlbumOptionsClick(album) },
                    modifier = Modifier.expressiveEdgeShrink(
                        listState = listState,
                        itemKey = album.id,
                        enabled = edgeShrinkEnabled,
                        isCircular = false
                    )
                )
            }
        }
    }
}

/**
 * Wide landscape banner carousel matching Oto Music's "Top albums" section.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtoTopAlbumsBannerSection(
    albums: ImmutableList<Album>,
    onAlbumClick: (Album) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean = false,
    expressiveCarouselEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (albums.isEmpty()) return

    val (showLeftShadow, showRightShadow, edgeShadowColor) = rememberHomeEdgeShadowState()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OtoSectionHeader(
            title = stringResource(R.string.home_oto_top_albums),
            onActionClick = onSeeAllClick
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val bannerWidth = computeTopAlbumBannerWidthDp(maxWidth.value).dp
            val bannerHeight = OTO_TOP_ALBUM_BANNER_HEIGHT_DP.dp
            val carouselShape = RoundedCornerShape(22.dp)

            if (expressiveCarouselEnabled && albums.size >= 2) {
                val carouselState = rememberCarouselState { albums.size }
                val containerModifier = if (archEffectEnabled) {
                    Modifier
                        .fillMaxWidth()
                        .height(bannerHeight)
                        .padding(horizontal = 16.dp)
                        .clip(carouselShape)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(bannerHeight)
                        .horizontalEdgeLightShadow(
                            enabled = showLeftShadow || showRightShadow,
                            shadowColor = edgeShadowColor,
                            shadowWidth = 18.dp,
                            startStrength = { if (showLeftShadow && (carouselState.currentItem > 0 || carouselState.isScrollInProgress)) 1f else 0f },
                            endStrength = {
                                if (showRightShadow && albums.size > 1 && (carouselState.currentItem < albums.size - 1 || carouselState.isScrollInProgress)) {
                                    1f
                                } else {
                                    0f
                                }
                            }
                        )
                }

                HorizontalUncontainedCarousel(
                    state = carouselState,
                    itemWidth = bannerWidth,
                    itemSpacing = 12.dp,
                    contentPadding = if (archEffectEnabled) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp),
                    modifier = containerModifier
                ) { index ->
                    val album = albums.getOrNull(index) ?: return@HorizontalUncontainedCarousel
                    val textLayerModifier = Modifier.graphicsLayer {
                        val maxSize = carouselItemDrawInfo.maxSize
                        val frac = if (maxSize > 0f) (carouselItemDrawInfo.size / maxSize).coerceIn(0f, 1f) else 1f
                        alpha = ((frac - 0.45f) / 0.35f).coerceIn(0f, 1f)
                        translationX = carouselItemDrawInfo.maskRect.left
                    }
                    OtoTopAlbumBannerCard(
                        album = album,
                        onClick = { onAlbumClick(album) },
                        bannerWidth = bannerWidth,
                        bannerHeight = bannerHeight,
                        cardModifier = Modifier
                            .fillMaxSize()
                            .maskClip(carouselShape),
                        textLayerModifier = textLayerModifier
                    )
                }
            } else {
                val listState = rememberLazyListState()
                val rowModifier = if (archEffectEnabled) {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(carouselShape)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .horizontalEdgeLightShadow(
                            showStartShadow = showLeftShadow,
                            showEndShadow = showRightShadow,
                            listState = listState,
                            shadowColor = edgeShadowColor,
                            shadowWidth = 18.dp
                        )
                }

                LazyRow(
                    state = listState,
                    modifier = rowModifier,
                    contentPadding = if (archEffectEnabled) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = albums,
                        key = { "top_album_${it.id}" },
                        contentType = { "oto_top_album_banner" }
                    ) { album ->
                        OtoTopAlbumBannerCard(
                            album = album,
                            onClick = { onAlbumClick(album) },
                            bannerWidth = bannerWidth,
                            bannerHeight = bannerHeight
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtoTopAlbumBannerCard(
    album: Album,
    onClick: () -> Unit,
    bannerWidth: Dp = 286.dp,
    bannerHeight: Dp = OTO_TOP_ALBUM_BANNER_HEIGHT_DP.dp,
    cardModifier: Modifier? = null,
    textLayerModifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberExpressivePressScale(interactionSource, pressedScale = 0.96f)
    val corner = rememberExpressiveCornerRadius(interactionSource, idleCorner = 22.dp, pressedCorner = 14.dp)
    val shape = RoundedCornerShape(corner)
    val baseModifier = cardModifier ?: Modifier
        .width(bannerWidth)
        .height(bannerHeight)
        .clip(shape)
    Box(
        modifier = baseModifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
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
                        0.0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.12f),
                        1.0f to Color.Black.copy(alpha = 0.72f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(textLayerModifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.artist,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Square song cards carousel matching Oto Music's "Favorites" section.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OtoFavoritesSection(
    songs: ImmutableList<Song>,
    currentSongId: String?,
    onSongClick: (Song) -> Unit,
    onSongLongClick: (Song) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean = false,
    edgeShrinkEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (songs.isEmpty()) return

    val listState = rememberLazyListState()
    val (showLeftShadow, showRightShadow, edgeShadowColor) = rememberHomeEdgeShadowState()
    val favoritesArchShape = rememberTopBandArchShape(
        topBandHeight = OtoAlbumCardSize,
        topCornerRadius = 18.dp
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OtoSectionHeader(
            title = stringResource(R.string.home_oto_favorites),
            onActionClick = onSeeAllClick
        )

        val rowModifier = if (archEffectEnabled) {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(favoritesArchShape)
        } else {
            Modifier
                .fillMaxWidth()
                .horizontalEdgeLightShadow(
                    showStartShadow = showLeftShadow,
                    showEndShadow = showRightShadow,
                    listState = listState,
                    shadowColor = edgeShadowColor,
                    shadowWidth = 18.dp
                )
        }

        LazyRow(
            state = listState,
            modifier = rowModifier,
            contentPadding = if (archEffectEnabled) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(
                items = songs,
                key = { "fav_song_${it.id}" },
                contentType = { "oto_favorite_song_card" }
            ) { song ->
                val isCurrent = currentSongId == song.id
                val interactionSource = remember { MutableInteractionSource() }
                val pressScale = rememberExpressivePressScale(interactionSource, pressedScale = 0.95f)
                val artCorner = rememberExpressiveCornerRadius(interactionSource, idleCorner = 18.dp, pressedCorner = 12.dp)
                val titleColor by animateColorAsState(
                    targetValue = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "homeFavoriteTitleColor"
                )
                Column(
                    modifier = Modifier
                        .width(OtoAlbumCardSize)
                        .expressiveEdgeShrink(
                            listState = listState,
                            itemKey = "fav_song_${song.id}",
                            enabled = edgeShrinkEnabled,
                            isCircular = false
                        )
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSongClick(song) },
                            onLongClick = { onSongLongClick(song) }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .size(OtoAlbumCardSize)
                            .clip(RoundedCornerShape(artCorner))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        SmartImage(
                            model = song.albumArtUriString,
                            contentDescription = stringResource(R.string.cd_album_art_for_title, song.title),
                            targetSize = OtoAlbumArtSize,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = song.displayArtist,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OtoAlbumCard(
    album: Album,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardInteraction = remember { MutableInteractionSource() }
    val cardScale = rememberExpressivePressScale(cardInteraction, pressedScale = 0.95f)
    val artCorner = rememberExpressiveCornerRadius(cardInteraction, idleCorner = 18.dp, pressedCorner = 12.dp)
    val artShape = RoundedCornerShape(artCorner)
    Column(
        modifier = modifier
            .width(OtoAlbumCardSize)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .size(OtoAlbumCardSize)
                .clip(artShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            SmartImage(
                model = album.albumArtUriString,
                contentDescription = stringResource(R.string.cd_album_art_for_title, album.title),
                targetSize = OtoAlbumArtSize,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Subtle top-right scrim to keep the overflow dots readable over light artwork.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent),
                            center = Offset(Float.POSITIVE_INFINITY, 0f),
                            radius = 220f
                        )
                    )
            )

            // Top-right 3-dot menu icon
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.home_oto_album_options_cd),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Bottom-left dark translucent play circle with expressive press bounce & morph
            val playInteraction = remember { MutableInteractionSource() }
            val playScale = rememberExpressivePressScale(playInteraction, pressedScale = 0.88f)
            val playCorner = rememberExpressiveCornerRadius(playInteraction, idleCorner = 17.dp, pressedCorner = 10.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .size(34.dp)
                    .graphicsLayer {
                        scaleX = playScale
                        scaleY = playScale
                    }
                    .clip(RoundedCornerShape(playCorner))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = playInteraction,
                        indication = androidx.compose.material3.ripple(color = Color.White),
                        onClick = onPlayClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.home_oto_play_album_cd),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = album.artist,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Horizontal carousel of circular artist avatars with clean person+note fallback,
 * for recently played artists.
 */
@Composable
fun OtoRecentArtistsSection(
    artists: ImmutableList<Artist>,
    onArtistClick: (Artist) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean = false,
    edgeShrinkEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    OtoArtistsCarouselSection(
        title = stringResource(R.string.home_oto_recent_artists),
        artists = artists,
        onArtistClick = onArtistClick,
        onSeeAllClick = onSeeAllClick,
        archEffectEnabled = archEffectEnabled,
        edgeShrinkEnabled = edgeShrinkEnabled,
        modifier = modifier
    )
}

/**
 * Horizontal carousel of circular artist avatars for Oto Music's "Top artists" section.
 */
@Composable
fun OtoTopArtistsSection(
    artists: ImmutableList<Artist>,
    onArtistClick: (Artist) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean = false,
    edgeShrinkEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    OtoArtistsCarouselSection(
        title = stringResource(R.string.home_oto_top_artists),
        artists = artists,
        onArtistClick = onArtistClick,
        onSeeAllClick = onSeeAllClick,
        archEffectEnabled = archEffectEnabled,
        edgeShrinkEnabled = edgeShrinkEnabled,
        modifier = modifier
    )
}

@Composable
private fun OtoArtistsCarouselSection(
    title: String,
    artists: ImmutableList<Artist>,
    onArtistClick: (Artist) -> Unit,
    onSeeAllClick: () -> Unit,
    archEffectEnabled: Boolean,
    edgeShrinkEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (artists.isEmpty()) return

    val listState = rememberLazyListState()
    val (showLeftShadow, showRightShadow, edgeShadowColor) = rememberHomeEdgeShadowState()
    val circularArtistArchShape = rememberTopBandArchShape(
        topBandHeight = OtoArtistAvatarSize,
        topCornerRadius = OtoArtistAvatarSize / 2
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OtoSectionHeader(
            title = title,
            onActionClick = onSeeAllClick
        )

        val rowModifier = if (archEffectEnabled) {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(circularArtistArchShape)
        } else {
            Modifier
                .fillMaxWidth()
                .horizontalEdgeLightShadow(
                    showStartShadow = showLeftShadow,
                    showEndShadow = showRightShadow,
                    listState = listState,
                    shadowColor = edgeShadowColor,
                    shadowWidth = 18.dp
                )
        }

        LazyRow(
            state = listState,
            modifier = rowModifier,
            contentPadding = if (archEffectEnabled) PaddingValues(0.dp) else PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(
                items = artists,
                key = { it.id },
                contentType = { "oto_artist_avatar" }
            ) { artist ->
                OtoArtistItem(
                    artist = artist,
                    onClick = { onArtistClick(artist) },
                    modifier = Modifier.expressiveEdgeShrink(
                        listState = listState,
                        itemKey = artist.id,
                        enabled = edgeShrinkEnabled,
                        isCircular = true
                    )
                )
            }
        }
    }
}

@Composable
private fun OtoArtistItem(
    artist: Artist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberExpressivePressScale(interactionSource, pressedScale = 0.94f)
    val avatarCorner = rememberExpressiveCornerRadius(
        interactionSource,
        idleCorner = OtoArtistAvatarSize / 2,
        pressedCorner = 32.dp
    )
    val avatarShape = RoundedCornerShape(avatarCorner)
    Column(
        modifier = modifier
            .width(OtoArtistAvatarSize)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(OtoArtistAvatarSize)
                .clip(avatarShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            val imageUrl = artist.effectiveImageUrl
            if (imageUrl != null) {
                SmartImage(
                    model = imageUrl,
                    contentDescription = stringResource(R.string.cd_artist_format, artist.name),
                    targetSize = OtoAlbumArtSize,
                    contentScale = ContentScale.Crop,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = stringResource(R.string.cd_artist_format, artist.name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f),
                        modifier = Modifier
                            .size(58.dp)
                            .offset(x = (-8).dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f),
                        modifier = Modifier
                            .size(34.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = (-4).dp, y = (-6).dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Clean options sheet triggered from the 3-dot button on an album card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtoAlbumOptionsSheet(
    album: Album,
    onDismiss: () -> Unit,
    onPlayAlbum: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onOpenAlbum: () -> Unit
) {
    val sheetState = rememberModalSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SmartImage(
                    model = album.albumArtUriString,
                    contentDescription = album.title,
                    contentScale = ContentScale.Crop,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(52.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = album.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            val itemColors = ListItemDefaults.colors(containerColor = Color.Transparent)
            ListItem(
                headlineContent = { Text(stringResource(R.string.home_oto_play_all)) },
                leadingContent = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onPlayAlbum()
                }
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.detail_hero_play_next)) },
                leadingContent = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onPlayNext()
                }
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.detail_hero_add_to_queue)) },
                leadingContent = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onAddToQueue()
                }
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.home_oto_open_album)) },
                leadingContent = { Icon(Icons.Rounded.Album, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onOpenAlbum()
                }
            )
        }
    }
}

/**
 * Interactive preview bottom sheet for Rediscover and Your Mix editorial cards,
 * letting the user inspect the curated songs, play all, shuffle, or tap any track.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtoMixPreviewBottomSheet(
    title: String,
    subtitle: String,
    songs: ImmutableList<Song>,
    currentSongId: String?,
    onDismiss: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Song) -> Unit
) {
    val sheetState = rememberModalSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title.replace("\n", " "),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$subtitle • ${stringResource(R.string.home_oto_mix_tracks_count, songs.size)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onPlayAll()
                    },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    enabled = songs.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.home_oto_play_all))
                }
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onShuffleAll()
                    },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    enabled = songs.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.home_oto_shuffle_mix))
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = songs,
                    key = { it.id }
                ) { song ->
                    val isCurrent = currentSongId == song.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable {
                                onDismiss()
                                onSongClick(song)
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SmartImage(
                            model = song.albumArtUriString,
                            contentDescription = song.title,
                            targetSize = OtoCompactArtSize,
                            contentScale = ContentScale.Crop,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(44.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.displayArtist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
