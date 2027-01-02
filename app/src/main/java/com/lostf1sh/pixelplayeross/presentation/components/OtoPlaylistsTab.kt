package com.lostf1sh.pixelplayeross.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import coil.size.Size
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Playlist
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.data.model.SortOption
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafely
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlaylistUiState
import com.lostf1sh.pixelplayeross.utils.formatSongCount
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val OtoPlaylistArtTargetSize = Size(180, 180)

/**
 * Playlists tab layout:
 * - Two Material You 3 Expressive quick-access hero cards (Favorites & History) with organic shapes
 * - Sort pill (e.g. NAME ↑) + segmented List/Grid toggle pill
 * - 2-column staggered grid of slanted playlist cards
 * - Rounded-square "+" FAB to create a manual or smart playlist
 */
@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OtoPlaylistsTab(
    playlistUiState: PlaylistUiState,
    filteredPlaylists: ImmutableList<Playlist>,
    currentSortOption: SortOption,
    isGridView: Boolean,
    onToggleGridView: (Boolean) -> Unit,
    onSortClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    navController: NavController,
    playerViewModel: PlayerViewModel,
    bottomBarHeight: Dp,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    isSelectionMode: Boolean = false,
    selectedPlaylistIds: Set<String> = emptySet(),
    onPlaylistLongPress: (Playlist) -> Unit = {},
    onPlaylistSelectionToggle: (Playlist) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var playlistForOptions by remember { mutableStateOf<Playlist?>(null) }

    val previewSongIds = remember(filteredPlaylists) {
        filteredPlaylists.flatMap { it.songIds.take(9) }.distinct()
    }
    val previewSongsList by remember(previewSongIds, playerViewModel) {
        playerViewModel.observeSongs(previewSongIds)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val previewSongsById = remember(previewSongsList) {
        previewSongsList.associateBy { it.id }
    }
    val preloadContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(previewSongsList) {
        val imageLoader = coil.Coil.imageLoader(preloadContext)
        previewSongsList
            .mapNotNull { it.albumArtUriString?.takeIf(String::isNotBlank) }
            .distinct()
            .take(64)
            .forEach { uri ->
                val request = coil.request.ImageRequest.Builder(preloadContext)
                    .data(uri)
                    .size(256)
                    .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                    .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                    .build()
                imageLoader.enqueue(request)
            }
    }

    val playPlaylist: (Playlist, Boolean) -> Unit = remember(playerViewModel, scope) {
        { playlist, shuffled ->
            if (playlist.songIds.isNotEmpty()) {
                scope.launch {
                    val fetched = playerViewModel.observeSongs(playlist.songIds).first()
                    val byId = fetched.associateBy { it.id }
                    val ordered = playlist.songIds.mapNotNull { byId[it] }
                    if (ordered.isNotEmpty()) {
                        if (shuffled) {
                            playerViewModel.playSongsShuffled(
                                songsToPlay = ordered,
                                queueName = playlist.name,
                                startAtZero = true
                            )
                        } else {
                            playerViewModel.playSongs(
                                songsToPlay = ordered,
                                startSong = ordered.first(),
                                queueName = playlist.name,
                                playlistId = playlist.id
                            )
                        }
                    }
                }
            }
        }
    }

    val isWideAdaptive = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsContentPaneWide(minWidthDp = 620f)
    val hasNavigationRail = com.lostf1sh.pixelplayeross.presentation.utils.rememberUseNavigationRail()
    val useRedesignedTablet = com.lostf1sh.pixelplayeross.presentation.utils.LocalUseRedesignedTabletInterface.current
    val hasSideNavigation = hasNavigationRail || useRedesignedTablet
    val pullToRefreshState = rememberPullToRefreshState()
    val contentBottomPadding = if (hasSideNavigation) bottomBarHeight + 24.dp else bottomBarHeight + MiniPlayerHeight + 92.dp
    val fabBottomPadding = if (hasSideNavigation) bottomBarHeight + 30.dp else bottomBarHeight + MiniPlayerHeight + 30.dp

    if (isWideAdaptive) {
        var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
        val selectedPlaylist = remember(filteredPlaylists, selectedPlaylistId) {
            filteredPlaylists.firstOrNull { it.id == selectedPlaylistId }
                ?: filteredPlaylists.firstOrNull()
        }
        LaunchedEffect(selectedPlaylist?.id) {
            if (selectedPlaylist != null && selectedPlaylistId != selectedPlaylist.id) {
                selectedPlaylistId = selectedPlaylist.id
            }
        }
        val selectedSongsRaw by remember(selectedPlaylist?.id, selectedPlaylist?.songIds, playerViewModel) {
            val ids = selectedPlaylist?.songIds.orEmpty()
            if (ids.isEmpty()) kotlinx.coroutines.flow.flowOf(emptyList())
            else playerViewModel.observeSongs(ids)
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        val selectedSongsOrdered = remember(selectedPlaylist?.songIds, selectedSongsRaw) {
            val ids = selectedPlaylist?.songIds.orEmpty()
            if (ids.isEmpty()) emptyList()
            else {
                val byId = selectedSongsRaw.associateBy { it.id }
                ids.mapNotNull { byId[it] }
            }
        }
        val currentPlayingSongId by remember(playerViewModel) {
            playerViewModel.stablePlayerState.map { it.currentSong?.id }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = null)
        val isCurrentlyPlaying by remember(playerViewModel) {
            playerViewModel.stablePlayerState.map { it.isPlaying }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = false)

        val wideScrollBottomPadding = if (useRedesignedTablet && currentPlayingSongId != null) {
            bottomBarHeight + MiniPlayerHeight + 28.dp
        } else {
            bottomBarHeight + 20.dp
        }
        val navBarInset = androidx.compose.foundation.layout.WindowInsets.navigationBars
            .asPaddingValues().calculateBottomPadding()
        val rightPaneBottomMargin = if (useRedesignedTablet) {
            navBarInset + 12.dp
        } else {
            bottomBarHeight + 8.dp
        }

        val wideGridState = rememberLazyGridState()
        val wideListState = rememberLazyListState()

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left ~42%: Static quick cards + controls above arch-clipped scrollable playlists
            BoxWithConstraints(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
            ) {
                val leftPaneGridColumns = if (maxWidth < 250.dp) 1 else 2
                val allowHeroCollapse = true
                val density = LocalDensity.current
                val maxCollapsePx = remember(density) { with(density) { (114.dp - 48.dp).toPx() } }
                var collapseOffsetPx by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(allowHeroCollapse) {
                    if (!allowHeroCollapse) collapseOffsetPx = 0f
                }
                val heroCollapseConnection = remember(allowHeroCollapse, isGridView, maxCollapsePx, wideGridState, wideListState) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (!allowHeroCollapse || available.y >= 0f) return Offset.Zero
                            val canScroll = if (isGridView) wideGridState.canScrollForward else wideListState.canScrollForward
                            if (!canScroll && collapseOffsetPx <= 0f) return Offset.Zero
                            val remaining = maxCollapsePx - collapseOffsetPx
                            if (remaining <= 0f) return Offset.Zero
                            val delta = (-available.y).coerceAtMost(remaining)
                            collapseOffsetPx += delta
                            return Offset(0f, -delta)
                        }

                        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                            if (!allowHeroCollapse || available.y <= 0f || collapseOffsetPx <= 0f) return Offset.Zero
                            val delta = available.y.coerceAtMost(collapseOffsetPx)
                            collapseOffsetPx -= delta
                            return Offset(0f, delta)
                        }
                    }
                }
                val heroCollapseFraction = if (allowHeroCollapse) {
                    computeHeroCollapseFraction(collapseOffsetPx, maxCollapsePx)
                } else {
                    0f
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(heroCollapseConnection),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OtoPlaylistHeroShortcutsRow(
                        onFavoritesClick = onFavoritesClick,
                        onHistoryClick = onHistoryClick,
                        collapseFraction = heroCollapseFraction,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    OtoPlaylistControlsRow(
                        sortLabel = stringResource(currentSortOption.methodLabelRes),
                        isGridView = isGridView,
                        onSortClick = onSortClick,
                        onSelectList = { onToggleGridView(false) },
                        onSelectGrid = { onToggleGridView(true) }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(com.lostf1sh.pixelplayeross.presentation.utils.SegmentedItemShapeDefaults.LibraryContainerShape)
                    ) {
                        if (isGridView) {
                            LazyVerticalGrid(
                                state = wideGridState,
                                columns = GridCells.Fixed(leftPaneGridColumns),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 4.dp, bottom = wideScrollBottomPadding),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                if (filteredPlaylists.isEmpty()) {
                                    item(key = "wide_playlist_empty", span = { GridItemSpan(leftPaneGridColumns) }) {
                                        OtoPlaylistsEmptyState()
                                    }
                                } else {
                                    items(
                                        items = filteredPlaylists,
                                        key = { it.id },
                                        contentType = { "wide_playlist_master_grid" }
                                    ) { playlist ->
                                        val isActive = selectedPlaylist?.id == playlist.id
                                        val songs = remember(playlist.songIds, previewSongsById) {
                                            playlist.songIds.take(9).mapNotNull { previewSongsById[it] }.toImmutableList()
                                        }
                                        OtoPlaylistGridCard(
                                            playlist = playlist,
                                            coverSongs = songs,
                                            isSelected = if (isSelectionMode) selectedPlaylistIds.contains(playlist.id) else isActive,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    onPlaylistSelectionToggle(playlist)
                                                } else if (isActive) {
                                                    navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                                                } else {
                                                    selectedPlaylistId = playlist.id
                                                }
                                            },
                                            onLongClick = { onPlaylistLongPress(playlist) },
                                            onPlayClick = { playPlaylist(playlist, false) },
                                            onMoreClick = { playlistForOptions = playlist }
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                state = wideListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 4.dp, bottom = wideScrollBottomPadding),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (filteredPlaylists.isEmpty()) {
                                    item(key = "wide_playlist_empty") {
                                        OtoPlaylistsEmptyState()
                                    }
                                } else {
                                    items(
                                        items = filteredPlaylists,
                                        key = { it.id },
                                        contentType = { "wide_playlist_master_row" }
                                    ) { playlist ->
                                        val isActive = selectedPlaylist?.id == playlist.id
                                        val songs = remember(playlist.songIds, previewSongsById) {
                                            playlist.songIds.take(9).mapNotNull { previewSongsById[it] }.toImmutableList()
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OtoPlaylistListRow(
                                                playlist = playlist,
                                                coverSongs = songs,
                                                isSelected = if (isSelectionMode) selectedPlaylistIds.contains(playlist.id) else isActive,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        onPlaylistSelectionToggle(playlist)
                                                    } else if (isActive) {
                                                        navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                                                    } else {
                                                        selectedPlaylistId = playlist.id
                                                    }
                                                },
                                                onLongClick = { onPlaylistLongPress(playlist) },
                                                onMoreClick = { playlistForOptions = playlist }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right ~58%: Live selected playlist header + scrollable tracklist
            Surface(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .padding(bottom = rightPaneBottomMargin),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                if (selectedPlaylist == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        OtoPlaylistsEmptyState()
                    }
                } else {
                    val totalDurationMs = remember(selectedSongsOrdered) {
                        selectedSongsOrdered.sumOf { it.duration }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedPlaylist.name,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.presentation_batch_b_songs_dot_duration,
                                        selectedSongsOrdered.size,
                                        selectedSongsOrdered.size,
                                        com.lostf1sh.pixelplayeross.utils.formatDuration(totalDurationMs)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { playPlaylist(selectedPlaylist, false) },
                                enabled = selectedSongsOrdered.isNotEmpty(),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.detail_action_play_all),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { playPlaylist(selectedPlaylist, true) },
                                enabled = selectedSongsOrdered.isNotEmpty(),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = stringResource(R.string.shortcut_shuffle_short),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    navController.navigateSafely(Screen.PlaylistDetail.createRoute(selectedPlaylist.id))
                                },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = stringResource(R.string.cd_open),
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { playlistForOptions = selectedPlaylist },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.presentation_batch_b_more_options),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (selectedSongsOrdered.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.presentation_batch_b_playlist_empty_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp)
                                    .clip(com.lostf1sh.pixelplayeross.presentation.utils.SegmentedItemShapeDefaults.LibraryContainerShape),
                                contentPadding = PaddingValues(
                                    bottom = if (useRedesignedTablet && currentPlayingSongId != null) {
                                        MiniPlayerHeight + 24.dp
                                    } else {
                                        14.dp
                                    }
                                ),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(
                                    items = selectedSongsOrdered,
                                    key = { index, song -> "${selectedPlaylist.id}_${song.id}_$index" }
                                ) { index, song ->
                                    com.lostf1sh.pixelplayeross.presentation.components.subcomps.EnhancedSongListItem(
                                        song = song,
                                        customShape = com.lostf1sh.pixelplayeross.presentation.utils.getSegmentedItemShape(
                                            index,
                                            selectedSongsOrdered.size
                                        ),
                                        isCurrentSong = currentPlayingSongId == song.id,
                                        isPlaying = currentPlayingSongId == song.id && isCurrentlyPlaying,
                                        onClick = {
                                            playerViewModel.playSongs(
                                                songsToPlay = selectedSongsOrdered,
                                                startSong = song,
                                                queueName = selectedPlaylist.name,
                                                playlistId = selectedPlaylist.id
                                            )
                                        },
                                        onMoreOptionsClick = {
                                            navController.navigateSafely(Screen.PlaylistDetail.createRoute(selectedPlaylist.id))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val pinnedHomePlaylistIds by playerViewModel.pinnedHomePlaylistIds.collectAsStateWithLifecycle()
        val unpinnedHomePlaylistIds by playerViewModel.unpinnedHomePlaylistIds.collectAsStateWithLifecycle()
        var showReorderHomePinsSheet by remember { mutableStateOf(false) }

        val orderedHomePlaylists = remember(pinnedHomePlaylistIds, unpinnedHomePlaylistIds, playlistUiState.playlists) {
            val byId = playlistUiState.playlists.associateBy { it.id }
            val explicitOrder = pinnedHomePlaylistIds
                .filterNot { it in unpinnedHomePlaylistIds }
                .mapNotNull { byId[it] }
            val explicitIds = explicitOrder.mapTo(HashSet()) { it.id }
            val remainingDefault = playlistUiState.playlists
                .filter { it.id !in explicitIds && it.id !in unpinnedHomePlaylistIds }
            explicitOrder + remainingDefault
        }

        playlistForOptions?.let { playlist ->
            val isPinnedToHome = !unpinnedHomePlaylistIds.contains(playlist.id)
            OtoPlaylistOptionsSheet(
                playlist = playlist,
                isPinnedToHome = isPinnedToHome,
                hasPinnedHomeCards = orderedHomePlaylists.isNotEmpty(),
                onDismiss = { playlistForOptions = null },
                onPlay = { playPlaylist(playlist, false) },
                onShuffle = { playPlaylist(playlist, true) },
                onOpen = {
                    navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                },
                onTogglePinToHome = { playerViewModel.togglePinPlaylistToHome(playlist.id) },
                onReorderHomePins = { showReorderHomePinsSheet = true },
                onDelete = { onDeletePlaylist(playlist) }
            )
        }
        if (showReorderHomePinsSheet) {
            ReorderPinnedHomePlaylistsSheet(
                pinnedPlaylists = orderedHomePlaylists,
                onReorder = { playerViewModel.reorderPinnedHomePlaylists(it) },
                onUnpin = { playerViewModel.unpinPlaylistFromHome(it) },
                onDismiss = { showReorderHomePinsSheet = false }
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = pullToRefreshState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        ) {
            if (playlistUiState.isLoading && filteredPlaylists.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ContainedLoadingIndicator()
                }
            } else {
                val singleGridState = rememberLazyGridState()
                val singleListState = rememberLazyListState()
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val allowHeroCollapse = true
                    val density = LocalDensity.current
                    val maxCollapsePx = remember(density) { with(density) { (114.dp - 48.dp).toPx() } }
                    var collapseOffsetPx by remember { mutableFloatStateOf(0f) }
                    LaunchedEffect(allowHeroCollapse) {
                        if (!allowHeroCollapse) collapseOffsetPx = 0f
                    }
                    val heroCollapseConnection = remember(allowHeroCollapse, isGridView, maxCollapsePx, singleGridState, singleListState) {
                        object : NestedScrollConnection {
                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                if (!allowHeroCollapse || available.y >= 0f) return Offset.Zero
                                val canScroll = if (isGridView) singleGridState.canScrollForward else singleListState.canScrollForward
                                if (!canScroll && collapseOffsetPx <= 0f) return Offset.Zero
                                val remaining = maxCollapsePx - collapseOffsetPx
                                if (remaining <= 0f) return Offset.Zero
                                val delta = (-available.y).coerceAtMost(remaining)
                                collapseOffsetPx += delta
                                return Offset(0f, -delta)
                            }

                            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                                if (!allowHeroCollapse || available.y <= 0f || collapseOffsetPx <= 0f) return Offset.Zero
                                val delta = available.y.coerceAtMost(collapseOffsetPx)
                                collapseOffsetPx -= delta
                                return Offset(0f, delta)
                            }
                        }
                    }
                    val heroCollapseFraction = if (allowHeroCollapse) {
                        computeHeroCollapseFraction(collapseOffsetPx, maxCollapsePx)
                    } else {
                        0f
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(heroCollapseConnection)
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OtoPlaylistHeroShortcutsRow(
                            onFavoritesClick = onFavoritesClick,
                            onHistoryClick = onHistoryClick,
                            collapseFraction = heroCollapseFraction,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OtoPlaylistControlsRow(
                            sortLabel = stringResource(currentSortOption.methodLabelRes),
                            isGridView = isGridView,
                            onSortClick = onSortClick,
                            onSelectList = { onToggleGridView(false) },
                            onSelectGrid = { onToggleGridView(true) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (isGridView) {
                                LazyVerticalGrid(
                                    state = singleGridState,
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp)
                                        .clip(com.lostf1sh.pixelplayeross.presentation.utils.SegmentedItemShapeDefaults.LibraryContainerShape),
                                    contentPadding = PaddingValues(
                                        top = 2.dp,
                                        bottom = contentBottomPadding
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    if (filteredPlaylists.isEmpty()) {
                                        item(key = "oto_playlist_empty", span = { GridItemSpan(2) }) {
                                            OtoPlaylistsEmptyState()
                                        }
                                    } else {
                                        items(
                                            items = filteredPlaylists,
                                            key = { it.id },
                                            contentType = { "oto_playlist_grid_card" }
                                        ) { playlist ->
                                            val songs = remember(playlist.songIds, previewSongsById) {
                                                playlist.songIds.take(9).mapNotNull { previewSongsById[it] }.toImmutableList()
                                            }
                                            OtoPlaylistGridCard(
                                                playlist = playlist,
                                                coverSongs = songs,
                                                isSelected = selectedPlaylistIds.contains(playlist.id),
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        onPlaylistSelectionToggle(playlist)
                                                    } else {
                                                        navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                                                    }
                                                },
                                                onLongClick = { onPlaylistLongPress(playlist) },
                                                onPlayClick = { playPlaylist(playlist, false) },
                                                onMoreClick = { playlistForOptions = playlist }
                                            )
                                        }
                                    }
                                }

                                ExpressiveScrollBar(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 0.dp, top = 12.dp, bottom = contentBottomPadding),
                                    gridState = singleGridState
                                )
                            } else {
                                LazyColumn(
                                    state = singleListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp)
                                        .clip(com.lostf1sh.pixelplayeross.presentation.utils.SegmentedItemShapeDefaults.LibraryContainerShape),
                                    contentPadding = PaddingValues(
                                        top = 2.dp,
                                        bottom = contentBottomPadding
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (filteredPlaylists.isEmpty()) {
                                        item(key = "oto_playlist_empty") {
                                            OtoPlaylistsEmptyState()
                                        }
                                    } else {
                                        items(
                                            items = filteredPlaylists,
                                            key = { it.id },
                                            contentType = { "oto_playlist_list_row" }
                                        ) { playlist ->
                                            val songs = remember(playlist.songIds, previewSongsById) {
                                                playlist.songIds.take(9).mapNotNull { previewSongsById[it] }.toImmutableList()
                                            }
                                            OtoPlaylistListRow(
                                                playlist = playlist,
                                                coverSongs = songs,
                                                isSelected = selectedPlaylistIds.contains(playlist.id),
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        onPlaylistSelectionToggle(playlist)
                                                    } else {
                                                        navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                                                    }
                                                },
                                                onLongClick = { onPlaylistLongPress(playlist) },
                                                onMoreClick = { playlistForOptions = playlist }
                                            )
                                        }
                                    }
                                }

                                ExpressiveScrollBar(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 0.dp, top = 12.dp, bottom = contentBottomPadding),
                                    listState = singleListState
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isSelectionMode) {
            FloatingActionButton(
                onClick = onCreatePlaylistClick,
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 6.dp
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = fabBottomPadding)
                    .size(64.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_create_new_playlist),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }

    val pinnedHomePlaylistIds by playerViewModel.pinnedHomePlaylistIds.collectAsStateWithLifecycle()
    val unpinnedHomePlaylistIds by playerViewModel.unpinnedHomePlaylistIds.collectAsStateWithLifecycle()
    var showReorderHomePinsSheet by remember { mutableStateOf(false) }

    val orderedHomePlaylists = remember(pinnedHomePlaylistIds, unpinnedHomePlaylistIds, playlistUiState.playlists) {
        val byId = playlistUiState.playlists.associateBy { it.id }
        val explicitOrder = pinnedHomePlaylistIds
            .filterNot { it in unpinnedHomePlaylistIds }
            .mapNotNull { byId[it] }
        val explicitIds = explicitOrder.mapTo(HashSet()) { it.id }
        val remainingDefault = playlistUiState.playlists
            .filter { it.id !in explicitIds && it.id !in unpinnedHomePlaylistIds }
        explicitOrder + remainingDefault
    }

    playlistForOptions?.let { playlist ->
        val isPinnedToHome = !unpinnedHomePlaylistIds.contains(playlist.id)
        OtoPlaylistOptionsSheet(
            playlist = playlist,
            isPinnedToHome = isPinnedToHome,
            hasPinnedHomeCards = orderedHomePlaylists.isNotEmpty(),
            onDismiss = { playlistForOptions = null },
            onPlay = { playPlaylist(playlist, false) },
            onShuffle = { playPlaylist(playlist, true) },
            onOpen = {
                navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
            },
            onTogglePinToHome = { playerViewModel.togglePinPlaylistToHome(playlist.id) },
            onReorderHomePins = { showReorderHomePinsSheet = true },
            onDelete = { onDeletePlaylist(playlist) }
        )
    }

    if (showReorderHomePinsSheet) {
        ReorderPinnedHomePlaylistsSheet(
            pinnedPlaylists = orderedHomePlaylists,
            onReorder = { playerViewModel.reorderPinnedHomePlaylists(it) },
            onUnpin = { playerViewModel.unpinPlaylistFromHome(it) },
            onDismiss = { showReorderHomePinsSheet = false }
        )
    }
}

internal fun computeHeroCollapseFraction(
    collapseOffsetPx: Float,
    maxCollapsePx: Float
): Float {
    if (maxCollapsePx <= 0f) return 0f
    return (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OtoPlaylistHeroShortcutsRow(
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    collapseFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val favContainerStart = colorScheme.primaryContainer
    val favContainerEnd = lerp(colorScheme.primaryContainer, colorScheme.surfaceContainerHigh, 0.28f)
    val histContainerStart = colorScheme.tertiaryContainer
    val histContainerEnd = lerp(colorScheme.tertiaryContainer, colorScheme.surfaceContainerHigh, 0.28f)

    val favBadgeShape = MaterialShapes.Cookie9Sided.toShape()
    val histBadgeShape = MaterialShapes.Cookie6Sided.toShape()
    val histAmbientShape = MaterialShapes.SoftBurst.toShape()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OtoPlaylistHeroShortcutCard(
            title = stringResource(R.string.home_oto_action_favorites),
            icon = Icons.Rounded.Favorite,
            containerStartColor = favContainerStart,
            containerEndColor = favContainerEnd,
            badgeShape = favBadgeShape,
            badgeBackgroundColor = colorScheme.primary,
            badgeIconTint = colorScheme.onPrimary,
            titleColor = colorScheme.onPrimaryContainer,
            ambientShape = favBadgeShape,
            ambientColor = colorScheme.primary.copy(alpha = 0.12f),
            borderColor = colorScheme.onPrimaryContainer.copy(alpha = 0.08f),
            collapseFraction = collapseFraction,
            onClick = onFavoritesClick,
            modifier = Modifier.weight(1f)
        )
        OtoPlaylistHeroShortcutCard(
            title = stringResource(R.string.home_oto_action_history),
            icon = Icons.Rounded.History,
            containerStartColor = histContainerStart,
            containerEndColor = histContainerEnd,
            badgeShape = histBadgeShape,
            badgeBackgroundColor = colorScheme.tertiary,
            badgeIconTint = colorScheme.onTertiary,
            titleColor = colorScheme.onTertiaryContainer,
            ambientShape = histAmbientShape,
            ambientColor = colorScheme.tertiary.copy(alpha = 0.12f),
            borderColor = colorScheme.onTertiaryContainer.copy(alpha = 0.08f),
            collapseFraction = collapseFraction,
            onClick = onHistoryClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OtoPlaylistHeroShortcutCard(
    title: String,
    icon: ImageVector,
    containerStartColor: Color,
    containerEndColor: Color,
    badgeShape: Shape,
    badgeBackgroundColor: Color,
    badgeIconTint: Color,
    titleColor: Color,
    ambientShape: Shape,
    ambientColor: Color,
    borderColor: Color,
    collapseFraction: Float = 0f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clampedCollapse = collapseFraction.coerceIn(0f, 1f)
    val cardHeight = lerp(118.dp, 52.dp, clampedCollapse)
    val idleCorner = lerp(28.dp, 20.dp, clampedCollapse)
    val pressedCorner = lerp(18.dp, 14.dp, clampedCollapse)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "heroShortcutPressScale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) pressedCorner else idleCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "heroShortcutCornerRadius"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val ambientAlpha = (1f - clampedCollapse * 1.6f).coerceIn(0f, 1f)
    val stackedAlpha = (1f - clampedCollapse * 2f).coerceIn(0f, 1f)
    val compactAlpha = ((clampedCollapse - 0.5f) * 2f).coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .height(cardHeight)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            ),
        shape = shape,
        color = containerStartColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(containerStartColor, containerEndColor)
                    )
                )
        ) {
            if (ambientAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 18.dp, y = 20.dp)
                        .graphicsLayer { alpha = ambientAlpha }
                        .clip(ambientShape)
                        .background(ambientColor)
                )
            }

            if (clampedCollapse < 0.5f) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = stackedAlpha }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(badgeShape)
                                .background(badgeBackgroundColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = badgeIconTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(titleColor.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = titleColor.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = compactAlpha }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(badgeShape)
                            .background(badgeBackgroundColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeIconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = titleColor.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OtoPlaylistControlsRow(
    sortLabel: String,
    isGridView: Boolean,
    onSortClick: () -> Unit,
    onSelectList: () -> Unit,
    onSelectGrid: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onSortClick),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = sortLabel.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (!isGridView) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
                        )
                        .clickable(onClick = onSelectList),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = null,
                        tint = if (!isGridView) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGridView) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent
                        )
                        .clickable(onClick = onSelectGrid),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        tint = if (isGridView) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OtoPlaylistGridCard(
    playlist: Playlist,
    coverSongs: ImmutableList<Song>,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val artShape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(artShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            OtoPlaylistDiamondCover(
                playlist = playlist,
                songs = coverSongs,
                modifier = Modifier.fillMaxSize()
            )

            // Top-right subtle scrim for 3-dot icon legibility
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

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.TopStart
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }
            }

            // Top-right overflow button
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
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Bottom-left muted Material 3 accent circular play button
            val playContainerColor = lerp(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.surfaceContainerHigh,
                0.28f
            ).copy(alpha = 0.92f)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(playContainerColor)
                    .clickable(onClick = onPlayClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_playlist),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = formatSongCount(playlist.songIds.size),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OtoPlaylistListRow(
    playlist: Playlist,
    coverSongs: ImmutableList<Song>,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else Color.Transparent
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            OtoPlaylistDiamondCover(
                playlist = playlist,
                songs = coverSongs,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatSongCount(playlist.songIds.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Renders either the playlist's custom cover (if set) or a rotated diagonal
 * collage when multiple unique album arts are available.
 */
@Composable
private fun OtoPlaylistDiamondCover(
    playlist: Playlist,
    songs: ImmutableList<Song>,
    modifier: Modifier = Modifier
) {
    val hasCustomCover = !playlist.coverImageUri.isNullOrBlank() || playlist.coverColorArgb != null
    if (hasCustomCover) {
        PlaylistCover(
            playlist = playlist,
            playlistSongs = songs,
            modifier = modifier
        )
        return
    }

    val arts = remember(songs) {
        songs.mapNotNull { it.albumArtUriString?.takeIf(String::isNotBlank) }.distinct()
    }

    when {
        arts.isEmpty() -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(44.dp)
                )
            }
        }
        arts.size == 1 -> {
            SmartImage(
                model = arts.first(),
                contentDescription = playlist.name,
                targetSize = OtoPlaylistArtTargetSize,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        else -> {
            // Slanted, brick-staggered 1:1 square mosaic centered around a true odd 5x5 grid:
            // Middle row (index 2, col 2) sits dead-center at (0,0) while adjacent rows stagger by
            // half a square so the mosaic stays visually balanced and full-bleed inside the card.
            val tileShape = RoundedCornerShape(7.dp)
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center
            ) {
                val tileSize = maxWidth * 0.42f
                val gap = 4.dp
                Column(
                    modifier = Modifier
                        .wrapContentSize(unbounded = true)
                        .graphicsLayer {
                            rotationZ = -16f
                        },
                    verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val rowStaggers = listOf(0f, 0.5f, 0f, 0.5f, 0f)
                    rowStaggers.forEachIndexed { rowIdx, shiftFraction ->
                        Row(
                            modifier = Modifier.graphicsLayer {
                                translationX = (tileSize.toPx() + gap.toPx()) * shiftFraction
                            },
                            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
                        ) {
                            for (colIdx in 0 until 5) {
                                val artUrl = arts[(rowIdx * 3 + colIdx) % arts.size]
                                SmartImage(
                                    model = artUrl,
                                    contentDescription = null,
                                    targetSize = OtoPlaylistArtTargetSize,
                                    contentScale = ContentScale.Crop,
                                    shape = tileShape,
                                    modifier = Modifier.size(tileSize)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OtoPlaylistsEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = stringResource(R.string.presentation_batch_e_no_playlist_created),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.presentation_batch_e_new_playlist_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OtoPlaylistOptionsSheet(
    playlist: Playlist,
    isPinnedToHome: Boolean = false,
    hasPinnedHomeCards: Boolean = false,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onOpen: () -> Unit,
    onTogglePinToHome: () -> Unit = {},
    onReorderHomePins: () -> Unit = {},
    onDelete: () -> Unit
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
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatSongCount(playlist.songIds.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
            val colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            ListItem(
                headlineContent = { Text(stringResource(R.string.home_oto_play_all)) },
                leadingContent = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                colors = colors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onPlay()
                }
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.home_oto_shuffle_mix)) },
                leadingContent = { Icon(Icons.Rounded.Shuffle, contentDescription = null) },
                colors = colors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onShuffle()
                }
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.open)) },
                leadingContent = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null) },
                colors = colors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onOpen()
                }
            )
            ListItem(
                headlineContent = { Text(if (isPinnedToHome) "Unpin from Home" else "Pin to Home") },
                leadingContent = { Icon(androidx.compose.material.icons.Icons.Rounded.PushPin, contentDescription = null) },
                colors = colors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onTogglePinToHome()
                }
            )
            if (hasPinnedHomeCards) {
                ListItem(
                    headlineContent = { Text("Reorder Home cards") },
                    leadingContent = { Icon(androidx.compose.material.icons.Icons.Rounded.SwapVert, contentDescription = null) },
                    colors = colors,
                    modifier = Modifier.clickable {
                        onDismiss()
                        onReorderHomePins()
                    }
                )
            }
            ListItem(
                headlineContent = {
                    Text(
                        text = stringResource(R.string.delete_action),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                colors = colors,
                modifier = Modifier.clickable {
                    onDismiss()
                    onDelete()
                }
            )
        }
    }
}
