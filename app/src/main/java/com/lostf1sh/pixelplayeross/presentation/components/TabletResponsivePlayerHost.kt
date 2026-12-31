package com.lostf1sh.pixelplayeross.presentation.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import com.lostf1sh.pixelplayeross.data.preferences.TabletSideQueuePlacement
import com.lostf1sh.pixelplayeross.presentation.components.player.EmbeddedQueuePane
import com.lostf1sh.pixelplayeross.presentation.components.player.FullPlayerContent
import com.lostf1sh.pixelplayeross.presentation.components.player.FullPlayerLayoutMode
import com.lostf1sh.pixelplayeross.presentation.components.scoped.PlayerAlbumNavigationEffect
import com.lostf1sh.pixelplayeross.presentation.components.scoped.PlayerArtistNavigationEffect
import com.lostf1sh.pixelplayeross.presentation.components.scoped.QueueSheetRuntimeEffects
import com.lostf1sh.pixelplayeross.presentation.components.scoped.SheetMotionController
import com.lostf1sh.pixelplayeross.presentation.components.scoped.rememberQueueSheetState
import com.lostf1sh.pixelplayeross.presentation.components.scoped.rememberSheetActionHandlers
import com.lostf1sh.pixelplayeross.presentation.components.scoped.rememberSheetModalOverlayController
import com.lostf1sh.pixelplayeross.presentation.components.scoped.rememberSheetOverlayState
import com.lostf1sh.pixelplayeross.presentation.components.scoped.rememberSheetThemeState
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerSheetState
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.ui.theme.LocalPixelPlayerAmoledTheme
import com.lostf1sh.pixelplayeross.ui.theme.LocalPixelPlayerDarkTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class TabletPlayerMode {
    MINI,
    SIDE_PANEL,
    FULL_SCREEN
}

internal fun computeTabletSidePanelWidthDp(
    containerWidthDp: Float,
    panelHeightDp: Float,
    autoWidth: Boolean,
    manualWidthPercent: Int,
    isRetracted: Boolean
): Float {
    val maxCap = (containerWidthDp * 0.48f).coerceAtLeast(268f)
    val baseWidth = if (autoWidth) {
        val upper = minOf(440f, maxCap)
        val lower = minOf(320f, upper)
        (panelHeightDp * 0.50f).coerceIn(lower, upper)
    } else {
        val upper = minOf(540f, maxCap)
        val lower = minOf(300f, upper)
        (containerWidthDp * (manualWidthPercent / 100f)).coerceIn(lower, upper)
    }
    return if (isRetracted) {
        val upper = minOf(332f, baseWidth)
        val lower = minOf(280f, upper)
        (baseWidth * 0.82f).coerceIn(lower, upper)
    } else {
        baseWidth
    }
}

internal val TabletSidePanelGutterWidth = 18.dp

internal data class TabletSidePanelDragBounds(
    val minWidthDp: Float,
    val maxWidthDp: Float
)

internal fun computeTabletSidePanelDragBoundsDp(
    containerWidthDp: Float,
    sidebarWidthDp: Float,
    pushesContent: Boolean
): TabletSidePanelDragBounds {
    val minW = 272f
    val maxW = if (pushesContent) {
        val maxLeavingContent = containerWidthDp - sidebarWidthDp - 30f - 320f
        minOf(560f, containerWidthDp * 0.56f, maxLeavingContent).coerceAtLeast(minW)
    } else {
        minOf(520f, containerWidthDp - 24f).coerceAtLeast(minW)
    }
    return TabletSidePanelDragBounds(minWidthDp = minW, maxWidthDp = maxW)
}

internal fun computeTabletMiniPlayerLeftDp(
    containerWidthDp: Float,
    sidebarOccupiedWidthDp: Float,
    miniWidthDp: Float,
    centerOnScreen: Boolean
): Float {
    val maxLeft = (containerWidthDp - miniWidthDp - 12f).coerceAtLeast(0f)
    val minClearOfSidebar = (sidebarOccupiedWidthDp + 8f).coerceAtMost(maxLeft)
    return if (centerOnScreen) {
        ((containerWidthDp - miniWidthDp) / 2f).coerceIn(minClearOfSidebar, maxLeft)
    } else {
        val availableContentWidth = (containerWidthDp - sidebarOccupiedWidthDp).coerceAtLeast(miniWidthDp)
        val contentCentered = sidebarOccupiedWidthDp + ((availableContentWidth - miniWidthDp) / 2f).coerceAtLeast(12f)
        contentCentered.coerceIn(minClearOfSidebar, maxLeft)
    }
}

internal data class TabletMiniPlayerBoundsDp(
    val leftDp: Float,
    val widthDp: Float
)

internal fun computeTabletMiniPlayerBoundsDp(
    containerWidthDp: Float,
    sidebarOccupiedWidthDp: Float,
    centerOnScreen: Boolean,
    isSplitDetail: Boolean
): TabletMiniPlayerBoundsDp {
    val availableContentWidth = (containerWidthDp - sidebarOccupiedWidthDp).coerceAtLeast(240f)
    if (isSplitDetail) {
        val leftPaneWidth =
            availableContentWidth * com.lostf1sh.pixelplayeross.presentation.utils.DETAIL_SPLIT_LEFT_FRACTION
        val maxFit = (availableContentWidth - 24f).coerceAtLeast(220f)
        val width = (leftPaneWidth - 24f).coerceIn(220f, minOf(430f, maxFit))
        val maxLeft = (containerWidthDp - width - 12f).coerceAtLeast(0f)
        val left = (sidebarOccupiedWidthDp + 12f).coerceAtMost(maxLeft)
        return TabletMiniPlayerBoundsDp(leftDp = left, widthDp = width)
    }
    val width = minOf(430f, (availableContentWidth - 32f).coerceAtLeast(240f))
    val left = computeTabletMiniPlayerLeftDp(
        containerWidthDp = containerWidthDp,
        sidebarOccupiedWidthDp = sidebarOccupiedWidthDp,
        miniWidthDp = width,
        centerOnScreen = centerOnScreen
    )
    return TabletMiniPlayerBoundsDp(leftDp = left, widthDp = width)
}

/**
 * Responsive player host for the redesigned tablet interface:
 *
 * - [TabletPlayerMode.MINI]: Floating capsule at bottom-centre reusing [MiniPlayerContentInternal]
 *   (circular artwork, title, artist, previous, play/pause, next; no bottom progress bar).
 * - [TabletPlayerMode.SIDE_PANEL]: Right-side expanded player reusing [FullPlayerContent] in
 *   portrait layout ([FullPlayerLayoutMode.PORTRAIT_PANEL]) with its established scaling system.
 *   Drives [sidePanelMorphProgress] so the main content pushes/resizes synchronously as the
 *   mini-player continuously morphs into the right-side panel (and reverses cleanly on close).
 * - [TabletPlayerMode.FULL_SCREEN]: Full-screen three-segment presentation
 *   ([FullPlayerLayoutMode.TABLET_FULLSCREEN]) with top-left album art, bottom-left portrait
 *   controls, and entire right-side Lyrics or Queue controlled via the existing buttons.
 */
@OptIn(UnstableApi::class)
@Composable
fun TabletResponsivePlayerHost(
    playerViewModel: PlayerViewModel,
    navController: NavHostController,
    containerWidth: Dp,
    containerHeight: Dp,
    sidebarOccupiedWidth: Dp,
    targetSidePanelWidth: Dp,
    isDraggingSidePanel: Boolean = false,
    onDragSidePanelStart: () -> Unit = {},
    onDragSidePanelDeltaDp: (Float) -> Unit = {},
    onDragSidePanelEnd: () -> Unit = {},
    onResetSidePanelWidth: () -> Unit = {},
    sideQueuePlacement: String = TabletSideQueuePlacement.INSIDE_PANEL,
    sidePanelPushesContent: Boolean,
    centerMiniPlayerOnScreen: Boolean = true,
    isSplitDetail: Boolean = false,
    playerMode: TabletPlayerMode,
    onPlayerModeChange: (TabletPlayerMode) -> Unit,
    sidePanelMorphProgress: Animatable<Float, AnimationVector1D>,
    fullScreenProgress: Animatable<Float, AnimationVector1D>,
    hideMiniPlayer: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestContext by rememberUpdatedState(context)
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        playerViewModel.onWritePermissionResult(result.resultCode == android.app.Activity.RESULT_OK)
    }

    val deletePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        playerViewModel.onDeletePermissionResult(result.resultCode == android.app.Activity.RESULT_OK)
    }

    LaunchedEffect(playerViewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                playerViewModel.toastEvents.collect { message ->
                    Toast.makeText(latestContext, message, Toast.LENGTH_SHORT).show()
                }
            }
            launch {
                playerViewModel.writePermissionRequest.collect { intentSender ->
                    writePermissionLauncher.launch(
                        IntentSenderRequest.Builder(intentSender).build()
                    )
                }
            }
            launch {
                playerViewModel.deletePermissionRequest.collect { intentSender ->
                    deletePermissionLauncher.launch(
                        IntentSenderRequest.Builder(intentSender).build()
                    )
                }
            }
        }
    }

    val infrequentPlayerState by playerViewModel.stablePlayerState.collectAsStateWithLifecycle()
    val currentPositionState = playerViewModel.currentPlaybackPosition.collectAsStateWithLifecycle()
    val positionToDisplayProvider = remember(currentPositionState) {
        { currentPositionState.value }
    }
    val isFavorite by playerViewModel.isCurrentSongFavorite.collectAsStateWithLifecycle()
    val currentPlaybackQueue by playerViewModel.queueFlow.collectAsStateWithLifecycle()

    val playerUiSlice by remember {
        playerViewModel.playerUiState
            .map { state -> state.currentQueueSourceName to state.preparingSongId }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = "" to null)
    val currentQueueSourceName = playerUiSlice.first
    val preparingSongId = playerUiSlice.second

    val currentSheetState by playerViewModel.sheetState.collectAsStateWithLifecycle()
    val playerConfig by playerViewModel.playerConfigSlice.collectAsStateWithLifecycle()

    val currentSong = infrequentPlayerState.currentSong
    val hasSong = currentSong != null

    // Keep playerMode synced with external expand/collapse calls from PlayerViewModel.
    LaunchedEffect(currentSheetState, hasSong) {
        if (!hasSong) {
            if (playerMode != TabletPlayerMode.MINI) {
                onPlayerModeChange(TabletPlayerMode.MINI)
            }
            return@LaunchedEffect
        }
        when (currentSheetState) {
            PlayerSheetState.EXPANDED -> {
                if (playerMode == TabletPlayerMode.MINI) {
                    onPlayerModeChange(TabletPlayerMode.SIDE_PANEL)
                }
            }
            PlayerSheetState.COLLAPSED -> {
                if (playerMode != TabletPlayerMode.MINI) {
                    onPlayerModeChange(TabletPlayerMode.MINI)
                }
            }
        }
    }

    // Drive continuous morph & fullscreen animations whenever playerMode changes.
    LaunchedEffect(playerMode, hasSong) {
        val targetMorph = if (hasSong && playerMode != TabletPlayerMode.MINI) 1f else 0f
        val targetFullScreen = if (hasSong && playerMode == TabletPlayerMode.FULL_SCREEN) 1f else 0f

        launch {
            sidePanelMorphProgress.animateTo(
                targetValue = targetMorph,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 300f)
            )
        }
        launch {
            fullScreenProgress.animateTo(
                targetValue = targetFullScreen,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f)
            )
        }
    }

    // Keep ViewModel expansion fraction in sync so existing visual hooks stay consistent.
    LaunchedEffect(sidePanelMorphProgress) {
        androidx.compose.runtime.snapshotFlow { sidePanelMorphProgress.value }
            .collect { fraction ->
                playerViewModel.playerContentExpansionFraction.snapTo(fraction)
            }
    }

    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarInset = sanitizeNavigationBarBottomInset(
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    )
    val screenHeightPx = remember(containerHeight, density) {
        with(density) { containerHeight.toPx().coerceAtLeast(1f) }
    }

    val activePlayerSchemePair by playerViewModel.activePlayerColorSchemePair.collectAsStateWithLifecycle()
    val themedAlbumArtUri by playerViewModel.currentThemedAlbumArtUri.collectAsStateWithLifecycle()
    val isDarkTheme = LocalPixelPlayerDarkTheme.current
    val sheetThemeState = rememberSheetThemeState(
        activePlayerSchemePair = activePlayerSchemePair,
        isDarkTheme = isDarkTheme,
        playerThemePreference = playerConfig.playerThemePreference,
        currentSong = currentSong,
        themedAlbumArtUri = themedAlbumArtUri,
        preparingSongId = preparingSongId,
        systemColorScheme = MaterialTheme.colorScheme,
        isAmoledTheme = LocalPixelPlayerAmoledTheme.current
    )
    val albumColorScheme = sheetThemeState.albumColorScheme
    val miniPlayerScheme = sheetThemeState.miniPlayerScheme ?: albumColorScheme
    val isPreparingPlayback = sheetThemeState.isPreparingPlayback
    val isOutputConnecting = false

    // Reuse existing Queue & Song Info modal overlays cleanly.
    val queueSheetState = rememberQueueSheetState(
        scope = scope,
        screenHeightPx = screenHeightPx,
        density = density,
        currentBottomPadding = navBarInset,
        showPlayerContentArea = hasSong,
        currentSheetContentState = if (playerMode == TabletPlayerMode.MINI) {
            PlayerSheetState.COLLAPSED
        } else {
            PlayerSheetState.EXPANDED
        }
    )
    val queuePredictiveBackProgress = remember { Animatable(0f) }
    val sheetOverlayState = rememberSheetOverlayState(
        density = density,
        showPlayerContentArea = hasSong,
        hideMiniPlayer = hideMiniPlayer,
        showQueueSheet = queueSheetState.showQueueSheet,
        queueHiddenOffsetPx = queueSheetState.queueHiddenOffsetPx,
        screenHeightPx = screenHeightPx,
        queueSheetOffset = queueSheetState.queueSheetOffset,
        queuePredictiveBackProgress = queuePredictiveBackProgress
    )
    val dummyTranslationY = remember { Animatable(0f) }
    val dummyExpansion = remember { Animatable(1f) }
    val sheetMotionController = remember {
        SheetMotionController(
            translationY = dummyTranslationY,
            expansionFraction = dummyExpansion,
            mutex = MutatorMutex(),
            defaultAnimationSpec = tween(durationMillis = ANIMATION_DURATION_MS, easing = FastOutSlowInEasing),
            expandedY = 0f
        )
    }
    val sheetModalOverlayController = rememberSheetModalOverlayController(
        scope = scope,
        queueSheetController = queueSheetState.queueSheetController,
        animationDurationMs = ANIMATION_DURATION_MS,
        onCollapsePlayerSheet = {
            onPlayerModeChange(TabletPlayerMode.MINI)
            playerViewModel.collapsePlayerSheet()
        }
    )
    val sheetActionHandlers = rememberSheetActionHandlers(
        scope = scope,
        navController = navController,
        playerViewModel = playerViewModel,
        sheetMotionController = sheetMotionController,
        queueSheetController = queueSheetState.queueSheetController,
        sheetModalOverlayController = sheetModalOverlayController,
        sheetCollapsedTargetY = screenHeightPx
    )

    PlayerArtistNavigationEffect(
        navController = navController,
        sheetCollapsedTargetY = screenHeightPx,
        sheetMotionController = sheetMotionController,
        playerViewModel = playerViewModel
    )
    PlayerAlbumNavigationEffect(
        navController = navController,
        sheetCollapsedTargetY = screenHeightPx,
        sheetMotionController = sheetMotionController,
        playerViewModel = playerViewModel
    )

    QueueSheetRuntimeEffects(
        queueSheetController = queueSheetState.queueSheetController,
        queueSheetOffset = queueSheetState.queueSheetOffset,
        queueHiddenOffsetPx = queueSheetState.queueHiddenOffsetPx,
        showQueueSheet = queueSheetState.showQueueSheet,
        allowQueueSheetInteraction = queueSheetState.allowQueueSheetInteraction,
        onTopEdgeReached = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    )

    var isSidePanelQueueOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playerMode, hasSong) {
        if (!hasSong || playerMode != TabletPlayerMode.SIDE_PANEL) {
            isSidePanelQueueOpen = false
        }
    }

    LaunchedEffect(queueSheetState.showQueueSheet, isSidePanelQueueOpen) {
        playerViewModel.updateQueueSheetVisibility(queueSheetState.showQueueSheet || isSidePanelQueueOpen)
    }
    val isHandlingBack = hasSong && (
        isSidePanelQueueOpen ||
            queueSheetState.showQueueSheet ||
            playerMode == TabletPlayerMode.FULL_SCREEN ||
            (!sidePanelPushesContent && playerMode == TabletPlayerMode.SIDE_PANEL)
        )
    SideEffect {
        playerViewModel.playerSheetBackCoordinator.updatePlayerSheetHandlingBack(isHandlingBack)
    }
    DisposableEffect(playerViewModel) {
        onDispose {
            playerViewModel.updateQueueSheetVisibility(false)
            playerViewModel.playerSheetBackCoordinator.updatePlayerSheetHandlingBack(false)
        }
    }

    BackHandler(enabled = isSidePanelQueueOpen) {
        isSidePanelQueueOpen = false
    }
    BackHandler(enabled = !isSidePanelQueueOpen && queueSheetState.showQueueSheet) {
        scope.launch { queueSheetState.queueSheetController.animateTo(false) }
    }
    BackHandler(enabled = !isSidePanelQueueOpen && !queueSheetState.showQueueSheet && playerMode == TabletPlayerMode.FULL_SCREEN) {
        onPlayerModeChange(TabletPlayerMode.SIDE_PANEL)
    }
    BackHandler(
        enabled = !isSidePanelQueueOpen &&
            !queueSheetState.showQueueSheet &&
            !sidePanelPushesContent &&
            playerMode == TabletPlayerMode.SIDE_PANEL
    ) {
        onPlayerModeChange(TabletPlayerMode.MINI)
        playerViewModel.collapsePlayerSheet()
    }

    if (!hasSong || hideMiniPlayer) return
    val currentSongNonNull = currentSong ?: return

    val morph = sidePanelMorphProgress.value.coerceIn(0f, 1f)
    val fs = fullScreenProgress.value.coerceIn(0f, 1f)

    // Subtle overlay backdrop only when the side panel overlays narrower portrait/compact windows.
    val overlayScrimAlpha = if (!sidePanelPushesContent) morph * (1f - fs) * 0.42f else 0f
    if (overlayScrimAlpha > 0.01f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = overlayScrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        onPlayerModeChange(TabletPlayerMode.MINI)
                        playerViewModel.collapsePlayerSheet()
                    }
                )
        )
    }

    var sidePanelCollapseDragPx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playerMode) {
        sidePanelCollapseDragPx = 0f
    }

    // Geometry interpolation:
    // 1) Floating bottom-centre capsule (MINI) — docked in left pane on split detail routes
    val miniBounds = computeTabletMiniPlayerBoundsDp(
        containerWidthDp = containerWidth.value,
        sidebarOccupiedWidthDp = sidebarOccupiedWidth.value,
        centerOnScreen = centerMiniPlayerOnScreen,
        isSplitDetail = isSplitDetail
    )
    val miniWidth = miniBounds.widthDp.dp
    val miniHeight = MiniPlayerHeight
    val miniLeft = miniBounds.leftDp.dp
    val miniTop = (containerHeight - navBarInset - 16.dp - miniHeight).coerceAtLeast(statusBarInset + 8.dp)
    val miniCorner = 32.dp

    // 2) Right-side expanded panel (SIDE_PANEL)
    val panelEdgeMargin = 12.dp
    val panelWidth = targetSidePanelWidth.coerceAtMost((containerWidth - 24.dp).coerceAtLeast(280.dp))
    val panelHeight = (containerHeight - statusBarInset - navBarInset - 24.dp).coerceAtLeast(360.dp)
    val panelLeft = (containerWidth - panelWidth - panelEdgeMargin).coerceAtLeast(12.dp)
    val panelTop = statusBarInset + 12.dp
    val panelCorner = 28.dp

    // 3) Full-screen player (FULL_SCREEN)
    val stage1Left = lerp(miniLeft, panelLeft, morph)
    val stage1Top = lerp(miniTop, panelTop, morph)
    val stage1Width = lerp(miniWidth, panelWidth, morph)
    val stage1Height = lerp(miniHeight, panelHeight, morph)
    val stage1Corner = lerp(miniCorner, panelCorner, morph)

    val currentLeft = lerp(stage1Left, 0.dp, fs)
    val currentTop = lerp(stage1Top, 0.dp, fs)
    val currentWidth = lerp(stage1Width, containerWidth, fs)
    val currentHeight = lerp(stage1Height, containerHeight, fs)
    val currentCorner = lerp(stage1Corner, 0.dp, fs)

    val currentLeftPx = with(density) { currentLeft.toPx().roundToInt() }
    val currentTopPx = with(density) { currentTop.toPx().roundToInt() }

    val containerBackgroundColor = lerpColor(
        miniPlayerScheme.primaryContainer,
        albumColorScheme.primaryContainer,
        morph
    )
    val cardElevation = lerp(3.dp, 0.dp, fs)

    val miniAlpha = (1f - morph * 2.5f).coerceIn(0f, 1f)
    val fullAlpha = ((morph - 0.16f) / 0.56f).coerceIn(0f, 1f)
    val showMiniLayer = miniAlpha > 0.01f
    val showFullLayer = morph > 0.06f

    Surface(
        modifier = Modifier
            .offset { IntOffset(currentLeftPx, currentTopPx) }
            .width(currentWidth)
            .height(currentHeight)
            .zIndex(if (fs > 0.05f) 10f else 4f),
        shape = RoundedCornerShape(currentCorner),
        color = containerBackgroundColor,
        tonalElevation = 0.dp,
        shadowElevation = cardElevation,
        border = null
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Layer 1: Floating Capsule Mini-Player (reuses MiniPlayerContentInternal verbatim)
            if (showMiniLayer) {
                CompositionLocalProvider(LocalMaterialTheme provides miniPlayerScheme) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = miniAlpha }
                            .clickable(
                                enabled = playerMode == TabletPlayerMode.MINI,
                                onClick = {
                                    onPlayerModeChange(TabletPlayerMode.SIDE_PANEL)
                                    playerViewModel.expandPlayerSheet()
                                }
                            )
                    ) {
                        MiniPlayerContentInternal(
                            song = currentSongNonNull,
                            isPlaying = infrequentPlayerState.isPlaying,
                            isOutputConnecting = isOutputConnecting,
                            isPreparingPlayback = isPreparingPlayback,
                            onPlayPause = { playerViewModel.playPause() },
                            onPrevious = { playerViewModel.previousSong() },
                            onNext = { playerViewModel.nextSong() },
                            canScroll = playerMode == TabletPlayerMode.MINI && infrequentPlayerState.isPlaying,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Layer 2: Expanded Side-Panel Portrait Player & Full-Screen 3-Segment Player
            if (showFullLayer) {
                CompositionLocalProvider(LocalMaterialTheme provides albumColorScheme) {
                    val latestInfrequentState = rememberUpdatedState(infrequentPlayerState)
                    val latestIsFavorite = rememberUpdatedState(isFavorite)
                    val expansionFractionProvider = remember(sidePanelMorphProgress) {
                        { sidePanelMorphProgress.value }
                    }
                    val isPlayingProvider = remember { { latestInfrequentState.value.isPlaying } }
                    val playWhenReadyProvider = remember { { latestInfrequentState.value.playWhenReady } }
                    val repeatModeProvider = remember { { latestInfrequentState.value.repeatMode } }
                    val isShuffleEnabledProvider = remember { { latestInfrequentState.value.isShuffleEnabled } }
                    val totalDurationProvider = remember { { latestInfrequentState.value.totalDuration } }
                    val lyricsProvider = remember { { latestInfrequentState.value.lyrics } }
                    val isFavoriteProvider = remember { { latestIsFavorite.value } }

                    val onPlayPause = remember(playerViewModel) { playerViewModel::playPause }
                    val onSeek = remember(playerViewModel) { playerViewModel::seekTo }
                    val onNext = remember(playerViewModel) { playerViewModel::nextSong }
                    val onPrevious = remember(playerViewModel) { playerViewModel::previousSong }
                    val onShuffleToggle = remember(playerViewModel) { { playerViewModel.toggleShuffle() } }
                    val onRepeatToggle = remember(playerViewModel) { playerViewModel::cycleRepeatMode }
                    val onFavoriteToggle = remember(playerViewModel) { playerViewModel::toggleFavorite }

                    val effectiveLayoutMode by remember(fullScreenProgress) {
                        derivedStateOf {
                            if (fullScreenProgress.value >= 0.45f) {
                                FullPlayerLayoutMode.TABLET_FULLSCREEN
                            } else {
                                FullPlayerLayoutMode.PORTRAIT_PANEL
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(currentCorner))
                            .graphicsLayer { alpha = fullAlpha }
                    ) {
                        FullPlayerContent(
                            currentSong = currentSongNonNull,
                            currentPlaybackQueue = currentPlaybackQueue,
                            currentQueueSourceName = currentQueueSourceName,
                            currentMediaItemIndex = infrequentPlayerState.currentMediaItemIndex,
                            isShuffleEnabled = infrequentPlayerState.isShuffleEnabled,
                            shuffleTransitionInProgress = infrequentPlayerState.isShuffleTransitionInProgress,
                            repeatMode = infrequentPlayerState.repeatMode,
                            allowRealtimeUpdates = true,
                            expansionFractionProvider = expansionFractionProvider,
                            currentSheetState = PlayerSheetState.EXPANDED,
                            carouselStyle = playerConfig.carouselStyle,
                            loadingTweaks = playerConfig.fullPlayerLoadingTweaks,
                            isSheetDragGestureActive = false,
                            playerViewModel = playerViewModel,
                            currentPositionProvider = positionToDisplayProvider,
                            isPlayingProvider = isPlayingProvider,
                            playWhenReadyProvider = playWhenReadyProvider,
                            repeatModeProvider = repeatModeProvider,
                            isShuffleEnabledProvider = isShuffleEnabledProvider,
                            totalDurationProvider = totalDurationProvider,
                            lyricsProvider = lyricsProvider,
                            isOutputConnecting = isOutputConnecting,
                            isFavoriteProvider = isFavoriteProvider,
                            onPlayPause = onPlayPause,
                            onSeek = onSeek,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onCollapse = {
                                isSidePanelQueueOpen = false
                                onPlayerModeChange(TabletPlayerMode.MINI)
                                playerViewModel.collapsePlayerSheet()
                            },
                            onShowQueueClicked = {
                                if (playerMode == TabletPlayerMode.SIDE_PANEL) {
                                    isSidePanelQueueOpen = !isSidePanelQueueOpen
                                } else {
                                    sheetActionHandlers.openQueueSheet()
                                }
                            },
                            onQueueDragStart = {
                                if (playerMode != TabletPlayerMode.SIDE_PANEL) {
                                    sheetActionHandlers.beginQueueDrag()
                                }
                            },
                            onQueueDrag = { delta ->
                                if (playerMode != TabletPlayerMode.SIDE_PANEL) {
                                    sheetActionHandlers.dragQueueBy(delta)
                                }
                            },
                            onQueueRelease = { totalDrag, velocity ->
                                if (playerMode == TabletPlayerMode.SIDE_PANEL) {
                                    if (totalDrag < -72f || velocity < -600f) {
                                        isSidePanelQueueOpen = true
                                    }
                                } else {
                                    sheetActionHandlers.endQueueDrag(totalDrag, velocity)
                                }
                            },
                            onShuffleToggle = onShuffleToggle,
                            onRepeatToggle = onRepeatToggle,
                            onFavoriteToggle = onFavoriteToggle,
                            onSongInfoClick = { song -> sheetActionHandlers.onSelectedSongForInfoChange(song) },
                            layoutMode = effectiveLayoutMode,
                            onToggleFullScreen = {
                                if (playerMode == TabletPlayerMode.FULL_SCREEN) {
                                    onPlayerModeChange(TabletPlayerMode.SIDE_PANEL)
                                } else {
                                    isSidePanelQueueOpen = false
                                    if (queueSheetState.showQueueSheet) {
                                        scope.launch { queueSheetState.queueSheetController.animateTo(false) }
                                    }
                                    onPlayerModeChange(TabletPlayerMode.FULL_SCREEN)
                                }
                            },
                            isSidePanelRetracted = false,
                            controlsReferenceWidth = null,
                            onCollapseDragStart = if (playerMode == TabletPlayerMode.SIDE_PANEL) {
                                { sidePanelCollapseDragPx = 0f }
                            } else {
                                null
                            },
                            onCollapseDrag = if (playerMode == TabletPlayerMode.SIDE_PANEL) {
                                { deltaY ->
                                    if (!isSidePanelQueueOpen && playerMode == TabletPlayerMode.SIDE_PANEL) {
                                        sidePanelCollapseDragPx = (sidePanelCollapseDragPx + deltaY).coerceAtLeast(0f)
                                        val dragRangePx = (with(density) { panelHeight.toPx() } * 0.45f).coerceAtLeast(180f)
                                        val nextProgress = (1f - (sidePanelCollapseDragPx / dragRangePx)).coerceIn(0.22f, 1f)
                                        scope.launch { sidePanelMorphProgress.snapTo(nextProgress) }
                                    }
                                }
                            } else {
                                null
                            },
                            onCollapseRelease = if (playerMode == TabletPlayerMode.SIDE_PANEL) {
                                { totalDrag, velocity ->
                                    sidePanelCollapseDragPx = 0f
                                    if (!isSidePanelQueueOpen && playerMode == TabletPlayerMode.SIDE_PANEL) {
                                        val thresholdPx = with(density) { 84.dp.toPx() }
                                        if (totalDrag > thresholdPx || velocity > 650f) {
                                            isSidePanelQueueOpen = false
                                            onPlayerModeChange(TabletPlayerMode.MINI)
                                            playerViewModel.collapsePlayerSheet()
                                        } else {
                                            scope.launch {
                                                sidePanelMorphProgress.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 320f)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
            }

            // Queue option A (default): slide up inside the right-side player panel
            if (sideQueuePlacement == TabletSideQueuePlacement.INSIDE_PANEL) {
                AnimatedVisibility(
                    visible = isSidePanelQueueOpen && playerMode == TabletPlayerMode.SIDE_PANEL && morph > 0.5f && fs < 0.05f,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f)
                    ) + fadeIn(animationSpec = tween(180)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 380f)
                    ) + fadeOut(animationSpec = tween(140)),
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(6f)
                ) {
                    CompositionLocalProvider(LocalMaterialTheme provides albumColorScheme) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(currentCorner),
                            color = albumColorScheme.surfaceContainerLowest
                        ) {
                            EmbeddedQueuePane(
                                queue = currentPlaybackQueue,
                                currentQueueSourceName = currentQueueSourceName,
                                currentSongId = currentSongNonNull.id,
                                currentMediaItemIndex = infrequentPlayerState.currentMediaItemIndex,
                                isPlaying = infrequentPlayerState.isPlaying,
                                onPlaySong = { song, index ->
                                    playerViewModel.showAndPlaySong(
                                        song = song,
                                        contextSongs = currentPlaybackQueue,
                                        queueName = currentQueueSourceName,
                                        indexInQueue = index
                                    )
                                },
                                onRemoveSong = { songId -> playerViewModel.removeSongFromQueue(songId) },
                                onReorder = { from, to -> playerViewModel.reorderQueueItem(from, to) },
                                onSongInfoClick = { song -> sheetActionHandlers.onSelectedSongForInfoChange(song) },
                                onClose = { isSidePanelQueueOpen = false },
                                isShuffleOn = infrequentPlayerState.isShuffleEnabled,
                                repeatMode = infrequentPlayerState.repeatMode,
                                onToggleShuffle = { playerViewModel.toggleShuffle() },
                                onToggleRepeat = { playerViewModel.cycleRepeatMode() },
                                playerViewModel = playerViewModel,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    // Draggable M3 split-pane pill handle centered in the inter-pane gutter between content and side player.
    if (playerMode == TabletPlayerMode.SIDE_PANEL && morph > 0.85f && fs < 0.05f && !isSidePanelQueueOpen) {
        val latestOnDragStart by rememberUpdatedState(onDragSidePanelStart)
        val latestOnDragDeltaDp by rememberUpdatedState(onDragSidePanelDeltaDp)
        val latestOnDragEnd by rememberUpdatedState(onDragSidePanelEnd)
        val latestOnResetWidth by rememberUpdatedState(onResetSidePanelWidth)

        val handleTouchWidth = 32.dp
        val handleTouchHeight = 88.dp
        val handleCenterX = if (sidePanelPushesContent) {
            panelLeft - (TabletSidePanelGutterWidth / 2f)
        } else {
            panelLeft
        }
        val handleLeftPx = with(density) { (handleCenterX - handleTouchWidth / 2f).toPx().roundToInt() }
        val handleTopPx = with(density) {
            (panelTop + (panelHeight - handleTouchHeight) / 2f).toPx().roundToInt()
        }

        val pillWidth by animateDpAsState(
            targetValue = if (isDraggingSidePanel) 5.5.dp else 4.dp,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
            label = "sidePanelHandleWidth"
        )
        val pillHeight by animateDpAsState(
            targetValue = if (isDraggingSidePanel) 58.dp else 44.dp,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
            label = "sidePanelHandleHeight"
        )
        val pillColor by animateColorAsState(
            targetValue = if (isDraggingSidePanel) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            },
            animationSpec = tween(140),
            label = "sidePanelHandleColor"
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(handleLeftPx, handleTopPx) }
                .width(handleTouchWidth)
                .height(handleTouchHeight)
                .zIndex(6f)
                .semantics { contentDescription = "Resize side player" }
                .pointerInput(density) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnDragStart()
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            latestOnDragDeltaDp(-dragAmount / density.density)
                        },
                        onDragEnd = { latestOnDragEnd() },
                        onDragCancel = { latestOnDragEnd() }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnResetWidth()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(pillWidth)
                    .height(pillHeight)
                    .clip(CircleShape)
                    .background(pillColor)
            )
        }
    }

    // Queue option B (Developer Option): dock cleanly in the left slot beside sidebar & player
    if (sideQueuePlacement == TabletSideQueuePlacement.DOCKED_LEFT) {
        val dockLeft = sidebarOccupiedWidth + 8.dp
        val dockWidth = (panelLeft - dockLeft - TabletSidePanelGutterWidth).coerceAtLeast(260.dp)
        val dockLeftPx = with(density) { dockLeft.toPx().roundToInt() }
        val dockTopPx = with(density) { panelTop.toPx().roundToInt() }
        AnimatedVisibility(
            visible = isSidePanelQueueOpen && playerMode == TabletPlayerMode.SIDE_PANEL && morph > 0.5f && fs < 0.05f,
            enter = slideInHorizontally(
                initialOffsetX = { it / 3 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f)
            ) + fadeIn(animationSpec = tween(180)),
            exit = slideOutHorizontally(
                targetOffsetX = { it / 3 },
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 380f)
            ) + fadeOut(animationSpec = tween(140)),
            modifier = Modifier
                .offset { IntOffset(dockLeftPx, dockTopPx) }
                .width(dockWidth)
                .height(panelHeight)
                .zIndex(5f)
        ) {
            CompositionLocalProvider(LocalMaterialTheme provides albumColorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(panelCorner),
                    color = albumColorScheme.surfaceContainerLowest,
                    shadowElevation = 4.dp
                ) {
                    EmbeddedQueuePane(
                        queue = currentPlaybackQueue,
                        currentQueueSourceName = currentQueueSourceName,
                        currentSongId = currentSongNonNull.id,
                        currentMediaItemIndex = infrequentPlayerState.currentMediaItemIndex,
                        isPlaying = infrequentPlayerState.isPlaying,
                        onPlaySong = { song, index ->
                            playerViewModel.showAndPlaySong(
                                song = song,
                                contextSongs = currentPlaybackQueue,
                                queueName = currentQueueSourceName,
                                indexInQueue = index
                            )
                        },
                        onRemoveSong = { songId -> playerViewModel.removeSongFromQueue(songId) },
                        onReorder = { from, to -> playerViewModel.reorderQueueItem(from, to) },
                        onSongInfoClick = { song -> sheetActionHandlers.onSelectedSongForInfoChange(song) },
                        onClose = { isSidePanelQueueOpen = false },
                        isShuffleOn = infrequentPlayerState.isShuffleEnabled,
                        repeatMode = infrequentPlayerState.repeatMode,
                        onToggleShuffle = { playerViewModel.toggleShuffle() },
                        onToggleRepeat = { playerViewModel.cycleRepeatMode() },
                        playerViewModel = playerViewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    val shouldRenderSongInfoHost = !sheetOverlayState.internalIsKeyboardVisible &&
        sheetModalOverlayController.selectedSongForInfo != null

    UnifiedPlayerQueueAndSongInfoHost(
        shouldRenderHost = shouldRenderSongInfoHost,
        keepQueueSheetWarm = false,
        isQueueTelemetryActive = false,
        albumColorScheme = albumColorScheme,
        queueScrimAlphaProvider = sheetOverlayState.queueScrimAlphaProvider,
        showQueueScrim = false,
        showQueueSheet = false,
        queueHiddenOffsetPx = queueSheetState.queueHiddenOffsetPx,
        queueSheetOffset = queueSheetState.queueSheetOffset,
        queuePredictiveBackProgress = queuePredictiveBackProgress,
        queueSheetHeightPx = queueSheetState.queueSheetHeightPx,
        onQueueSheetHeightPxChange = queueSheetState.onQueueSheetHeightPxChange,
        configurationResetKey = configuration,
        currentQueueSourceName = currentQueueSourceName,
        infrequentPlayerState = infrequentPlayerState,
        playerViewModel = playerViewModel,
        selectedSongForInfo = sheetModalOverlayController.selectedSongForInfo,
        onSelectedSongForInfoChange = sheetActionHandlers.onSelectedSongForInfoChange,
        onAnimateQueueSheet = sheetActionHandlers.animateQueueSheet,
        onBeginQueueDrag = sheetActionHandlers.beginQueueDrag,
        onDragQueueBy = sheetActionHandlers.dragQueueBy,
        onEndQueueDrag = sheetActionHandlers.endQueueDrag,
        onLaunchSaveQueueOverlay = sheetActionHandlers.onLaunchSaveQueueOverlay,
        onNavigateToAlbum = sheetActionHandlers.onNavigateToAlbum,
        onNavigateToArtist = sheetActionHandlers.onNavigateToArtist,
        onNavigateToGenre = sheetActionHandlers.onNavigateToGenre
    )

    UnifiedPlayerSaveQueueLayer(
        pendingOverlay = sheetModalOverlayController.pendingSaveQueueOverlay,
        onDismissOverlay = { sheetModalOverlayController.dismissSaveQueueOverlay() }
    )
}
