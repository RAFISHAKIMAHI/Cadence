package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.data.preferences.BannerArtworkShape
import com.lostf1sh.pixelplayeross.ui.theme.RoundedSans
import com.lostf1sh.pixelplayeross.utils.formatDuration

private const val BANNER_TILT_DEGREES = 30f
private const val BANNER_ROW_COUNT = 3
private const val BANNER_PERIOD_TILES = 4
private const val BANNER_TILES_PER_ROW = 10
private const val BANNER_CYCLE_DURATION_MS = 56_000
private val BANNER_TILE_SIZE = 138.dp
private val BANNER_TILE_SPACING = 14.dp
private val BANNER_HEIGHT = 332.dp
private val BANNER_ARTWORK_TARGET_SIZE = Size(180, 180)

/**
 * Oto Music-inspired edge-to-edge slanted album-art banner with calm left-to-right drift,
 * smooth fade into the surface background, bold title, and song count + duration subtitle.
 *
 * Used across Playlists, Favorites, and Home Mix screens (Daily Mix, Rediscover, Your Mix).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OtoDetailBannerHeader(
    title: String,
    songs: List<Song>,
    scrollState: LazyListState? = null,
    bannerArtworkShape: BannerArtworkShape,
    bannerAnimationEnabled: Boolean = true,
    bannerHeight: androidx.compose.ui.unit.Dp = BANNER_HEIGHT,
    fillAvailableHeight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val artUris = remember(songs) {
        songs.asSequence()
            .mapNotNull { it.albumArtUriString?.takeIf(String::isNotBlank) }
            .distinct()
            .take(BANNER_ROW_COUNT * BANNER_PERIOD_TILES)
            .toList()
    }
    val totalDurationMs = remember(songs) { songs.sumOf { it.duration } }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val density = LocalDensity.current

    val roundedSquareShape = remember { RoundedCornerShape(22.dp) }
    val expressiveShapes: List<Shape> = if (bannerArtworkShape == BannerArtworkShape.EXPRESSIVE) {
        val cookie9 = MaterialShapes.Cookie9Sided.toShape()
        val softBurst = MaterialShapes.SoftBurst.toShape()
        val clover4 = MaterialShapes.Clover4Leaf.toShape()
        val cookie12 = MaterialShapes.Cookie12Sided.toShape()
        val sunny = MaterialShapes.Sunny.toShape()
        val cookie6 = MaterialShapes.Cookie6Sided.toShape()
        val circle = MaterialShapes.Circle.toShape()
        remember(cookie9, softBurst, clover4, cookie12, sunny, roundedSquareShape, cookie6, circle) {
            listOf(cookie9, softBurst, clover4, cookie12, sunny, roundedSquareShape, cookie6, circle)
        }
    } else {
        emptyList()
    }

    // Keep as State<Float>? and read ONLY inside graphicsLayer so the 120fps drift never recomposes
    // the 30 BannerArtTile composables.
    val driftProgressState = if (bannerAnimationEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "OtoBannerDrift")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = BANNER_CYCLE_DURATION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "OtoBannerDriftProgress"
        )
    } else {
        null
    }

    val tileStridePx = remember(density) {
        with(density) { (BANNER_TILE_SIZE + BANNER_TILE_SPACING).toPx() }
    }
    val periodPx = tileStridePx * BANNER_PERIOD_TILES
    val tiltOffsetYPx = remember(density) { -with(density) { 18.dp.toPx() } }
    val topScrimBrush = remember {
        Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = 0.28f),
            0.65f to Color.Black.copy(alpha = 0.08f),
            1.0f to Color.Transparent
        )
    }
    val bottomFadeBrush = remember(surfaceColor) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.38f to surfaceColor.copy(alpha = 0.48f),
            0.72f to surfaceColor.copy(alpha = 0.90f),
            0.92f to surfaceColor,
            1.0f to surfaceColor
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaceColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fillAvailableHeight) Modifier.weight(1f)
                    else Modifier.height(bannerHeight)
                )
                .clipToBounds()
        ) {
            // Slanted animated album-art field
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = if (scrollState != null && scrollState.firstVisibleItemIndex == 0) {
                            scrollState.firstVisibleItemScrollOffset * 0.42f
                        } else {
                            0f
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .requiredWidth(1640.dp)
                        .requiredHeight(520.dp)
                        .graphicsLayer {
                            rotationZ = BANNER_TILT_DEGREES
                            translationY = tiltOffsetYPx
                        },
                    verticalArrangement = Arrangement.spacedBy(
                        BANNER_TILE_SPACING,
                        Alignment.CenterVertically
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rowStaggersPx = remember(density) {
                        with(density) { listOf(0.dp.toPx(), 76.dp.toPx(), 38.dp.toPx()) }
                    }
                    for (rowIndex in 0 until BANNER_ROW_COUNT) {
                        val staggerPx = rowStaggersPx[rowIndex]
                        Row(
                            modifier = Modifier.graphicsLayer {
                                val drift = driftProgressState?.value ?: 0.5f
                                translationX = (drift - 0.5f) * periodPx + staggerPx
                            },
                            horizontalArrangement = Arrangement.spacedBy(BANNER_TILE_SPACING),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (colIndex in 0 until BANNER_TILES_PER_ROW) {
                                val periodicCol = colIndex % BANNER_PERIOD_TILES
                                val tileSeed = rowIndex * BANNER_PERIOD_TILES + periodicCol
                                val tileShape = when (bannerArtworkShape) {
                                    BannerArtworkShape.EXPRESSIVE ->
                                        expressiveShapes[(rowIndex * 3 + periodicCol) % expressiveShapes.size]
                                    BannerArtworkShape.ROUNDED_SQUARES -> roundedSquareShape
                                }
                                val artUri = if (artUris.isNotEmpty()) {
                                    artUris[tileSeed % artUris.size]
                                } else {
                                    null
                                }

                                BannerArtTile(
                                    artUri = artUri,
                                    shape = tileShape,
                                    fallbackTintIndex = tileSeed
                                )
                            }
                        }
                    }
                }
            }

            // Subtle top scrim for status bar & back arrow contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.TopCenter)
                    .background(topScrimBrush)
            )

            // Smooth bottom fade into page background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .align(Alignment.BottomCenter)
                    .background(bottomFadeBrush)
            )

            // Bold title anchored cleanly over the bottom fade, matching Oto Music proportions
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = RoundedSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    letterSpacing = (-0.6).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = pluralStringResource(
                R.plurals.presentation_batch_b_songs_dot_duration,
                songs.size,
                songs.size,
                formatDuration(totalDurationMs)
            ),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = RoundedSans,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun BannerArtTile(
    artUri: String?,
    shape: Shape,
    fallbackTintIndex: Int,
) {
    val fallbackContainer = when (fallbackTintIndex % 3) {
        0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        1 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    }
    Box(
        modifier = Modifier
            .size(BANNER_TILE_SIZE)
            .clip(shape)
            .background(fallbackContainer),
        contentAlignment = Alignment.Center
    ) {
        if (artUri != null) {
            SmartImage(
                model = artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                targetSize = BANNER_ARTWORK_TARGET_SIZE,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

/**
 * Oto Music-style 3-button action row themed with Cadence's Material 3 color scheme:
 * Wide pill "Play all" + rounded-square "Shuffle" + rounded-square "⋮" (More options).
 */
@Composable
fun OtoDetailActionRow(
    enabled: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onMoreOptions: () -> Unit,
    modifier: Modifier = Modifier,
    moreOptionsEnabled: Boolean = true,
) {
    val actionHeight = 56.dp
    val sideButtonShape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onPlayAll,
            enabled = enabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier
                .weight(1f)
                .height(actionHeight)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.cd_play),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.detail_action_play_all),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = RoundedSans,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        FilledTonalIconButton(
            onClick = onShuffle,
            enabled = enabled,
            shape = sideButtonShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            modifier = Modifier.size(actionHeight)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.shortcut_shuffle_short),
                modifier = Modifier.size(22.dp)
            )
        }

        FilledTonalIconButton(
            onClick = onMoreOptions,
            enabled = moreOptionsEnabled,
            shape = sideButtonShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.size(actionHeight)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.presentation_batch_b_more_options),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Clean floating top-left Back button matching Oto Music's minimal banner chrome. */
@Composable
fun OtoDetailBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .statusBarsPadding()
            .padding(start = 12.dp, top = 8.dp)
            .clip(CircleShape)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.auth_cd_back)
        )
    }
}

/**
 * Locked-in adaptive Split Detail layout for Landscape Phones and Tablets:
 * - Left (~42%): Slanted banner -> Title & metadata -> Play all / Shuffle / More buttons ->
 *   bottom inset reserved for the docked bottom-left Mini-Player (stack order: Buttons -> Player).
 * - Right (~58%): 100% pure unobstructed scrollable song list from top to bottom.
 */
@Composable
fun OtoDetailSplitPaneLayout(
    title: String,
    songs: List<Song>,
    bannerArtworkShape: BannerArtworkShape,
    bannerAnimationEnabled: Boolean,
    actionsEnabled: Boolean,
    onBackClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onMoreOptions: () -> Unit,
    bottomPlayerInset: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    moreOptionsEnabled: Boolean = true,
    leftExtraContent: (@Composable () -> Unit)? = null,
    rightPaneContent: @Composable (Modifier) -> Unit,
) {
    val leftFraction = com.lostf1sh.pixelplayeross.presentation.utils.DETAIL_SPLIT_LEFT_FRACTION

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Box(
            modifier = Modifier
                .weight(leftFraction)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = (bottomPlayerInset - 6.dp).coerceAtLeast(0.dp))
            ) {
                OtoDetailBannerHeader(
                    title = title,
                    songs = songs,
                    scrollState = null,
                    bannerArtworkShape = bannerArtworkShape,
                    bannerAnimationEnabled = bannerAnimationEnabled,
                    fillAvailableHeight = true,
                    modifier = Modifier.weight(1f)
                )

                OtoDetailActionRow(
                    enabled = actionsEnabled,
                    onPlayAll = onPlayAll,
                    onShuffle = onShuffle,
                    onMoreOptions = onMoreOptions,
                    moreOptionsEnabled = moreOptionsEnabled
                )

                leftExtraContent?.invoke()
            }

            OtoDetailBackButton(
                onClick = onBackClick,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f - leftFraction)
        ) {
            rightPaneContent(Modifier.fillMaxSize())
        }
    }
}
