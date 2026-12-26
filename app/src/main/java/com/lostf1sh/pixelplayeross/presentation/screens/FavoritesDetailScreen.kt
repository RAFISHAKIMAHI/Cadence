package com.lostf1sh.pixelplayeross.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import androidx.window.core.layout.WindowSizeClass
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.data.model.SortOption
import com.lostf1sh.pixelplayeross.presentation.components.LibrarySortBottomSheet
import com.lostf1sh.pixelplayeross.presentation.components.MiniPlayerHeight
import com.lostf1sh.pixelplayeross.presentation.components.OtoDetailActionRow
import com.lostf1sh.pixelplayeross.presentation.components.OtoDetailBackButton
import com.lostf1sh.pixelplayeross.presentation.components.OtoDetailBannerHeader
import com.lostf1sh.pixelplayeross.presentation.components.PlaylistBottomSheet
import com.lostf1sh.pixelplayeross.presentation.components.SongInfoBottomSheet
import com.lostf1sh.pixelplayeross.presentation.components.rememberModalSheetState
import com.lostf1sh.pixelplayeross.presentation.components.rememberSwipeToQueue
import com.lostf1sh.pixelplayeross.presentation.components.resolveNavBarOccupiedHeight
import com.lostf1sh.pixelplayeross.presentation.components.subcomps.EnhancedSongListItem
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafely
import com.lostf1sh.pixelplayeross.presentation.utils.getSegmentedItemShape
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlaylistViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FavoritesDetailScreen(
    playerViewModel: PlayerViewModel,
    navController: NavController,
    playlistViewModel: PlaylistViewModel = hiltViewModel(),
) {
    val favoritesTitle = stringResource(R.string.home_oto_action_favorites)
    val toastAddedToQueue = stringResource(R.string.toast_added_to_queue)
    val favoriteSongIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val playerUiState by playerViewModel.playerUiState.collectAsStateWithLifecycle()
    val bannerArtworkShape by playerViewModel.bannerArtworkShape.collectAsStateWithLifecycle()
    val bannerAnimationEnabled by playerViewModel.bannerAnimationEnabled.collectAsStateWithLifecycle()
    val currentSongId by remember {
        playerViewModel.stablePlayerState.map { it.currentSong?.id }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember {
        playerViewModel.stablePlayerState.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val isShuffleEnabled by remember {
        playerViewModel.stablePlayerState.map { it.isShuffleEnabled }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val selectedSongForInfo by playerViewModel.selectedSongForInfo.collectAsStateWithLifecycle()
    val swipeToQueue = rememberSwipeToQueue(playerViewModel)

    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val useNavigationRail = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode, useNavigationRail)

    var favoriteSongs by remember { mutableStateOf<ImmutableList<Song>>(persistentListOf()) }
    var isLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(
        favoriteSongIds,
        playerUiState.currentFavoriteSortOption,
        playerUiState.currentStorageFilter
    ) {
        favoriteSongs = playerViewModel
            .getSortedFavoriteSongs(playerUiState.currentFavoriteSortOption)
            .toImmutableList()
        isLoaded = true
    }

    val lazyListState = rememberLazyListState()
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showAddAllToPlaylistSheet by remember { mutableStateOf(false) }
    var showSongInfoSheet by remember { mutableStateOf(false) }
    var showSongPlaylistSheet by remember { mutableStateOf(false) }

    val isWideAdaptive = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsWideAdaptiveLayout()
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val onPlayAllFavorites: () -> Unit = {
        if (favoriteSongs.isNotEmpty()) {
            playerViewModel.playSongs(favoriteSongs, favoriteSongs.first(), favoritesTitle)
            if (isShuffleEnabled) playerViewModel.toggleShuffle()
        }
    }
    val onShuffleFavorites: () -> Unit = {
        if (favoriteSongs.isNotEmpty()) {
            playerViewModel.playSongsShuffled(
                songsToPlay = favoriteSongs,
                queueName = favoritesTitle,
                startAtZero = true
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (!isLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator()
            }
        } else if (isWideAdaptive) {
            com.lostf1sh.pixelplayeross.presentation.components.OtoDetailSplitPaneLayout(
                title = favoritesTitle,
                songs = favoriteSongs,
                bannerArtworkShape = bannerArtworkShape,
                bannerAnimationEnabled = bannerAnimationEnabled,
                actionsEnabled = favoriteSongs.isNotEmpty(),
                onBackClick = { navController.popBackStack() },
                onPlayAll = onPlayAllFavorites,
                onShuffle = onShuffleFavorites,
                onMoreOptions = { showOptionsSheet = true },
                bottomPlayerInset = MiniPlayerHeight + systemNavBarInset + 16.dp
            ) { rightModifier ->
                if (favoriteSongs.isEmpty()) {
                    Box(
                        modifier = rightModifier.padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.favorites_empty_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.favorites_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = lazyListState,
                        modifier = rightModifier,
                        contentPadding = PaddingValues(
                            top = statusBarInset + 12.dp,
                            bottom = systemNavBarInset + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        itemsIndexed(
                            items = favoriteSongs,
                            key = { _, song -> song.id },
                            contentType = { _, _ -> "song" }
                        ) { index, song ->
                            EnhancedSongListItem(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                song = song,
                                customShape = getSegmentedItemShape(index, favoriteSongs.size),
                                isCurrentSong = currentSongId == song.id,
                                isPlaying = currentSongId == song.id && isPlaying,
                                onClick = {
                                    playerViewModel.showAndPlaySong(
                                        song,
                                        favoriteSongs,
                                        favoritesTitle,
                                        isVoluntaryPlay = false
                                    )
                                },
                                onSwipeToQueue = swipeToQueue?.let { { it(song) } },
                                onMoreOptionsClick = {
                                    playerViewModel.selectSongForInfo(song)
                                    showSongInfoSheet = true
                                }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MiniPlayerHeight + systemNavBarInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "favorites_banner_header", contentType = "banner_header") {
                    OtoDetailBannerHeader(
                        title = favoritesTitle,
                        songs = favoriteSongs,
                        scrollState = lazyListState,
                        bannerArtworkShape = bannerArtworkShape,
                        bannerAnimationEnabled = bannerAnimationEnabled
                    )
                }

                item(key = "favorites_action_row", contentType = "action_row") {
                    OtoDetailActionRow(
                        enabled = favoriteSongs.isNotEmpty(),
                        onPlayAll = onPlayAllFavorites,
                        onShuffle = onShuffleFavorites,
                        onMoreOptions = { showOptionsSheet = true },
                        moreOptionsEnabled = true
                    )
                }

                if (favoriteSongs.isEmpty()) {
                    item(key = "favorites_empty_state", contentType = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.favorites_empty_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.favorites_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = favoriteSongs,
                        key = { _, song -> song.id },
                        contentType = { _, _ -> "song" }
                    ) { index, song ->
                        EnhancedSongListItem(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            song = song,
                            customShape = getSegmentedItemShape(index, favoriteSongs.size),
                            isCurrentSong = currentSongId == song.id,
                            isPlaying = currentSongId == song.id && isPlaying,
                            onClick = {
                                playerViewModel.showAndPlaySong(
                                    song,
                                    favoriteSongs,
                                    favoritesTitle,
                                    isVoluntaryPlay = false
                                )
                            },
                            onSwipeToQueue = swipeToQueue?.let { { it(song) } },
                            onMoreOptionsClick = {
                                playerViewModel.selectSongForInfo(song)
                                showSongInfoSheet = true
                            }
                        )
                    }
                }
            }
        }

        if (!isWideAdaptive) {
            // Bottom subtle fade for mini-player readability
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(80.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
            )

            OtoDetailBackButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
    }

    if (showOptionsSheet) {
        val sheetState = rememberModalSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.detail_options_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = favoritesTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val hasSongs = favoriteSongs.isNotEmpty()
                val totalOptions = if (hasSongs) 3 else 1
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DetailOptionSheetRow(
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        label = stringResource(R.string.presentation_batch_b_sort_songs),
                        shape = getSegmentedItemShape(0, totalOptions),
                        onClick = {
                            showOptionsSheet = false
                            showSortSheet = true
                        }
                    )
                    if (hasSongs) {
                        DetailOptionSheetRow(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = stringResource(R.string.detail_action_add_all_to_queue),
                            shape = getSegmentedItemShape(1, totalOptions),
                            onClick = {
                                showOptionsSheet = false
                                favoriteSongs.forEach { playerViewModel.addSongToQueue(it) }
                                playerViewModel.sendToast(toastAddedToQueue)
                            }
                        )
                        DetailOptionSheetRow(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = stringResource(R.string.detail_action_add_all_to_playlist),
                            shape = getSegmentedItemShape(2, totalOptions),
                            onClick = {
                                showOptionsSheet = false
                                showAddAllToPlaylistSheet = true
                            }
                        )
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        LibrarySortBottomSheet(
            title = stringResource(R.string.presentation_batch_b_sort_songs),
            options = remember { SortOption.LIKED.toImmutableList() },
            selectedOption = playerUiState.currentFavoriteSortOption,
            onDismiss = { showSortSheet = false },
            onOptionSelected = { option ->
                playerViewModel.sortFavoriteSongs(option)
                showSortSheet = false
            }
        )
    }

    if (showAddAllToPlaylistSheet && favoriteSongs.isNotEmpty()) {
        val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
        PlaylistBottomSheet(
            playlistUiState = playlistUiState,
            songs = favoriteSongs,
            onDismiss = { showAddAllToPlaylistSheet = false },
            bottomBarHeight = bottomBarHeightDp,
            playerViewModel = playerViewModel
        )
    }

    if (showSongInfoSheet && selectedSongForInfo != null) {
        val song = selectedSongForInfo!!
        SongInfoBottomSheet(
            song = song,
            isFavorite = favoriteSongIds.contains(song.id),
            onToggleFavorite = { playerViewModel.toggleFavoriteSpecificSong(song) },
            onDismiss = { showSongInfoSheet = false },
            onPlaySong = {
                playerViewModel.showAndPlaySong(song, favoriteSongs, favoritesTitle, isVoluntaryPlay = false)
                showSongInfoSheet = false
            },
            onAddToQueue = {
                playerViewModel.addSongToQueue(song)
                showSongInfoSheet = false
                playerViewModel.sendToast(toastAddedToQueue)
            },
            onAddNextToQueue = {
                playerViewModel.addSongNextToQueue(song)
                showSongInfoSheet = false
            },
            onAddToPlayList = {
                showSongPlaylistSheet = true
            },
            onDeleteFromDevice = playerViewModel::deleteFromDevice,
            onNavigateToAlbum = {
                navController.navigateSafely(Screen.AlbumDetail.createRoute(song.albumId))
                showSongInfoSheet = false
            },
            onNavigateToArtist = {
                navController.navigateSafely(Screen.ArtistDetail.createRoute(song.artistId))
                showSongInfoSheet = false
            },
            onNavigateToArtistById = { artistId ->
                navController.navigateSafely(Screen.ArtistDetail.createRoute(artistId))
                showSongInfoSheet = false
            },
            onNavigateToGenre = {
                song.genre?.let {
                    navController.navigateSafely(
                        Screen.GenreDetail.createRoute(java.net.URLEncoder.encode(it, "UTF-8"))
                    )
                }
                showSongInfoSheet = false
            },
            onEditSong = { newTitle, newArtist, newAlbum, newAlbumArtist, newComposer, newGenre, newLyrics, newTrackNumber, newDiscNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArtUpdate, customMetadataChanges ->
                playerViewModel.editSongMetadata(
                    song,
                    newTitle,
                    newArtist,
                    newAlbum,
                    newAlbumArtist,
                    newComposer,
                    newGenre,
                    newLyrics,
                    newTrackNumber,
                    newDiscNumber,
                    replayGainTrackGainDb,
                    replayGainAlbumGainDb,
                    coverArtUpdate,
                    customMetadataChanges
                )
            },
            removeFromListTrigger = {
                playerViewModel.toggleFavoriteSpecificSong(song)
            }
        )

        if (showSongPlaylistSheet) {
            val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
            PlaylistBottomSheet(
                playlistUiState = playlistUiState,
                songs = persistentListOf(song),
                onDismiss = { showSongPlaylistSheet = false },
                bottomBarHeight = bottomBarHeightDp,
                playerViewModel = playerViewModel
            )
        }
    }
}

@Composable
internal fun DetailOptionSheetRow(
    icon: ImageVector,
    label: String,
    shape: Shape,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tint
        )
    }
}
