package com.lostf1sh.pixelplayeross.presentation.screens

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import androidx.window.core.layout.WindowSizeClass
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.data.model.LibraryTabId
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.presentation.components.MiniPlayerHeight
import com.lostf1sh.pixelplayeross.presentation.components.OtoAlbumOptionsSheet
import com.lostf1sh.pixelplayeross.presentation.components.OtoFeaturedMixesCarousel
import com.lostf1sh.pixelplayeross.presentation.components.OtoFavoritesSection
import com.lostf1sh.pixelplayeross.presentation.components.OtoHomeSearchBar
import com.lostf1sh.pixelplayeross.presentation.components.OtoMixPreviewBottomSheet
import com.lostf1sh.pixelplayeross.presentation.components.OtoQuickActionsRow
import com.lostf1sh.pixelplayeross.presentation.components.OtoRecentArtistsSection
import com.lostf1sh.pixelplayeross.presentation.components.OtoRecentlyAddedSection
import com.lostf1sh.pixelplayeross.presentation.components.OtoRecentlyPlayedAlbumsSection
import com.lostf1sh.pixelplayeross.presentation.components.OtoTopAlbumsBannerSection
import com.lostf1sh.pixelplayeross.presentation.components.OtoTopArtistsSection
import com.lostf1sh.pixelplayeross.presentation.components.OtoVariableWidthSongShelfSection
import com.lostf1sh.pixelplayeross.presentation.components.RecentlyPlayedSongOptionsSheet
import com.lostf1sh.pixelplayeross.presentation.components.StatsOverviewCard
import com.lostf1sh.pixelplayeross.presentation.components.player.AudioOutputBottomSheet
import com.lostf1sh.pixelplayeross.presentation.components.rememberModalSheetState
import com.lostf1sh.pixelplayeross.presentation.components.resolveMainScreenBottomGradientHeight
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafely
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafelyReplacing
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateToTopLevelSafely
import com.lostf1sh.pixelplayeross.presentation.recap.RecapHomeCard
import com.lostf1sh.pixelplayeross.presentation.viewmodel.HomeOtoViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.RecapEntryViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.SettingsViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.StatsViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.StreamingProviderLoginViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.sharedPlayerViewModel
import com.lostf1sh.pixelplayeross.ui.theme.PixelPlayerStatusBarStyle
import com.lostf1sh.pixelplayeross.ui.theme.ShapeCache
import java.net.URLEncoder
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import com.lostf1sh.pixelplayeross.data.model.HomeAlbumsSort
import com.lostf1sh.pixelplayeross.data.model.HomeRecentlyAddedSort
import com.lostf1sh.pixelplayeross.data.model.HomeSectionId
import com.lostf1sh.pixelplayeross.presentation.components.MornyeFavoritesStageSection
import com.lostf1sh.pixelplayeross.presentation.components.MornyeFeaturedMixesStageSection
import com.lostf1sh.pixelplayeross.presentation.components.MornyeTopAlbumsStageSection
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private const val HomeLoadingPlaceholderMinDurationMillis = 0L
private const val HomeScrollRestoreGraceMillis = 1_500L

/** A Home song a long press opened options for, with the queue that playing it from there uses. */
private data class HomeSongOptions(
    val song: Song,
    val queueSongs: ImmutableList<Song>,
    val queueName: String,
    val playFromLibrary: Boolean = false
)

/** Active editorial mix preview modal state (Rediscover or Your Mix). */
private data class HomeMixPreviewSheetState(
    val title: String,
    val subtitle: String,
    val songs: ImmutableList<Song>,
    val queueName: String
)

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    paddingValuesParent: PaddingValues,
    playerViewModel: PlayerViewModel = sharedPlayerViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    @Suppress("UNUSED_PARAMETER")
    streamingLoginViewModel: StreamingProviderLoginViewModel = hiltViewModel(),
    onOpenSidebar: () -> Unit
) {
    val context = LocalContext.current
    val isBenchmarkMode = remember {
        (context as? android.app.Activity)?.intent?.getBooleanExtra("is_benchmark", false) ?: false
    }
    val statsViewModel: StatsViewModel = hiltViewModel()
    val recapEntryViewModel: RecapEntryViewModel = hiltViewModel()
    val homeOtoViewModel: HomeOtoViewModel = hiltViewModel()
    val playlistViewModel: com.lostf1sh.pixelplayeross.presentation.viewmodel.PlaylistViewModel = hiltViewModel()

    val dailyMixSongs by playerViewModel.dailyMixSongs.collectAsStateWithLifecycle()
    val curatedYourMixSongs by playerViewModel.yourMixSongs.collectAsStateWithLifecycle()
    val homeMixPreviewSongs by playerViewModel.homeMixPreviewSongs.collectAsStateWithLifecycle()
    val playbackHistory by playerViewModel.playbackHistory.collectAsStateWithLifecycle()
    val otoUiState by homeOtoViewModel.uiState.collectAsStateWithLifecycle()
    val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
    val pinnedHomePlaylistIds by playerViewModel.pinnedHomePlaylistIds.collectAsStateWithLifecycle()
    val unpinnedHomePlaylistIds by playerViewModel.unpinnedHomePlaylistIds.collectAsStateWithLifecycle()
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val homeStatsOverviewState by statsViewModel.homeOverviewState.collectAsStateWithLifecycle()
    val recapHomeCard by recapEntryViewModel.homeCard.collectAsStateWithLifecycle()
    val homeLayoutConfig by settingsViewModel.homeLayoutConfig.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val orderedPinnedPlaylists = remember(pinnedHomePlaylistIds, unpinnedHomePlaylistIds, playlistUiState.playlists) {
        val byId = playlistUiState.playlists.associateBy { it.id }
        val explicitOrder = pinnedHomePlaylistIds
            .filterNot { it in unpinnedHomePlaylistIds }
            .mapNotNull { byId[it] }
        val explicitIds = explicitOrder.mapTo(HashSet()) { it.id }
        val remainingDefault = playlistUiState.playlists
            .filter { it.id !in explicitIds && it.id !in unpinnedHomePlaylistIds }
        explicitOrder + remainingDefault
    }
    val pinnedCoverSongIds = remember(orderedPinnedPlaylists) {
        orderedPinnedPlaylists.flatMap { it.songIds.take(4) }.distinct()
    }
    val pinnedCoverSongs by remember(pinnedCoverSongIds, playerViewModel) {
        playerViewModel.observeSongs(pinnedCoverSongIds)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val pinnedPlaylistCards = remember(orderedPinnedPlaylists, pinnedCoverSongs) {
        val songsById = pinnedCoverSongs.associateBy { it.id }
        orderedPinnedPlaylists.map { playlist ->
            com.lostf1sh.pixelplayeross.presentation.components.PinnedHomePlaylistCard(
                playlist = playlist,
                coverSongs = playlist.songIds.take(4).mapNotNull { songsById[it] }.toImmutableList()
            )
        }.toImmutableList()
    }
    var pinnedPlaylistForActions by remember { mutableStateOf<com.lostf1sh.pixelplayeross.data.model.Playlist?>(null) }

    val displayedRecentlyAddedSongs = remember(
        homeMixPreviewSongs,
        homeLayoutConfig.recentlyAddedSort,
        homeLayoutConfig.recentlyAddedLimit
    ) {
        val sorted = when (homeLayoutConfig.recentlyAddedSort) {
            HomeRecentlyAddedSort.NEWEST_FIRST ->
                homeMixPreviewSongs.sortedByDescending { it.dateAdded }
            HomeRecentlyAddedSort.OLDEST_FIRST ->
                homeMixPreviewSongs.sortedBy { it.dateAdded }
            HomeRecentlyAddedSort.TITLE_ASC ->
                homeMixPreviewSongs.sortedBy { it.title.lowercase() }
        }
        sorted.take(homeLayoutConfig.recentlyAddedLimit).toImmutableList()
    }

    val displayedRecentAlbums = remember(
        otoUiState.recentlyPlayedAlbums,
        homeLayoutConfig.recentAlbumsSort,
        homeLayoutConfig.recentAlbumsLimit
    ) {
        val sorted = when (homeLayoutConfig.recentAlbumsSort) {
            HomeAlbumsSort.RECENTLY_PLAYED ->
                otoUiState.recentlyPlayedAlbums
            HomeAlbumsSort.NAME_ASC ->
                otoUiState.recentlyPlayedAlbums.sortedBy { it.title.lowercase() }
            HomeAlbumsSort.MOST_SONGS ->
                otoUiState.recentlyPlayedAlbums.sortedByDescending { it.songCount }
        }
        sorted.take(homeLayoutConfig.recentAlbumsLimit).toImmutableList()
    }

    val yourMixSongs = remember(curatedYourMixSongs, dailyMixSongs, homeMixPreviewSongs) {
        when {
            curatedYourMixSongs.isNotEmpty() -> curatedYourMixSongs
            dailyMixSongs.isNotEmpty() -> dailyMixSongs
            else -> homeMixPreviewSongs
        }
    }

    val hasAnyLibraryContent = yourMixSongs.isNotEmpty() ||
        homeMixPreviewSongs.isNotEmpty() ||
        otoUiState.recentlyPlayedAlbums.isNotEmpty() ||
        otoUiState.recentArtists.isNotEmpty()

    var homePlaceholderRefreshGeneration by rememberSaveable { mutableIntStateOf(0) }
    var hasHomeLoadingMinimumElapsed by rememberSaveable(homePlaceholderRefreshGeneration) {
        mutableStateOf(false)
    }

    LaunchedEffect(homePlaceholderRefreshGeneration, hasAnyLibraryContent) {
        if (!hasAnyLibraryContent) {
            hasHomeLoadingMinimumElapsed = false
            delay(HomeLoadingPlaceholderMinDurationMillis)
            hasHomeLoadingMinimumElapsed = true
        } else {
            hasHomeLoadingMinimumElapsed = true
        }
    }

    // Refresh recent albums and recent artists whenever playback history updates.
    LaunchedEffect(playbackHistory.size) {
        if (playbackHistory.isNotEmpty()) {
            homeOtoViewModel.refresh()
        }
    }

    val shouldShowLoadingPlaceholder = !hasAnyLibraryContent && !hasHomeLoadingMinimumElapsed

    ReportDrawnWhen {
        hasAnyLibraryContent || hasHomeLoadingMinimumElapsed || isBenchmarkMode
    }

    val yourMixQueueName = stringResource(R.string.home_your_mix_queue_name)
    val recentlyAddedQueueName = stringResource(R.string.home_oto_recently_added_songs)
    val recentlyPlayedQueueName = stringResource(R.string.home_oto_recently_played_songs)
    val onRepeatQueueName = stringResource(R.string.home_oto_on_repeat)
    val topTracksQueueName = stringResource(R.string.home_oto_top_tracks)
    val favoritesQueueName = stringResource(R.string.home_oto_favorites)
    val rediscoverTitle = stringResource(R.string.home_oto_mix_rediscover)
    val rediscoverSubtitle = stringResource(R.string.home_oto_mix_rediscover_subtitle)
    val yourMixCardTitle = stringResource(R.string.home_oto_mix_your_mix)
    val yourMixCardSubtitle = stringResource(R.string.home_oto_mix_your_mix_subtitle)
    val mostPlayedQueueName = stringResource(R.string.home_oto_action_most_played)
    val homeArchConfig = settingsUiState.homeArchEffectConfig
    val homeMotionConfig = settingsUiState.homeExpressiveMotionConfig
    val mornyeStyleEnabled = settingsUiState.homeMornyeCardStyle
    val mornyeMixButtonShape = settingsUiState.homeMornyeMixPlayButtonShape
    val homeMotionScheme = MaterialTheme.motionScheme
    val sectionItemFadeIn = remember(homeMotionScheme) { homeMotionScheme.defaultEffectsSpec<Float>() }
    val sectionItemPlacement = remember(homeMotionScheme) {
        homeMotionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    }
    val sectionItemFadeOut = remember(homeMotionScheme) { homeMotionScheme.fastEffectsSpec<Float>() }

    val initialCurrentSong = remember(playerViewModel) {
        playerViewModel.stablePlayerState.value.currentSong
    }
    val currentSong by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.currentSong }
    }.collectAsStateWithLifecycle(initialValue = initialCurrentSong)
    val initialIsPlaying = remember(playerViewModel) {
        playerViewModel.stablePlayerState.value.isPlaying
    }
    val isPlaying by remember(playerViewModel.stablePlayerState) {
        playerViewModel.stablePlayerState.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = initialIsPlaying)

    val bottomPadding = if (currentSong != null) MiniPlayerHeight else 0.dp
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val isWideAdaptive = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsWideAdaptiveLayout()
    val isWideContent = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsContentPaneWide(minWidthDp = 520f)
    val hasNavigationRail = com.lostf1sh.pixelplayeross.presentation.utils.rememberUseNavigationRail()
    val useRedesignedTablet = com.lostf1sh.pixelplayeross.presentation.utils.LocalUseRedesignedTabletInterface.current
    val isCompactHeight = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsCompactHeightLandscape()
    val effectiveBottomPadding = if (hasNavigationRail && !useRedesignedTablet) 0.dp else bottomPadding
    val bottomGradientHeight = resolveMainScreenBottomGradientHeight(navBarCompactMode, hasNavigationRail || useRedesignedTablet)
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    var showAudioOutputSheet by remember { mutableStateOf(false) }
    var songForOptions by remember { mutableStateOf<HomeSongOptions?>(null) }
    var albumForOptions by remember { mutableStateOf<Album?>(null) }
    var activeMixPreviewSheet by remember { mutableStateOf<HomeMixPreviewSheetState?>(null) }

    val audioOutputSheetState = rememberModalSheetState()
    val scope = rememberCoroutineScope()

    val openLibraryTab: (LibraryTabId) -> Unit = remember(playerViewModel, navController) {
        { tabId ->
            playerViewModel.requestLibraryTab(tabId)
            navController.navigateToTopLevelSafely(Screen.Library.route)
        }
    }

    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    var savedScrollIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedScrollOffset by rememberSaveable { mutableIntStateOf(0) }
    var needsScrollRestore by rememberSaveable { mutableStateOf(false) }
    val lifecycleState = lifecycleOwner.lifecycle.currentStateAsState()
    val isHomeResumed by remember(lifecycleState) {
        derivedStateOf { lifecycleState.value.isAtLeast(Lifecycle.State.RESUMED) }
    }

    DisposableEffect(lifecycleOwner, listState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                savedScrollIndex = listState.firstVisibleItemIndex
                savedScrollOffset = listState.firstVisibleItemScrollOffset
                needsScrollRestore = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(
        needsScrollRestore,
        isHomeResumed,
        hasAnyLibraryContent,
        homeMixPreviewSongs.size,
        otoUiState.recentlyPlayedAlbums.size,
        otoUiState.recentArtists.size,
        homeStatsOverviewState,
        recapHomeCard,
        effectiveBottomPadding
    ) {
        if (!needsScrollRestore || !isHomeResumed) return@LaunchedEffect
        val totalItems = listState.layoutInfo.totalItemsCount
        if (totalItems == 0) return@LaunchedEffect
        val targetIndex = savedScrollIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
        listState.scrollToItem(targetIndex, savedScrollOffset)
        if (listState.firstVisibleItemIndex == savedScrollIndex &&
            listState.firstVisibleItemScrollOffset == savedScrollOffset
        ) {
            needsScrollRestore = false
        }
    }

    LaunchedEffect(needsScrollRestore, isHomeResumed) {
        if (!needsScrollRestore || !isHomeResumed) return@LaunchedEffect
        launch {
            listState.interactionSource.interactions
                .filterIsInstance<DragInteraction.Start>()
                .first()
            needsScrollRestore = false
        }
        delay(HomeScrollRestoreGraceMillis)
        needsScrollRestore = false
    }

    PixelPlayerStatusBarStyle(color = MaterialTheme.colorScheme.background)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val pinnedTopHeaderHeight = statusBarTopPadding +
            com.lostf1sh.pixelplayeross.presentation.utils.ADAPTIVE_TOP_BAR_TOP_OFFSET +
            com.lostf1sh.pixelplayeross.presentation.utils.ADAPTIVE_TOP_BAR_HEIGHT +
            settingsUiState.homeHeaderSpacingDp.dp

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = pinnedTopHeaderHeight,
                bottom = paddingValuesParent.calculateBottomPadding() +
                    (if (hasNavigationRail) 24.dp else 38.dp) + effectiveBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(if (isWideAdaptive) 18.dp else 22.dp)
        ) {
            // Seasonal Recap card (December to mid-January, until dismissed)
            recapHomeCard?.let { entry ->
                item(
                    key = "recap_home_card",
                    contentType = "recap_home_card"
                ) {
                    RecapHomeCard(
                        entry = entry,
                        onOpen = { navController.navigateSafely(Screen.Recap.createRoute(entry.year)) },
                        onDismiss = { recapEntryViewModel.dismissHomeCard(entry.year) },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            if (!hasAnyLibraryContent) {
                if (homeLayoutConfig.isVisible(HomeSectionId.QUICK_ACTIONS)) {
                    item(
                        key = "oto_quick_actions",
                        contentType = "oto_quick_actions"
                    ) {
                        OtoQuickActionsRow(
                            onHistoryClick = { navController.navigateSafely(Screen.RecentlyPlayed.route) },
                            onFavoritesClick = { navController.navigateSafely(Screen.Favorites.route) },
                            onMostPlayedClick = {
                                if (useRedesignedTablet) {
                                    navController.navigateToTopLevelSafely(Screen.Stats.route)
                                } else {
                                    navController.navigateSafely(Screen.Stats.route)
                                }
                            },
                            onMostPlayedLongClick = {
                                if (useRedesignedTablet) {
                                    navController.navigateToTopLevelSafely(Screen.Stats.route)
                                } else {
                                    navController.navigateSafely(Screen.Stats.route)
                                }
                            },
                            onShuffleClick = { playerViewModel.shuffleAllSongs(queueName = yourMixQueueName) },
                            compactChips = isWideContent
                        )
                    }
                }
                item(
                    key = "home_empty_or_loading",
                    contentType = "home_empty_or_loading"
                ) {
                    if (shouldShowLoadingPlaceholder) {
                        HomeLoadingPlaceholder()
                    } else {
                        HomeEmptyPlaceholder(
                            onRefresh = {
                                homePlaceholderRefreshGeneration++
                                settingsViewModel.refreshLibrary()
                                playerViewModel.forceUpdateDailyMix()
                                homeOtoViewModel.refresh()
                            }
                        )
                    }
                }
            } else {
                homeLayoutConfig.visibleSections.forEach { section ->
                    when (section) {
                        HomeSectionId.QUICK_ACTIONS -> {
                            item(
                                key = "oto_quick_actions",
                                contentType = "oto_quick_actions"
                            ) {
                                OtoQuickActionsRow(
                                    onHistoryClick = {
                                        navController.navigateSafely(Screen.RecentlyPlayed.route)
                                    },
                                    onFavoritesClick = {
                                        navController.navigateSafely(Screen.Favorites.route)
                                    },
                                    onMostPlayedClick = {
                                        if (useRedesignedTablet) {
                                            navController.navigateToTopLevelSafely(Screen.Stats.route)
                                        } else {
                                            navController.navigateSafely(Screen.Stats.route)
                                        }
                                    },
                                    onMostPlayedLongClick = {
                                        val mostPlayed = otoUiState.mostPlayedSongs
                                        if (mostPlayed.isNotEmpty()) {
                                            playerViewModel.showAndPlaySong(
                                                song = mostPlayed.first(),
                                                contextSongs = mostPlayed,
                                                queueName = mostPlayedQueueName
                                            )
                                        } else if (useRedesignedTablet) {
                                            navController.navigateToTopLevelSafely(Screen.Stats.route)
                                        } else {
                                            navController.navigateSafely(Screen.Stats.route)
                                        }
                                    },
                                    onShuffleClick = {
                                        playerViewModel.shuffleAllSongs(queueName = yourMixQueueName)
                                    },
                                    compactChips = isWideContent,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = sectionItemFadeIn,
                                        placementSpec = sectionItemPlacement,
                                        fadeOutSpec = sectionItemFadeOut
                                    )
                                )
                            }
                        }

                        HomeSectionId.FEATURED_MIXES -> {
                            val hasTimeMix = dailyMixSongs.isNotEmpty() || yourMixSongs.isNotEmpty()
                            val hasRediscover = otoUiState.rediscoverSongs.isNotEmpty()
                            val hasYourMix = yourMixSongs.isNotEmpty()
                            if (hasTimeMix || hasRediscover || hasYourMix || pinnedPlaylistCards.isNotEmpty()) {
                                item(
                                    key = "oto_featured_mixes",
                                    contentType = "oto_featured_mixes"
                                ) {
                                    if (homeLayoutConfig.mornyeFeaturedMixes) {
                                        val immutableDailyMix = remember(dailyMixSongs) { dailyMixSongs.toImmutableList() }
                                        val immutableYourMix = remember(yourMixSongs) { yourMixSongs.toImmutableList() }
                                        MornyeFeaturedMixesStageSection(
                                            dailyMixSongs = immutableDailyMix,
                                            rediscoverSongs = otoUiState.rediscoverSongs,
                                            yourMixSongs = immutableYourMix,
                                            pinnedPlaylists = pinnedPlaylistCards,
                                            mixPlayButtonShape = mornyeMixButtonShape,
                                            currentSongId = currentSong?.id,
                                            isPlaying = isPlaying,
                                            onPlayPause = { playerViewModel.playPause() },
                                            onTimeOfDayMixClick = {
                                                if (dailyMixSongs.isNotEmpty()) {
                                                    navController.navigateSafely(Screen.DailyMixScreen.route)
                                                } else {
                                                    navController.navigateSafely(Screen.YourMix.route)
                                                }
                                            },
                                            onPlayTimeOfDayMix = {
                                                val songs = if (dailyMixSongs.isNotEmpty()) dailyMixSongs else yourMixSongs
                                                if (songs.isNotEmpty()) {
                                                    playerViewModel.showAndPlaySong(
                                                        song = songs.first(),
                                                        contextSongs = songs,
                                                        queueName = yourMixQueueName
                                                    )
                                                }
                                            },
                                            onRediscoverClick = {
                                                navController.navigateSafely(Screen.RediscoverMix.route)
                                            },
                                            onPlayRediscover = {
                                                val songs = otoUiState.rediscoverSongs
                                                if (songs.isNotEmpty()) {
                                                    playerViewModel.showAndPlaySong(
                                                        song = songs.first(),
                                                        contextSongs = songs,
                                                        queueName = rediscoverTitle
                                                    )
                                                }
                                            },
                                            onYourMixClick = {
                                                navController.navigateSafely(Screen.YourMix.route)
                                            },
                                            onPlayYourMix = {
                                                if (yourMixSongs.isNotEmpty()) {
                                                    playerViewModel.showAndPlaySong(
                                                        song = yourMixSongs.first(),
                                                        contextSongs = yourMixSongs,
                                                        queueName = yourMixCardTitle
                                                    )
                                                }
                                            },
                                            onPinnedPlaylistClick = { playlist ->
                                                navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                                            },
                                            onPlayPinnedPlaylist = { playlist ->
                                                scope.launch {
                                                    val fetched = playerViewModel.getSongs(playlist.songIds)
                                                    val byId = fetched.associateBy { it.id }
                                                    val ordered = playlist.songIds.mapNotNull { byId[it] }
                                                    if (ordered.isNotEmpty()) {
                                                        playerViewModel.playSongs(
                                                            songsToPlay = ordered,
                                                            startSong = ordered.first(),
                                                            queueName = playlist.name,
                                                            playlistId = playlist.id
                                                        )
                                                    } else {
                                                        navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                                                    }
                                                }
                                            },
                                            onPinnedPlaylistLongClick = { playlist ->
                                                pinnedPlaylistForActions = playlist
                                            },
                                            archEffectEnabled = homeArchConfig.featuredMixes,
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = sectionItemFadeIn,
                                                placementSpec = sectionItemPlacement,
                                                fadeOutSpec = sectionItemFadeOut
                                            )
                                        )
                                    } else {
                                        OtoFeaturedMixesCarousel(
                                            hasDailyMix = hasTimeMix,
                                            hasRediscover = hasRediscover,
                                            hasYourMix = hasYourMix,
                                            pinnedPlaylists = pinnedPlaylistCards,
                                            onPinnedPlaylistClick = { playlist ->
                                                navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                                            },
                                            onPinnedPlaylistLongClick = { playlist ->
                                                pinnedPlaylistForActions = playlist
                                            },
                                            cardWidth = if (isWideContent) 216.dp else 190.dp,
                                            archEffectEnabled = homeArchConfig.featuredMixes,
                                            expressiveCarouselEnabled = homeMotionConfig.featuredMixesCarousel,
                                            onTimeOfDayMixClick = {
                                                if (dailyMixSongs.isNotEmpty()) {
                                                    navController.navigateSafely(Screen.DailyMixScreen.route)
                                                } else {
                                                    navController.navigateSafely(Screen.YourMix.route)
                                                }
                                            },
                                            onRediscoverClick = {
                                                navController.navigateSafely(Screen.RediscoverMix.route)
                                            },
                                            onYourMixClick = {
                                                navController.navigateSafely(Screen.YourMix.route)
                                            },
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = sectionItemFadeIn,
                                                placementSpec = sectionItemPlacement,
                                                fadeOutSpec = sectionItemFadeOut
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        HomeSectionId.RECENTLY_PLAYED_SONGS -> {
                            if (otoUiState.recentlyPlayedSongs.isNotEmpty()) {
                                item(
                                    key = "oto_recently_played_songs",
                                    contentType = "oto_variable_song_shelf"
                                ) {
                                    OtoVariableWidthSongShelfSection(
                                        title = recentlyPlayedQueueName,
                                        songs = otoUiState.recentlyPlayedSongs,
                                        currentSongId = currentSong?.id,
                                        isPlaying = isPlaying,
                                        archEffectEnabled = homeArchConfig.songShelves,
                                        onSongClick = { song ->
                                            playerViewModel.showAndPlaySong(
                                                song = song,
                                                contextSongs = otoUiState.recentlyPlayedSongs,
                                                queueName = recentlyPlayedQueueName
                                            )
                                        },
                                        onSongLongClick = { song ->
                                            songForOptions = HomeSongOptions(
                                                song = song,
                                                queueSongs = otoUiState.recentlyPlayedSongs,
                                                queueName = recentlyPlayedQueueName
                                            )
                                        },
                                        onSeeAllClick = {
                                            navController.navigateSafely(Screen.RecentlyPlayed.route)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = sectionItemFadeIn,
                                            placementSpec = sectionItemPlacement,
                                            fadeOutSpec = sectionItemFadeOut
                                        )
                                    )
                                }
                            }
                        }

                        HomeSectionId.RECENTLY_ADDED -> {
                            if (displayedRecentlyAddedSongs.isNotEmpty()) {
                                item(
                                    key = "oto_recently_added_songs",
                                    contentType = "oto_recently_added_songs"
                                ) {
                                    OtoRecentlyAddedSection(
                                        songs = displayedRecentlyAddedSongs,
                                        currentSongId = currentSong?.id,
                                        isPlaying = isPlaying,
                                        archEffectEnabled = homeArchConfig.songShelves,
                                        onSongClick = { song ->
                                            playerViewModel.showAndPlaySong(
                                                song = song,
                                                contextSongs = displayedRecentlyAddedSongs,
                                                queueName = recentlyAddedQueueName
                                            )
                                        },
                                        onSongLongClick = { song ->
                                            songForOptions = HomeSongOptions(
                                                song = song,
                                                queueSongs = displayedRecentlyAddedSongs,
                                                queueName = recentlyAddedQueueName
                                            )
                                        },
                                        onSeeAllClick = {
                                            navController.navigateToTopLevelSafely(Screen.Songs.route)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = sectionItemFadeIn,
                                            placementSpec = sectionItemPlacement,
                                            fadeOutSpec = sectionItemFadeOut
                                        )
                                    )
                                }
                            }
                        }

                        HomeSectionId.RECENTLY_PLAYED_ALBUMS -> {
                            if (displayedRecentAlbums.isNotEmpty()) {
                                item(
                                    key = "oto_recently_played_albums",
                                    contentType = "oto_recently_played_albums"
                                ) {
                                    OtoRecentlyPlayedAlbumsSection(
                                        albums = displayedRecentAlbums,
                                        archEffectEnabled = homeArchConfig.albumCarousels,
                                        edgeShrinkEnabled = homeMotionConfig.albumEdgeShrink,
                                        onAlbumClick = { album ->
                                            navController.navigateSafelyReplacing(
                                                route = Screen.AlbumDetail.createRoute(album.id),
                                                patternToPop = Screen.AlbumDetail.route
                                            )
                                        },
                                        onPlayAlbumClick = { album ->
                                            playerViewModel.playAlbum(album)
                                        },
                                        onAlbumOptionsClick = { album ->
                                            albumForOptions = album
                                        },
                                        onSeeAllClick = {
                                            navController.navigateToTopLevelSafely(Screen.Albums.route)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = sectionItemFadeIn,
                                            placementSpec = sectionItemPlacement,
                                            fadeOutSpec = sectionItemFadeOut
                                        )
                                    )
                                }
                            }
                        }

                        HomeSectionId.RECENT_ARTISTS -> {
                            if (otoUiState.recentArtists.isNotEmpty()) {
                                item(
                                    key = "oto_recent_artists",
                                    contentType = "oto_recent_artists"
                                ) {
                                    OtoRecentArtistsSection(
                                        artists = otoUiState.recentArtists,
                                        archEffectEnabled = homeArchConfig.artistCarousels,
                                        edgeShrinkEnabled = homeMotionConfig.artistEdgeShrink,
                                        onArtistClick = { artist ->
                                            navController.navigateSafelyReplacing(
                                                route = Screen.ArtistDetail.createRoute(artist.id),
                                                patternToPop = Screen.ArtistDetail.route
                                            )
                                        },
                                        onSeeAllClick = {
                                            navController.navigateToTopLevelSafely(Screen.Artists.route)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = sectionItemFadeIn,
                                            placementSpec = sectionItemPlacement,
                                            fadeOutSpec = sectionItemFadeOut
                                        )
                                    )
                                }
                            }
                        }

                        HomeSectionId.LISTENING_STATS -> {
                            item(
                                key = "listening_stats_preview",
                                contentType = "listening_stats_preview"
                            ) {
                                StatsOverviewCard(
                                    state = homeStatsOverviewState,
                                    onClick = { navController.navigateSafely(Screen.Stats.route) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = sectionItemFadeIn,
                                        placementSpec = sectionItemPlacement,
                                        fadeOutSpec = sectionItemFadeOut
                                    )
                                )
                            }
                        }

                        HomeSectionId.ON_REPEAT -> {
                            if (otoUiState.onRepeatSongs.isNotEmpty()) {
                                item(
                                    key = "oto_on_repeat",
                                    contentType = "oto_variable_song_shelf"
                                ) {
                                    OtoVariableWidthSongShelfSection(
                                        title = onRepeatQueueName,
                                        songs = otoUiState.onRepeatSongs,
                                        currentSongId = currentSong?.id,
                                        isPlaying = isPlaying,
                                        archEffectEnabled = homeArchConfig.songShelves,
                                        onSongClick = { song ->
                                            playerViewModel.showAndPlaySong(
                                                song = song,
                                                contextSongs = otoUiState.onRepeatSongs,
                                                queueName = onRepeatQueueName
                                            )
                                        },
                                        onSongLongClick = { song ->
                                            songForOptions = HomeSongOptions(
                                                song = song,
                                                queueSongs = otoUiState.onRepeatSongs,
                                                queueName = onRepeatQueueName
                                            )
                                        },
                                        onSeeAllClick = {
                                            navController.navigateSafely(Screen.Stats.route)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = sectionItemFadeIn,
                                            placementSpec = sectionItemPlacement,
                                            fadeOutSpec = sectionItemFadeOut
                                        )
                                    )
                                }
                            }
                        }

                        HomeSectionId.TOP_TRACKS -> {
                            if (otoUiState.topTracks.isNotEmpty()) {
                                item(
                                    key = "oto_top_tracks",
                                    contentType = "oto_variable_song_shelf"
                                ) {
                                    OtoVariableWidthSongShelfSection(
                                        title = topTracksQueueName,
                                        songs = otoUiState.topTracks,
                                        currentSongId = currentSong?.id,
                                        isPlaying = isPlaying,
                                        archEffectEnabled = homeArchConfig.songShelves,
                                        onSongClick = { song ->
                                            playerViewModel.showAndPlaySong(
                                                song = song,
                                                contextSongs = otoUiState.topTracks,
                                                queueName = topTracksQueueName
                                            )
                                        },
                                        onSongLongClick = { song ->
                                            songForOptions = HomeSongOptions(
                                                song = song,
                                                queueSongs = otoUiState.topTracks,
                                                queueName = topTracksQueueName
                                            )
                                        },
                                        onSeeAllClick = {
                                            navController.navigateSafely(Screen.Stats.route)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = sectionItemFadeIn,
                                            placementSpec = sectionItemPlacement,
                                            fadeOutSpec = sectionItemFadeOut
                                        )
                                    )
                                }
                            }
                        }

                        HomeSectionId.TOP_ALBUMS -> {
                            if (otoUiState.topAlbums.isNotEmpty()) {
                                item(
                                    key = "oto_top_albums",
                                    contentType = "oto_top_albums"
                                ) {
                                    if (homeLayoutConfig.mornyeTopAlbums) {
                                        MornyeTopAlbumsStageSection(
                                            albums = otoUiState.topAlbums,
                                            currentAlbumId = currentSong?.albumId,
                                            isPlaying = isPlaying,
                                            onPlayPause = { playerViewModel.playPause() },
                                            onAlbumClick = { album ->
                                                navController.navigateSafelyReplacing(
                                                    route = Screen.AlbumDetail.createRoute(album.id),
                                                    patternToPop = Screen.AlbumDetail.route
                                                )
                                            },
                                            onPlayAlbumClick = { album ->
                                                playerViewModel.playAlbum(album)
                                            },
                                            onSeeAllClick = {
                                                navController.navigateToTopLevelSafely(Screen.Albums.route)
                                            },
                                            archEffectEnabled = homeArchConfig.albumCarousels,
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = sectionItemFadeIn,
                                                placementSpec = sectionItemPlacement,
                                                fadeOutSpec = sectionItemFadeOut
                                            )
                                        )
                                    } else {
                                        OtoTopAlbumsBannerSection(
                                            albums = otoUiState.topAlbums,
                                            archEffectEnabled = homeArchConfig.albumCarousels,
                                            expressiveCarouselEnabled = homeMotionConfig.topAlbumsCarousel,
                                            onAlbumClick = { album ->
                                                navController.navigateSafelyReplacing(
                                                    route = Screen.AlbumDetail.createRoute(album.id),
                                                    patternToPop = Screen.AlbumDetail.route
                                                )
                                            },
                                            onSeeAllClick = {
                                                navController.navigateToTopLevelSafely(Screen.Albums.route)
                                            },
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = sectionItemFadeIn,
                                                placementSpec = sectionItemPlacement,
                                                fadeOutSpec = sectionItemFadeOut
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        HomeSectionId.TOP_ARTISTS -> {
                            if (otoUiState.topArtists.isNotEmpty()) {
                                item(
                                    key = "oto_top_artists",
                                    contentType = "oto_top_artists"
                                ) {
                                    OtoTopArtistsSection(
                                        artists = otoUiState.topArtists,
                                        archEffectEnabled = homeArchConfig.artistCarousels,
                                        edgeShrinkEnabled = homeMotionConfig.artistEdgeShrink,
                                        onArtistClick = { artist ->
                                            navController.navigateSafelyReplacing(
                                                route = Screen.ArtistDetail.createRoute(artist.id),
                                                patternToPop = Screen.ArtistDetail.route
                                            )
                                        },
                                        onSeeAllClick = {
                                            navController.navigateToTopLevelSafely(Screen.Artists.route)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = sectionItemFadeIn,
                                            placementSpec = sectionItemPlacement,
                                            fadeOutSpec = sectionItemFadeOut
                                        )
                                    )
                                }
                            }
                        }

                        HomeSectionId.FAVORITES -> {
                            if (otoUiState.favoriteSongs.isNotEmpty()) {
                                item(
                                    key = "oto_favorites",
                                    contentType = "oto_favorites"
                                ) {
                                    if (homeLayoutConfig.mornyeFavorites) {
                                        MornyeFavoritesStageSection(
                                            songs = otoUiState.favoriteSongs,
                                            currentSongId = currentSong?.id,
                                            isPlaying = isPlaying,
                                            onPlayPause = { playerViewModel.playPause() },
                                            onSongClick = { song ->
                                                playerViewModel.showAndPlaySong(
                                                    song = song,
                                                    contextSongs = otoUiState.favoriteSongs,
                                                    queueName = favoritesQueueName
                                                )
                                            },
                                            onSongLongClick = { song ->
                                                songForOptions = HomeSongOptions(
                                                    song = song,
                                                    queueSongs = otoUiState.favoriteSongs,
                                                    queueName = favoritesQueueName
                                                )
                                            },
                                            onSeeAllClick = {
                                                navController.navigateSafely(Screen.Favorites.route)
                                            },
                                            archEffectEnabled = homeArchConfig.albumCarousels,
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = sectionItemFadeIn,
                                                placementSpec = sectionItemPlacement,
                                                fadeOutSpec = sectionItemFadeOut
                                            )
                                        )
                                    } else {
                                        OtoFavoritesSection(
                                            songs = otoUiState.favoriteSongs,
                                            currentSongId = currentSong?.id,
                                            archEffectEnabled = homeArchConfig.albumCarousels,
                                            edgeShrinkEnabled = homeMotionConfig.albumEdgeShrink,
                                            onSongClick = { song ->
                                                playerViewModel.showAndPlaySong(
                                                    song = song,
                                                    contextSongs = otoUiState.favoriteSongs,
                                                    queueName = favoritesQueueName
                                                )
                                            },
                                            onSongLongClick = { song ->
                                                songForOptions = HomeSongOptions(
                                                    song = song,
                                                    queueSongs = otoUiState.favoriteSongs,
                                                    queueName = favoritesQueueName
                                                )
                                            },
                                            onSeeAllClick = {
                                                navController.navigateSafely(Screen.Favorites.route)
                                            },
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = sectionItemFadeIn,
                                                placementSpec = sectionItemPlacement,
                                                fadeOutSpec = sectionItemFadeOut
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    statusBarTopPadding +
                        com.lostf1sh.pixelplayeross.presentation.utils.ADAPTIVE_TOP_BAR_TOP_OFFSET +
                        com.lostf1sh.pixelplayeross.presentation.utils.ADAPTIVE_TOP_BAR_HEIGHT + 4.dp
                )
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to MaterialTheme.colorScheme.background,
                        0.82f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                        1.0f to Color.Transparent
                    )
                )
        )
        val useTopRightCutout = hasNavigationRail && !useRedesignedTablet
        val showHeaderMenuButton = !hasNavigationRail && !useRedesignedTablet
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth(if (useTopRightCutout) 0.50f else 1f)
                .padding(
                    top = statusBarTopPadding + com.lostf1sh.pixelplayeross.presentation.utils.ADAPTIVE_TOP_BAR_TOP_OFFSET,
                    start = 16.dp,
                    end = if (useTopRightCutout) 8.dp else 16.dp
                )
                .height(com.lostf1sh.pixelplayeross.presentation.utils.ADAPTIVE_TOP_BAR_HEIGHT),
            contentAlignment = Alignment.CenterStart
        ) {
            if (settingsUiState.homeTopBarStyle == com.lostf1sh.pixelplayeross.data.preferences.HomeTopBarStyle.SEARCH_PILL) {
                OtoHomeSearchBar(
                    onMenuClick = onOpenSidebar,
                    onSearchClick = {
                        navController.navigateSafely(Screen.Search.route)
                    },
                    onAudioOutputClick = {
                        showAudioOutputSheet = true
                    },
                    showMenuButton = showHeaderMenuButton,
                    horizontalPadding = 0.dp,
                    barHeight = MiniPlayerHeight
                )
            } else {
                com.lostf1sh.pixelplayeross.presentation.components.OtoHomeTitleHeader(
                    onMenuClick = onOpenSidebar,
                    onSearchClick = {
                        navController.navigateSafely(Screen.Search.route)
                    },
                    onAudioOutputClick = {
                        showAudioOutputSheet = true
                    },
                    showMenuButton = showHeaderMenuButton,
                    isWideAdaptive = isWideAdaptive,
                    isCompactHeight = isCompactHeight
                )
            }
        }

        if (bottomGradientHeight > 0.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(bottomGradientHeight)
                    .background(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.2f to Color.Transparent,
                                0.8f to MaterialTheme.colorScheme.surfaceContainerLowest,
                                1.0f to MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        )
                    )
            )
        }
    }

    if (showAudioOutputSheet) {
        AudioOutputBottomSheet(
            sheetState = audioOutputSheetState,
            onDismiss = { showAudioOutputSheet = false }
        )
    }

    albumForOptions?.let { album ->
        OtoAlbumOptionsSheet(
            album = album,
            onDismiss = { albumForOptions = null },
            onPlayAlbum = { playerViewModel.playAlbum(album) },
            onPlayNext = {
                scope.launch {
                    val songs = homeOtoViewModel.getAlbumSongs(album.id)
                    if (songs.isNotEmpty()) {
                        playerViewModel.addSelectedAsNext(songs, onSelectionFinished = {})
                    }
                }
            },
            onAddToQueue = {
                scope.launch {
                    val songs = homeOtoViewModel.getAlbumSongs(album.id)
                    if (songs.isNotEmpty()) {
                        playerViewModel.addSelectedToQueue(songs, onSelectionFinished = {})
                    }
                }
            },
            onOpenAlbum = {
                navController.navigateSafelyReplacing(
                    route = Screen.AlbumDetail.createRoute(album.id),
                    patternToPop = Screen.AlbumDetail.route
                )
            }
        )
    }

    songForOptions?.let { (song, queueSongs, queueName, playFromLibrary) ->
        RecentlyPlayedSongOptionsSheet(
            song = song,
            queueSongs = queueSongs,
            queueName = queueName,
            playFromLibrary = playFromLibrary,
            playerViewModel = playerViewModel,
            onDismiss = { songForOptions = null },
            onSongDeleted = {
                homeOtoViewModel.refresh()
            },
            onNavigateToAlbum = { selectedSong ->
                navController.navigateSafelyReplacing(
                    route = Screen.AlbumDetail.createRoute(selectedSong.albumId),
                    patternToPop = Screen.AlbumDetail.route
                )
            },
            onNavigateToArtist = { artistId ->
                navController.navigateSafelyReplacing(
                    route = Screen.ArtistDetail.createRoute(artistId),
                    patternToPop = Screen.ArtistDetail.route
                )
            },
            onNavigateToGenre = { selectedSong ->
                selectedSong.genre?.let {
                    navController.navigateSafely(Screen.GenreDetail.createRoute(URLEncoder.encode(it, "UTF-8")))
                }
            }
        )
    }

    pinnedPlaylistForActions?.let { playlist ->
        val pinnedSheetState = rememberModalSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { pinnedPlaylistForActions = null },
            sheetState = pinnedSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (playlist.songIds.size == 1) "1 song" else "${playlist.songIds.size} songs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ListItem(
                    headlineContent = { Text("Open playlist") },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = null
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        pinnedPlaylistForActions = null
                        navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                    }
                )
                ListItem(
                    headlineContent = {
                        Text(
                            text = "Unpin from Home",
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        pinnedPlaylistForActions = null
                        playerViewModel.unpinPlaylistFromHome(playlist.id)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeLoadingPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator(
            modifier = Modifier.size(96.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun HomeEmptyPlaceholder(
    onRefresh: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = ShapeCache.expressiveHero,
                color = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_empty_placeholder_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.home_empty_placeholder_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            FilledTonalButton(
                onClick = onRefresh,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.home_empty_placeholder_refresh))
            }
        }
    }
}
