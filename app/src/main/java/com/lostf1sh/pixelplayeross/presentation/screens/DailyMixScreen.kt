package com.lostf1sh.pixelplayeross.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import androidx.window.core.layout.WindowSizeClass
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Song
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
import com.lostf1sh.pixelplayeross.presentation.viewmodel.HomeOtoViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.MainViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlaylistViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.SmartMixTarget
import com.lostf1sh.pixelplayeross.presentation.viewmodel.SmartMixViewModel
import com.lostf1sh.pixelplayeross.utils.traceSection
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class MixScreenType {
    DAILY,
    REDISCOVER,
    YOUR_MIX
}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DailyMixScreen(
    mainViewModel: MainViewModel = hiltViewModel(),
    playlistViewModel: PlaylistViewModel = hiltViewModel(),
    playerViewModel: PlayerViewModel,
    navController: NavController,
    smartMixViewModel: SmartMixViewModel = hiltViewModel(),
    homeOtoViewModel: HomeOtoViewModel = hiltViewModel(),
    mixType: MixScreenType = MixScreenType.DAILY,
) = traceSection("DailyMixScreen.Composition") {
    val mixTitle = when (mixType) {
        MixScreenType.DAILY -> stringResource(R.string.presentation_batch_b_daily_mix_title)
        MixScreenType.REDISCOVER -> stringResource(R.string.home_oto_mix_rediscover)
        MixScreenType.YOUR_MIX -> stringResource(R.string.home_your_mix_title)
    }
    val toastAddedToQueue = stringResource(R.string.toast_added_to_queue)
    val dailyMixSongsFlow: ImmutableList<Song> by playerViewModel.dailyMixSongs.collectAsStateWithLifecycle()
    val yourMixSongsFlow: ImmutableList<Song> by playerViewModel.yourMixSongs.collectAsStateWithLifecycle()
    val homeMixPreviewSongs: ImmutableList<Song> by playerViewModel.homeMixPreviewSongs.collectAsStateWithLifecycle()
    val otoUiState by homeOtoViewModel.uiState.collectAsStateWithLifecycle()
    val bannerArtworkShape by playerViewModel.bannerArtworkShape.collectAsStateWithLifecycle()
    val bannerAnimationEnabled by playerViewModel.bannerAnimationEnabled.collectAsStateWithLifecycle()

    val dailyMixSongs: ImmutableList<Song> = remember(
        mixType,
        dailyMixSongsFlow,
        yourMixSongsFlow,
        homeMixPreviewSongs,
        otoUiState.rediscoverSongs
    ) {
        when (mixType) {
            MixScreenType.DAILY -> dailyMixSongsFlow
            MixScreenType.REDISCOVER -> otoUiState.rediscoverSongs
            MixScreenType.YOUR_MIX -> when {
                yourMixSongsFlow.isNotEmpty() -> yourMixSongsFlow
                dailyMixSongsFlow.isNotEmpty() -> dailyMixSongsFlow
                else -> homeMixPreviewSongs
            }
        }
    }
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
    val swipeToQueue = rememberSwipeToQueue(playerViewModel)
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val useNavigationRail = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsWideAdaptiveLayout()
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode, useNavigationRail)
    val favoriteSongIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val selectedSongForInfo by playerViewModel.selectedSongForInfo.collectAsStateWithLifecycle()

    val lazyListState = rememberLazyListState()
    var showSongInfoSheet by remember { mutableStateOf(false) }
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }
    var showMixOptionsSheet by remember { mutableStateOf(false) }
    var showAddAllToPlaylistSheet by remember { mutableStateOf(false) }

    if (showSongInfoSheet && selectedSongForInfo != null) {
        val song = selectedSongForInfo!!
        val removeFromListTrigger = remember(dailyMixSongs, mixType) {
            {
                if (mixType == MixScreenType.DAILY) {
                    playerViewModel.removeFromDailyMix(song.id)
                }
            }
        }
        SongInfoBottomSheet(
            song = song,
            isFavorite = favoriteSongIds.contains(song.id),
            onToggleFavorite = { playerViewModel.toggleFavoriteSpecificSong(song) },
            onDismiss = { showSongInfoSheet = false },
            onPlaySong = {
                playerViewModel.showAndPlaySong(song, dailyMixSongs, mixTitle, isVoluntaryPlay = false)
                showSongInfoSheet = false
            },
            onAddToQueue = {
                playerViewModel.addSongToQueue(song)
                showSongInfoSheet = false
            },
            onAddNextToQueue = {
                playerViewModel.addSongNextToQueue(song)
                showSongInfoSheet = false
            },
            onAddToPlayList = {
                showPlaylistBottomSheet = true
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
            removeFromListTrigger = removeFromListTrigger
        )

        if (showPlaylistBottomSheet) {
            val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
            PlaylistBottomSheet(
                playlistUiState = playlistUiState,
                songs = persistentListOf(song),
                onDismiss = { showPlaylistBottomSheet = false },
                bottomBarHeight = bottomBarHeightDp,
                playerViewModel = playerViewModel,
            )
        }
    }

    if (showMixOptionsSheet) {
        val sheetState = rememberModalSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMixOptionsSheet = false },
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
                        text = mixTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val showTune = mixType == MixScreenType.DAILY
                val hasSongs = dailyMixSongs.isNotEmpty()
                val totalOptions = (if (showTune) 1 else 0) + 1 + (if (hasSongs) 2 else 0)
                var idx = 0

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showTune) {
                        DetailOptionSheetRow(
                            icon = Icons.Rounded.AutoAwesome,
                            label = stringResource(R.string.mix_tune_today),
                            shape = getSegmentedItemShape(idx++, totalOptions),
                            onClick = {
                                showMixOptionsSheet = false
                                smartMixViewModel.open(SmartMixTarget.DailyMix)
                            }
                        )
                    }
                    DetailOptionSheetRow(
                        icon = Icons.Rounded.Refresh,
                        label = stringResource(R.string.detail_action_refresh_mix),
                        shape = getSegmentedItemShape(idx++, totalOptions),
                        onClick = {
                            showMixOptionsSheet = false
                            when (mixType) {
                                MixScreenType.REDISCOVER -> homeOtoViewModel.refresh(reshuffleRediscover = true)
                                MixScreenType.DAILY, MixScreenType.YOUR_MIX -> {
                                    playerViewModel.forceUpdateDailyMix()
                                    homeOtoViewModel.refresh(reshuffleRediscover = true)
                                }
                            }
                            playerViewModel.sendToast("Mix refreshed")
                        }
                    )
                    if (hasSongs) {
                        DetailOptionSheetRow(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = stringResource(R.string.detail_action_add_all_to_queue),
                            shape = getSegmentedItemShape(idx++, totalOptions),
                            onClick = {
                                showMixOptionsSheet = false
                                dailyMixSongs.forEach { playerViewModel.addSongToQueue(it) }
                                playerViewModel.sendToast(toastAddedToQueue)
                            }
                        )
                        DetailOptionSheetRow(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = stringResource(R.string.detail_action_add_all_to_playlist),
                            shape = getSegmentedItemShape(idx, totalOptions),
                            onClick = {
                                showMixOptionsSheet = false
                                showAddAllToPlaylistSheet = true
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddAllToPlaylistSheet && dailyMixSongs.isNotEmpty()) {
        val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
        PlaylistBottomSheet(
            playlistUiState = playlistUiState,
            songs = dailyMixSongs,
            onDismiss = { showAddAllToPlaylistSheet = false },
            bottomBarHeight = bottomBarHeightDp,
            playerViewModel = playerViewModel
        )
    }

    val isWideAdaptive = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsContentPaneWide(minWidthDp = 620f)
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val onPlayAllMix: () -> Unit = {
        if (dailyMixSongs.isNotEmpty()) {
            playerViewModel.playSongs(dailyMixSongs, dailyMixSongs.first(), mixTitle)
            if (isShuffleEnabled) playerViewModel.toggleShuffle()
        }
    }
    val onShuffleMix: () -> Unit = {
        if (dailyMixSongs.isNotEmpty()) {
            playerViewModel.playSongsShuffled(
                songsToPlay = dailyMixSongs,
                queueName = mixTitle,
                startAtZero = true,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        if (dailyMixSongs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator()
            }
        } else if (isWideAdaptive) {
            com.lostf1sh.pixelplayeross.presentation.components.OtoDetailSplitPaneLayout(
                title = mixTitle,
                songs = dailyMixSongs,
                bannerArtworkShape = bannerArtworkShape,
                bannerAnimationEnabled = bannerAnimationEnabled,
                actionsEnabled = dailyMixSongs.isNotEmpty(),
                onBackClick = { navController.popBackStack() },
                onPlayAll = onPlayAllMix,
                onShuffle = onShuffleMix,
                onMoreOptions = { showMixOptionsSheet = true },
                bottomPlayerInset = MiniPlayerHeight + systemNavBarInset + 16.dp
            ) { rightModifier ->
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
                        items = dailyMixSongs,
                        key = { _, song -> song.id },
                        contentType = { _, _ -> "song" }
                    ) { index, song ->
                        EnhancedSongListItem(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            song = song,
                            customShape = getSegmentedItemShape(index, dailyMixSongs.size),
                            isCurrentSong = currentSongId == song.id,
                            isPlaying = currentSongId == song.id && isPlaying,
                            onClick = {
                                playerViewModel.showAndPlaySong(song, dailyMixSongs, mixTitle, isVoluntaryPlay = false)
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
        } else {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = MiniPlayerHeight + systemNavBarInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "daily_mix_header", contentType = "banner_header") {
                    OtoDetailBannerHeader(
                        title = mixTitle,
                        songs = dailyMixSongs,
                        scrollState = lazyListState,
                        bannerArtworkShape = bannerArtworkShape,
                        bannerAnimationEnabled = bannerAnimationEnabled
                    )
                }

                item(key = "play_shuffle_buttons", contentType = "action_row") {
                    OtoDetailActionRow(
                        enabled = dailyMixSongs.isNotEmpty(),
                        onPlayAll = onPlayAllMix,
                        onShuffle = onShuffleMix,
                        onMoreOptions = { showMixOptionsSheet = true },
                        moreOptionsEnabled = true
                    )
                }

                itemsIndexed(
                    items = dailyMixSongs,
                    key = { _, song -> song.id },
                    contentType = { _, _ -> "song" }
                ) { index, song ->
                    EnhancedSongListItem(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        song = song,
                        customShape = getSegmentedItemShape(index, dailyMixSongs.size),
                        isCurrentSong = currentSongId == song.id,
                        isPlaying = currentSongId == song.id && isPlaying,
                        onClick = {
                            playerViewModel.showAndPlaySong(song, dailyMixSongs, mixTitle, isVoluntaryPlay = false)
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

        if (!isWideAdaptive) {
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
}
