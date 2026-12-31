package com.lostf1sh.pixelplayeross

import com.lostf1sh.pixelplayeross.presentation.navigation.navigateSafely
import com.lostf1sh.pixelplayeross.presentation.navigation.navigateToTopLevelSafely
import kotlinx.collections.immutable.toImmutableList

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import com.lostf1sh.pixelplayeross.utils.traceSection
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.CallSuper
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.window.core.layout.WindowSizeClass
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerSheetState

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.lostf1sh.pixelplayeross.data.preferences.AppThemeMode
import com.lostf1sh.pixelplayeross.data.preferences.NavBarStyle
import com.lostf1sh.pixelplayeross.data.preferences.sanitizeNavBarCornerRadius
import com.lostf1sh.pixelplayeross.data.preferences.SidebarShortcutKeys
import com.lostf1sh.pixelplayeross.data.preferences.ThemePreferencesRepository
import com.lostf1sh.pixelplayeross.data.preferences.ThemePreset
import com.lostf1sh.pixelplayeross.data.preferences.InterfaceAppearance
import com.lostf1sh.pixelplayeross.data.preferences.UserPreferencesRepository
import com.lostf1sh.pixelplayeross.data.service.MusicService
import com.lostf1sh.pixelplayeross.data.worker.SyncManager
import com.lostf1sh.pixelplayeross.data.worker.SyncProgress
import com.lostf1sh.pixelplayeross.presentation.components.AllFilesAccessDialog
import com.lostf1sh.pixelplayeross.presentation.components.AppSidebarDrawer
import com.lostf1sh.pixelplayeross.presentation.components.CrashReportDialog
import com.lostf1sh.pixelplayeross.presentation.components.DismissUndoBar
import com.lostf1sh.pixelplayeross.presentation.components.DrawerDestination
import com.lostf1sh.pixelplayeross.presentation.components.MiniPlayerBottomSpacer
import com.lostf1sh.pixelplayeross.presentation.components.MiniPlayerHeight
import com.lostf1sh.pixelplayeross.presentation.components.PlayerInternalNavigationBar
import com.lostf1sh.pixelplayeross.presentation.components.PlayerNavigationRail
import com.lostf1sh.pixelplayeross.presentation.components.SmartMixHost
import com.lostf1sh.pixelplayeross.presentation.components.UnifiedPlayerSheetV2
import com.lostf1sh.pixelplayeross.presentation.components.calculatePlayerSheetCollapsedTargetY
import com.lostf1sh.pixelplayeross.presentation.components.resolveNavBarOccupiedHeight
import com.lostf1sh.pixelplayeross.presentation.components.resolveNavBarSurfaceHeight
import com.lostf1sh.pixelplayeross.presentation.components.sanitizeNavigationBarBottomInset
import com.lostf1sh.pixelplayeross.presentation.navigation.AppNavigation
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen
import com.lostf1sh.pixelplayeross.presentation.screens.SetupScreen
import com.lostf1sh.pixelplayeross.presentation.viewmodel.MainViewModel
import com.lostf1sh.pixelplayeross.presentation.viewmodel.PlayerViewModel
import com.lostf1sh.pixelplayeross.presentation.splash.PixelPlayerSplash
import com.lostf1sh.pixelplayeross.ui.theme.PixelPlayerTheme
import com.lostf1sh.pixelplayeross.ui.theme.resolveAppWideNowPlayingColorSchemePair
import com.lostf1sh.pixelplayeross.ui.theme.LocalShowScrollbar
import com.lostf1sh.pixelplayeross.utils.AppLocaleManager
import com.lostf1sh.pixelplayeross.utils.CrashHandler
import com.lostf1sh.pixelplayeross.utils.LogUtils
import com.lostf1sh.pixelplayeross.utils.shouldKeepScreenAwake
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape
import com.lostf1sh.pixelplayeross.presentation.utils.AppHapticsConfig
import com.lostf1sh.pixelplayeross.presentation.utils.LocalAppHapticsConfig
import com.lostf1sh.pixelplayeross.presentation.utils.NoOpHapticFeedback
import com.lostf1sh.pixelplayeross.utils.CrashLogData
import javax.annotation.concurrent.Immutable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map


@Immutable
data class BottomNavItem(
    /** Shown as the tab label and content description, so it follows the app language. */
    @StringRes val labelResId: Int,
    @DrawableRes val iconResId: Int,
    @DrawableRes val selectedIconResId: Int? = null,
    val screen: Screen
)

/** Maps a top-level [AppTabId] to a [BottomNavItem] for the bottom navigation bar and rail. */
internal fun com.lostf1sh.pixelplayeross.data.model.AppTabId.toBottomNavItem(): BottomNavItem {
    val screen = when (this) {
        com.lostf1sh.pixelplayeross.data.model.AppTabId.HOME -> Screen.Home
        com.lostf1sh.pixelplayeross.data.model.AppTabId.SONGS -> Screen.Songs
        com.lostf1sh.pixelplayeross.data.model.AppTabId.PLAYLISTS -> Screen.Playlists
        com.lostf1sh.pixelplayeross.data.model.AppTabId.FOLDERS -> Screen.Folders
        com.lostf1sh.pixelplayeross.data.model.AppTabId.ALBUMS -> Screen.Albums
        com.lostf1sh.pixelplayeross.data.model.AppTabId.ARTISTS -> Screen.Artists
        com.lostf1sh.pixelplayeross.data.model.AppTabId.GENRES -> Screen.Genres
        com.lostf1sh.pixelplayeross.data.model.AppTabId.QUEUE -> Screen.Queue
    }
    return BottomNavItem(
        labelResId = labelRes,
        iconResId = iconRes,
        selectedIconResId = selectedIconRes,
        screen = screen
    )
}

/** Default top-level destinations shared by the bottom navigation bar and the navigation rail. */
internal val MainNavItems: ImmutableList<BottomNavItem> =
    com.lostf1sh.pixelplayeross.data.model.AppTabId.DEFAULT_PINNED
        .map { it.toBottomNavItem() }
        .toImmutableList()

private data class DismissUndoBarSlice(
    val isVisible: Boolean = false,
    val durationMillis: Long = 4000L
)

private const val SYSTEM_SPLASH_HANDOFF_MS = 150L

@androidx.annotation.OptIn(UnstableApi::class)
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val playerViewModel: PlayerViewModel by viewModels()
    private val mainViewModel: MainViewModel by viewModels()
    private var isUIVisiblyReady = false
    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository
    @Inject
    lateinit var themePreferencesRepository: ThemePreferencesRepository
    @Inject
    lateinit var syncManager: SyncManager
    private val _pendingPlaylistNavigation = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val _pendingShuffleAll = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** Flips when the system splash view is removed; PixelPlayerSplash starts animating then. */
    private val systemSplashGone = mutableStateOf(false)

    private val requestAllFilesAccessLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { _ ->
    }

    @CallSuper
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        LogUtils.d(this, "onCreate")
        val splashScreen = installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    combine(
                        userPreferencesRepository.keepScreenAwakeWhilePlayingFlow,
                        playerViewModel.stablePlayerState
                            .map { state -> state.isPlaying }
                            .distinctUntilChanged(),
                        ::shouldKeepScreenAwake,
                    ).distinctUntilChanged().collect { keepAwake ->
                        if (keepAwake) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                } finally {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }

        val splashStartTimeMs = android.os.SystemClock.elapsedRealtime()
        splashScreen.setKeepOnScreenCondition {
            val elapsed = android.os.SystemClock.elapsedRealtime() - splashStartTimeMs
            elapsed < 450L && mainViewModel.isSetupComplete.value == null
        }

        val isBenchmarkMode = intent.getBooleanExtra("is_benchmark", false)
        val startupAnimationEnabled =
            UserPreferencesRepository.readStartupAnimationEnabledFast(this)

        // The animated splash is opt-in (off by default for instant launch), plays on fresh
        // launches only (not on recreation), and never when animations are off or benchmarking.
        val playAnimatedSplash = startupAnimationEnabled &&
            savedInstanceState == null &&
            !isBenchmarkMode &&
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        if (playAnimatedSplash) {
            // PixelPlayerSplash's first frame is the system splash's last one, so the system view
            // only needs a short fade to cover device-specific icon rendering differences.
            splashScreen.setOnExitAnimationListener { provider ->
                provider.view.animate()
                    .alpha(0f)
                    .setDuration(SYSTEM_SPLASH_HANDOFF_MS)
                    .withEndAction {
                        provider.remove()
                        systemSplashGone.value = true
                    }
                    .start()
            }
        }
        val shouldBenchmarkRebuildDatabase =
            isBenchmarkMode && intent.getBooleanExtra("benchmark_rebuild_database", false)
        Timber.tag("CadenceBenchmark").i(
            "onCreate benchmark=$isBenchmarkMode rebuildDatabase=$shouldBenchmarkRebuildDatabase"
        )
        if (shouldBenchmarkRebuildDatabase) {
            lifecycleScope.launch {
                userPreferencesRepository.setInitialSetupDone(true)
                Timber.tag("CadenceBenchmark").i("Enqueueing benchmark database rebuild")
                syncManager.rebuildDatabase()
                delay(1_500L)
                playerViewModel.prepareBenchmarkPlayerFromLibrary()
            }
        }

        setContent {
            val systemDarkTheme = isSystemInDarkTheme()
            val appThemeMode by themePreferencesRepository.appThemeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.FOLLOW_SYSTEM)
            val themePreset by themePreferencesRepository.themePresetFlow.collectAsStateWithLifecycle(initialValue = ThemePreset.DEFAULT)
            val interfaceAppearance by themePreferencesRepository.interfaceAppearanceFlow.collectAsStateWithLifecycle(initialValue = InterfaceAppearance())
            val useDarkTheme = when (appThemeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                else -> systemDarkTheme
            }
            val globalNowPlayingThemeEnabled by themePreferencesRepository
                .globalNowPlayingThemeEnabledFlow
                .collectAsStateWithLifecycle(initialValue = true)
            val activePlayerColorSchemePair by playerViewModel
                .activePlayerColorSchemePair
                .collectAsStateWithLifecycle()
            val themedAlbumArtUri by playerViewModel
                .currentThemedAlbumArtUri
                .collectAsStateWithLifecycle()
            // Narrow root slice so play/pause/shuffle/queue/lyrics updates never recompose PixelPlayerTheme
            val rootNowPlayingSlice by remember(playerViewModel) {
                playerViewModel.stablePlayerState
                    .map { state ->
                        Triple(
                            state.currentSong?.id,
                            state.currentSong?.albumArtUriString,
                            state.isPlaying
                        )
                    }
                    .distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = Triple(null, null, false))
            val currentSongId = rootNowPlayingSlice.first
            val currentArtworkUri = rootNowPlayingSlice.second
            val isCurrentlyPlaying = rootNowPlayingSlice.third
            val currentSongScheme = activePlayerColorSchemePair.takeIf {
                !currentArtworkUri.isNullOrBlank() && currentArtworkUri == themedAlbumArtUri
            }
            var lastValidNowPlayingSongId by remember { mutableStateOf<String?>(null) }
            var lastValidNowPlayingScheme by remember {
                mutableStateOf<com.lostf1sh.pixelplayeross.presentation.viewmodel.ColorSchemePair?>(null)
            }
            LaunchedEffect(currentSongId, currentSongScheme) {
                when {
                    currentSongId == null -> {
                        lastValidNowPlayingSongId = null
                        lastValidNowPlayingScheme = null
                    }
                    currentSongScheme != null -> {
                        lastValidNowPlayingSongId = currentSongId
                        lastValidNowPlayingScheme = currentSongScheme
                    }
                }
            }
            val appWideNowPlayingScheme = resolveAppWideNowPlayingColorSchemePair(
                enabled = globalNowPlayingThemeEnabled,
                currentSongId = currentSongId,
                isPlaying = isCurrentlyPlaying,
                currentSongScheme = currentSongScheme,
                lastValidSongId = lastValidNowPlayingSongId,
                lastValidScheme = lastValidNowPlayingScheme,
                hasAlbumArt = !currentArtworkUri.isNullOrBlank()
            )
            val isSetupComplete by mainViewModel.isSetupComplete.collectAsStateWithLifecycle()
            
            var showCrashReportDialog by remember { mutableStateOf(false) }
            var crashLogData by remember { mutableStateOf<CrashLogData?>(null) }
            
            val permissions = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.READ_MEDIA_AUDIO)
                } else {
                    listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }
            @OptIn(ExperimentalPermissionsApi::class)
            val permissionState = rememberMultiplePermissionsState(permissions = permissions)
            val permissionsValid = permissionState.allPermissionsGranted
            val showSetupScreen = remember(isSetupComplete, permissionsValid, isBenchmarkMode) {
                when {
                    isBenchmarkMode -> false
                    isSetupComplete == null -> null
                    else -> !isSetupComplete!! || !permissionsValid
                }
            }

            LaunchedEffect(showSetupScreen) {
                if (showSetupScreen == false) {
                     LogUtils.i(this, "Setup complete/skipped and permissions valid. Starting sync.")
                     mainViewModel.startSync()
                }
            }

            LaunchedEffect(Unit) {
                if (!isBenchmarkMode && CrashHandler.hasCrashLog()) {
                    crashLogData = CrashHandler.getCrashLog()
                    showCrashReportDialog = true
                }
            }

            PixelPlayerTheme(
                darkTheme = useDarkTheme,
                colorSchemePairOverride = appWideNowPlayingScheme,
                themePreset = themePreset,
                interfaceAppearance = interfaceAppearance
            ) {
                var contentVisible by remember { mutableStateOf(!playAnimatedSplash) }
                val contentAlpha by animateFloatAsState(
                    targetValue = if (contentVisible) 1f else 0f,
                    animationSpec = tween(
                        durationMillis = if (playAnimatedSplash) 250 else 0,
                        easing = LinearOutSlowInEasing
                    ),
                    label = "AppContentAlpha"
                )

                if (playAnimatedSplash) {
                    LaunchedEffect(Unit) {
                        contentVisible = true
                    }
                }

                var showAnimatedSplash by remember { mutableStateOf(playAnimatedSplash) }

                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha },
                        color = MaterialTheme.colorScheme.background
                    ) {
                        if (showSetupScreen == null) {
                            SetupGateLoadingScreen()
                        } else {
                            AnimatedContent(
                                targetState = showSetupScreen,
                                transitionSpec = {
                                    if (targetState) {
                                        fadeIn(animationSpec = tween(400)) togetherWith fadeOut(animationSpec = tween(400))
                                    } else {
                                        scaleIn(initialScale = 0.95f, animationSpec = tween(450)) + fadeIn(animationSpec = tween(450)) togetherWith
                                                slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(450)) + fadeOut(animationSpec = tween(450))
                                    }
                                },
                                label = "SetupTransition"
                            ) { shouldShowSetup ->
                                if (shouldShowSetup) {
                                    SetupScreen(onSetupComplete = {
                                    })
                                } else {
                                    MainAppContent(playerViewModel, mainViewModel)
                                }
                            }
                        }

                        if (showCrashReportDialog && crashLogData != null) {
                            CrashReportDialog(
                                crashLog = crashLogData!!,
                                onDismiss = {
                                    CrashHandler.clearCrashLog()
                                    crashLogData = null
                                    showCrashReportDialog = false
                                }
                            )
                        }
                    }

                    if (showAnimatedSplash) {
                        PixelPlayerSplash(
                            systemSplashGone = systemSplashGone.value,
                            onFinished = { showAnimatedSplash = false }
                        )
                    }
                }
            }
        }
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        when {
            intent.action == MainActivityIntentContract.ACTION_SHUFFLE_ALL -> {
                Timber.tag("TileDebug").d("handleIntent: ACTION_SHUFFLE_ALL received")
                playerViewModel.triggerShuffleAllFromTile()
                intent.action = null
            }
            
            intent.action == MainActivityIntentContract.ACTION_OPEN_PLAYLIST -> {
                intent.getStringExtra(MainActivityIntentContract.EXTRA_PLAYLIST_ID)?.let { playlistId ->
                    _pendingPlaylistNavigation.value = playlistId
                }
                intent.action = null
            }

            intent.getBooleanExtra("ACTION_SHOW_PLAYER", false) -> {
                playerViewModel.showPlayer()
            }

            intent.action == android.content.Intent.ACTION_VIEW && intent.data != null -> {
                intent.data?.let { uri ->
                    persistUriPermissionIfNeeded(intent, uri)
                    playerViewModel.playExternalUri(uri)
                }
                clearExternalIntentPayload(intent)
            }

            intent.action == android.content.Intent.ACTION_SEND && intent.type?.startsWith("audio/") == true -> {
                resolveStreamUri(intent)?.let { uri ->
                    persistUriPermissionIfNeeded(intent, uri)
                    playerViewModel.playExternalUri(uri)
                }
                clearExternalIntentPayload(intent)
            }
            
            intent.action == "com.cadence.music.ACTION_PLAY_SONG" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                     intent.getParcelableExtra("song", com.lostf1sh.pixelplayeross.data.model.Song::class.java)?.let { song ->
                         playerViewModel.playSong(song)
                     }
                } else {
                     @Suppress("DEPRECATION")
                     intent.getParcelableExtra<com.lostf1sh.pixelplayeross.data.model.Song>("song")?.let { song ->
                         playerViewModel.playSong(song)
                     }
                }
                intent.action = null
            }
        }
    }
    
    private fun resolveStreamUri(intent: Intent): android.net.Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri::class.java)?.let { return it }
        } else {
            @Suppress("DEPRECATION")
            val legacyUri = intent.getParcelableExtra<android.net.Uri>(android.content.Intent.EXTRA_STREAM)
            if (legacyUri != null) return legacyUri
        }

        intent.clipData?.let { clipData ->
            if (clipData.itemCount > 0) {
                return clipData.getItemAt(0).uri
            }
        }

        return intent.data
    }

    private fun persistUriPermissionIfNeeded(intent: Intent, uri: android.net.Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            val hasPersistablePermission = intent.flags and android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0
            if (hasPersistablePermission) {
                val takeFlags = intent.flags and (android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                if (takeFlags != 0) {
                    try {
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (securityException: SecurityException) {
                        Timber.tag("MainActivity").w(securityException, "Unable to persist URI permission for $uri")
                    } catch (illegalArgumentException: IllegalArgumentException) {
                        Timber.tag("MainActivity").w(illegalArgumentException, "Persistable URI permission not granted for $uri")
                    }
                }
            }
        }
    }

    private fun clearExternalIntentPayload(intent: Intent) {
        intent.data = null
        intent.clipData = null
        intent.removeExtra(android.content.Intent.EXTRA_STREAM)
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun SetupGateLoadingScreen() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularWavyProgressIndicator()
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.setup_gate_preparing),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    @Composable
    private fun MainAppContent(
        playerViewModel: PlayerViewModel,
        mainViewModel: MainViewModel
    ) = traceSection("MainActivity.MainAppContent") {
        val navController = rememberNavController()
        val isSyncing by mainViewModel.isSyncing.collectAsStateWithLifecycle()
        val hasCompletedInitialSync by mainViewModel.hasCompletedInitialSync.collectAsStateWithLifecycle()
        val syncProgress by mainViewModel.syncProgress.collectAsStateWithLifecycle()

        val context = LocalContext.current
        LaunchedEffect(Unit) {
            mainViewModel.syncFailed.collect {
                Toast.makeText(
                    context,
                    context.getString(R.string.sync_failed_toast),
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        val isMediaControllerReady by playerViewModel.isMediaControllerReady.collectAsStateWithLifecycle()
        
        val pendingPlaylistNav by _pendingPlaylistNavigation.collectAsStateWithLifecycle()
        var processedPlaylistId by remember { mutableStateOf<String?>(null) }
        
        LaunchedEffect(pendingPlaylistNav, isMediaControllerReady) {
            val playlistId = pendingPlaylistNav
            if (playlistId != null && playlistId != processedPlaylistId && isMediaControllerReady) {
                processedPlaylistId = playlistId
                var success = false
                var attempts = 0
                while (!success && attempts < 50) {
                    try {
                        success = navController.navigateSafely(Screen.PlaylistDetail.createRoute(playlistId))
                        if (success) {
                            _pendingPlaylistNavigation.value = null
                        } else {
                            delay(100)
                            attempts++
                        }
                    } catch (e: IllegalArgumentException) {
                        delay(100)
                        attempts++
                    }
                }
            } else if (playlistId == null) {
                processedPlaylistId = null
            }
        }

        var canShowLoadingIndicator by remember { mutableStateOf(false) }
        var loadingShownTimestamp by remember { mutableStateOf(0L) }
        val minimumDisplayDuration = 1500L

        val shouldPotentiallyShowLoading = isSyncing && !hasCompletedInitialSync

        LaunchedEffect(shouldPotentiallyShowLoading) {
            if (shouldPotentiallyShowLoading) {
                delay(300L)
                if (mainViewModel.isSyncing.value && !mainViewModel.hasCompletedInitialSync.value) {
                    canShowLoadingIndicator = true
                    loadingShownTimestamp = System.currentTimeMillis()
                }
            } else {
                if (canShowLoadingIndicator && loadingShownTimestamp > 0) {
                    val elapsed = System.currentTimeMillis() - loadingShownTimestamp
                    val remaining = minimumDisplayDuration - elapsed
                    if (remaining > 0) {
                        delay(remaining)
                    }
                }
                canShowLoadingIndicator = false
                loadingShownTimestamp = 0L
            }
        }

        val rootDensity = LocalDensity.current
        val rootConfig = androidx.compose.ui.platform.LocalConfiguration.current
        var liveWindowDimensions by remember {
            mutableStateOf(rootConfig.screenWidthDp.toFloat() to rootConfig.screenHeightDp.toFloat())
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    if (size.width > 0 && size.height > 0) {
                        val next = (size.width / rootDensity.density) to (size.height / rootDensity.density)
                        if (next != liveWindowDimensions) {
                            liveWindowDimensions = next
                        }
                    }
                }
        ) {
            CompositionLocalProvider(
                com.lostf1sh.pixelplayeross.presentation.utils.LocalWindowDimensionsDp provides liveWindowDimensions
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MainUI(playerViewModel, navController)

                    if (canShowLoadingIndicator) {
                        LoadingOverlay(syncProgress)
                    }
                }
            }
        }
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    @Composable
    private fun MainUI(
        playerViewModel: PlayerViewModel,
        navController: NavHostController
    ) = traceSection("MainActivity.MainUI") {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        var isSearchBarActive by rememberSaveable { mutableStateOf(false) }
        val isWideAdaptive = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsWideAdaptiveLayout()
        val isTabletPortrait = com.lostf1sh.pixelplayeross.presentation.utils.rememberIsTabletPortrait()
        val useNavigationRail = isWideAdaptive && !isTabletPortrait
        val adaptiveRailWidth = com.lostf1sh.pixelplayeross.presentation.utils.rememberAdaptiveRailWidth()

        val routesWithHiddenNavigationBar = remember {
            setOf(
                Screen.Settings.route,
                Screen.Accounts.route,
                Screen.PlaylistDetail.route,
                Screen.DailyMixScreen.route,
                Screen.RecentlyPlayed.route,
                Screen.GenreDetail.route,
                Screen.AlbumDetail.route,
                Screen.ArtistDetail.route,
                Screen.NavBarCrRad.route,
                Screen.About.route,
                Screen.Licenses.route,
                Screen.Stats.route,
                Screen.Recap.route,
                Screen.EditTransition.route,
                Screen.Experimental.route,
                Screen.LyricsSettings.route,
                Screen.ArtistSettings.route,
                Screen.Equalizer.route,
                Screen.SettingsCategory.route,
                Screen.DelimiterConfig.route,
                Screen.PaletteStyle.route,
                Screen.RecentlyPlayed.route,
                Screen.DeviceCapabilities.route,
                Screen.EasterEgg.route,
                Screen.WordDelimiterConfig.route,
                Screen.ExcludedDirectories.route,
                Screen.Search.route,
                Screen.Favorites.route,
                Screen.RediscoverMix.route,
                Screen.YourMix.route
            )
        }
        val shouldHideNavigationBar by remember(currentRoute, isSearchBarActive) {
            derivedStateOf {
                if (currentRoute == Screen.Search.route && isSearchBarActive) {
                    true
                } else {
                    currentRoute?.let { route ->
                        routesWithHiddenNavigationBar.any { hiddenRoute ->
                            if (hiddenRoute.contains("{")) {
                                route.startsWith(hiddenRoute.substringBefore("{"))
                            } else {
                                route == hiddenRoute
                            }
                        }
                    } ?: false
                }
            }
        }
        val tabletPersistentSidebarRoutes = remember {
            setOf(Screen.Stats.route, Screen.Equalizer.route)
        }
        val shouldHideTabletSidebar by remember(currentRoute, shouldHideNavigationBar) {
            derivedStateOf {
                val isPersistentTab = currentRoute?.let { route ->
                    tabletPersistentSidebarRoutes.any { persistentRoute ->
                        if (persistentRoute.contains("{")) {
                            route.startsWith(persistentRoute.substringBefore("{"))
                        } else {
                            route == persistentRoute
                        }
                    }
                } ?: false
                if (isPersistentTab) false else shouldHideNavigationBar
            }
        }

        val navBarStyle by playerViewModel.navBarStyle.collectAsStateWithLifecycle()
        val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
        val navBarCornerRadiusRaw by playerViewModel.navBarCornerRadius.collectAsStateWithLifecycle()
        val navBarCornerRadius = sanitizeNavBarCornerRadius(navBarCornerRadiusRaw)
        val useSmoothCorners by playerViewModel.useSmoothCorners.collectAsStateWithLifecycle()
        val isMiniPlayerDismissing by playerViewModel.isMiniPlayerDismissing.collectAsStateWithLifecycle()
        val hapticsEnabled by playerViewModel.hapticsEnabled.collectAsStateWithLifecycle()
        val rootView = LocalView.current
        val platformHapticFeedback = LocalHapticFeedback.current
        val appHapticsConfig = remember(hapticsEnabled) {
            AppHapticsConfig(enabled = hapticsEnabled)
        }
        val scopedHapticFeedback = remember(platformHapticFeedback, appHapticsConfig.enabled) {
            if (appHapticsConfig.enabled) platformHapticFeedback else NoOpHapticFeedback
        }

        val systemNavBarInset = sanitizeNavigationBarBottomInset(
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        )
        val systemStatusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        LaunchedEffect(hapticsEnabled, rootView) {
            rootView.isHapticFeedbackEnabled = hapticsEnabled
            rootView.rootView?.isHapticFeedbackEnabled = hapticsEnabled
        }

        val horizontalPadding = if (navBarStyle == NavBarStyle.DEFAULT) {
            if (systemNavBarInset > 30.dp) 14.dp else systemNavBarInset
        } else {
            0.dp
        }
        val animatedBottomBarPadding by animateDpAsState(
            targetValue = if (navBarStyle == NavBarStyle.FULL_WIDTH) 0.dp else systemNavBarInset,
            animationSpec = tween(180, easing = FastOutSlowInEasing),
            label = "BottomBarPadding"
        )
        val bottomBarPadding = animatedBottomBarPadding
        val navBarHeight = resolveNavBarSurfaceHeight(navBarStyle, systemNavBarInset, navBarCompactMode)
        val navBarOccupiedHeight by remember(systemNavBarInset, navBarCompactMode, useNavigationRail) {
            derivedStateOf {
                resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode, useNavigationRail)
            }
        }
        val navBarVisibilityProgressState = animateFloatAsState(
            targetValue = if (shouldHideNavigationBar) 0f else 1f,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = 340f
            ),
            label = "NavBarVisibilityProgress"
        )
        // Compute resting mini-player bottom margin from the target visibility state rather than
        // reading navBarVisibilityProgressState.value in composition (which used to recompose the
        // entire app + player sheet on every frame of every route transition).
        val miniPlayerBottomMargin by remember(
            systemNavBarInset,
            navBarOccupiedHeight,
            shouldHideNavigationBar,
            useNavigationRail
        ) {
            derivedStateOf {
                if (useNavigationRail || shouldHideNavigationBar) {
                    systemNavBarInset
                } else if (navBarOccupiedHeight > systemNavBarInset) {
                    navBarOccupiedHeight
                } else {
                    systemNavBarInset
                }
            }
        }
        val shouldRenderNavigationBar by remember(shouldHideNavigationBar, navBarVisibilityProgressState) {
            derivedStateOf {
                !shouldHideNavigationBar || navBarVisibilityProgressState.value > 0.01f
            }
        }
        val isNavBarEffectivelyHidden = useNavigationRail || shouldHideNavigationBar

        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val navigationMenuStyle by userPreferencesRepository.navigationMenuStyleFlow
            .collectAsStateWithLifecycle(initialValue = com.lostf1sh.pixelplayeross.data.preferences.NavigationMenuStyle.FLOATING)
        val useFloatingMenu = !useNavigationRail &&
            navigationMenuStyle == com.lostf1sh.pixelplayeross.data.preferences.NavigationMenuStyle.FLOATING
        var isFloatingMenuOpen by remember { mutableStateOf(false) }

        LaunchedEffect(useNavigationRail, navigationMenuStyle) {
            if (!useFloatingMenu) {
                isFloatingMenuOpen = false
            }
        }

        val openSidebarDrawer: () -> Unit = remember(scope, drawerState, useFloatingMenu) {
            {
                if (useFloatingMenu) {
                    isFloatingMenuOpen = true
                } else {
                    scope.launch {
                        drawerState.animateTo(
                            targetValue = DrawerValue.Open,
                            anim = spring(
                                dampingRatio = 0.84f,
                                stiffness = 320f
                            )
                        )
                    }
                }
            }
        }

        LaunchedEffect(userPreferencesRepository) {
            userPreferencesRepository.clearDeprecatedPlayerSheetPreference()
        }

        val tabletInterfaceStyle by userPreferencesRepository.tabletInterfaceStyleFlow
            .collectAsStateWithLifecycle(
                initialValue = com.lostf1sh.pixelplayeross.data.preferences.TabletInterfaceStyle.REDESIGNED
            )
        val tabletPlayerWidthPercent by userPreferencesRepository.tabletPlayerWidthPercentFlow
            .collectAsStateWithLifecycle(
                initialValue = com.lostf1sh.pixelplayeross.data.preferences.DEFAULT_TABLET_PLAYER_WIDTH_PERCENT
            )
        val tabletOverlaySidebarShadow by userPreferencesRepository.tabletOverlaySidebarShadowFlow
            .collectAsStateWithLifecycle(initialValue = false)
        val tabletPlayerAutoWidth by userPreferencesRepository.tabletPlayerAutoWidthFlow
            .collectAsStateWithLifecycle(initialValue = true)
        val tabletSideQueuePlacement by userPreferencesRepository.tabletSideQueuePlacementFlow
            .collectAsStateWithLifecycle(
                initialValue = com.lostf1sh.pixelplayeross.data.preferences.TabletSideQueuePlacement.INSIDE_PANEL
            )
        val tabletMiniPlayerCenterOnScreen by userPreferencesRepository.tabletMiniPlayerCenterOnScreenFlow
            .collectAsStateWithLifecycle(initialValue = true)
        val tabletHomeLeftEdgeShadow by userPreferencesRepository.tabletHomeLeftEdgeShadowFlow
            .collectAsStateWithLifecycle(initialValue = false)
        val tabletHomeRightEdgeShadow by userPreferencesRepository.tabletHomeRightEdgeShadowFlow
            .collectAsStateWithLifecycle(initialValue = true)
        val tabletHomeEdgeShadows = remember(tabletHomeLeftEdgeShadow, tabletHomeRightEdgeShadow) {
            com.lostf1sh.pixelplayeross.presentation.utils.TabletHomeEdgeShadows(
                leftEnabled = tabletHomeLeftEdgeShadow,
                rightEnabled = tabletHomeRightEdgeShadow
            )
        }
        val isTabletRedesignedEligible =
            com.lostf1sh.pixelplayeross.presentation.utils.rememberIsTabletRedesignedEligible()
        val useRedesignedTablet = isTabletRedesignedEligible &&
            tabletInterfaceStyle == com.lostf1sh.pixelplayeross.data.preferences.TabletInterfaceStyle.REDESIGNED

        CompositionLocalProvider(
            LocalAppHapticsConfig provides appHapticsConfig,
            LocalHapticFeedback provides scopedHapticFeedback,
            LocalShowScrollbar provides false,
            com.lostf1sh.pixelplayeross.presentation.utils.LocalUseRedesignedTabletInterface provides useRedesignedTablet
        ) {
            val sidebarShortcuts by userPreferencesRepository.sidebarShortcutsFlow
                .collectAsStateWithLifecycle(initialValue = SidebarShortcutKeys.DEFAULT)
            val pinnedNavTabs by playerViewModel.pinnedNavTabsFlow.collectAsStateWithLifecycle()
            val pinnedNavItems = remember(pinnedNavTabs) {
                pinnedNavTabs.map { it.toBottomNavItem() }.toImmutableList()
            }
            val unpinnedNavTabs = remember(pinnedNavTabs) {
                com.lostf1sh.pixelplayeross.data.model.AppTabId.resolveUnpinnedTabs(pinnedNavTabs)
            }
            AppSidebarDrawer(
                drawerState = drawerState,
                selectedRoute = currentRoute ?: Screen.Home.route,
                enabledShortcuts = sidebarShortcuts,
                unpinnedTabs = unpinnedNavTabs,
                onTabSelected = { tab ->
                    scope.launch {
                        drawerState.animateTo(
                            targetValue = DrawerValue.Closed,
                            anim = spring(
                                dampingRatio = 0.86f,
                                stiffness = 340f
                            )
                        )
                    }
                    navController.navigateToTopLevelSafely(tab.route)
                },
                onShortcutsChanged = { shortcuts ->
                    scope.launch { userPreferencesRepository.setSidebarShortcuts(shortcuts) }
                },
                onDestinationSelected = { destination ->
                    scope.launch {
                        drawerState.animateTo(
                            targetValue = DrawerValue.Closed,
                            anim = spring(
                                dampingRatio = 0.86f,
                                stiffness = 340f
                            )
                        )
                    }
                    when (destination) {
                        DrawerDestination.Home -> navController.navigateToTopLevelSafely(Screen.Home.route)
                        DrawerDestination.Stats -> navController.navigateSafely(Screen.Stats.route)
                        DrawerDestination.Equalizer -> navController.navigateSafely(Screen.Equalizer.route)
                        DrawerDestination.Settings -> navController.navigateSafely(Screen.Settings.route)
                    }
                }
        ) {
            val railVisible = useNavigationRail && !shouldHideNavigationBar
            val animatedRailContentCornerRadiusState = animateDpAsState(
                targetValue = if (railVisible) navBarCornerRadius.dp else 0.dp,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
                label = "ScaffoldCornerRadiusForRail"
            )
            val railShapeCache = remember {
                object {
                    var lastDpInt: Int = -1
                    var shape: RoundedCornerShape = RoundedCornerShape(0.dp)
                    fun get(radius: Dp): RoundedCornerShape {
                        val dpInt = radius.value.toInt().coerceAtLeast(0)
                        if (dpInt != lastDpInt) {
                            lastDpInt = dpInt
                            shape = RoundedCornerShape(topStart = dpInt.dp, bottomStart = dpInt.dp)
                        }
                        return shape
                    }
                }
            }
            val railOffset = if (railVisible) adaptiveRailWidth else 0.dp
            val density = LocalDensity.current
            val rootWindowDims = com.lostf1sh.pixelplayeross.presentation.utils.LocalWindowDimensionsDp.current
            val fallbackConfig = androidx.compose.ui.platform.LocalConfiguration.current
            var containerDimensionsDp by remember {
                val initW = rootWindowDims?.first ?: fallbackConfig.screenWidthDp.toFloat()
                val initH = rootWindowDims?.second ?: fallbackConfig.screenHeightDp.toFloat()
                mutableStateOf(initW.dp to initH.dp)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .windowInsetsPadding(
                        WindowInsets.displayCutout
                            .union(WindowInsets.navigationBars)
                            .only(WindowInsetsSides.Horizontal)
                    )
                    .onSizeChanged { size ->
                        if (size.width > 0 && size.height > 0) {
                            val next = with(density) { size.width.toDp() to size.height.toDp() }
                            if (next != containerDimensionsDp) {
                                containerDimensionsDp = next
                            }
                        }
                    }
            ) {
                val containerWidth = containerDimensionsDp.first
                val containerHeight = containerDimensionsDp.second
                val screenHeightPx = remember(containerHeight, density) {
                    with(density) { containerHeight.toPx() }
                }

                val showPlayerContentInitially by remember {
                    playerViewModel.stablePlayerState
                        .map { it.currentSong?.id != null }
                        .distinctUntilChanged()
                }.collectAsStateWithLifecycle(initialValue = false)
                // The recap story is full screen; its own Play button closes it so the
                // player shows up again.
                val routesWithHiddenMiniPlayer = remember {
                    setOf(Screen.NavBarCrRad.route, Screen.Recap.route)
                }
                val shouldHideMiniPlayer by remember(currentRoute) {
                    derivedStateOf { currentRoute in routesWithHiddenMiniPlayer }
                }

                val miniPlayerH = remember(density) { with(density) { MiniPlayerHeight.toPx() } }
                val totalSheetHeightWhenContentCollapsedPx = if (showPlayerContentInitially && !shouldHideMiniPlayer) miniPlayerH else 0f

                val isSplitDetail = isWideAdaptive &&
                    com.lostf1sh.pixelplayeross.presentation.utils.isSplitDetailRoute(currentRoute)
                val isTopRightDocked = useNavigationRail &&
                    com.lostf1sh.pixelplayeross.presentation.utils.isTopRightMiniPlayerRoute(currentRoute)
                val isTabletPortraitSplitDock = isTabletPortrait && shouldRenderNavigationBar && !isSplitDetail
                val tabletPortraitNavWidth = (containerWidth * 0.44f).coerceIn(260.dp, 360.dp)

                val bottomMargin = miniPlayerBottomMargin
                val spacerPx = remember(density) { with(density) { MiniPlayerBottomSpacer.toPx() } }
                val bottomMarginPx = remember(bottomMargin, density) { with(density) { bottomMargin.toPx() } }
                val tabletDockBottomPx = remember(bottomBarPadding, density) {
                    with(density) { bottomBarPadding.toPx() }
                }
                val topDockedYPx = remember(systemStatusBarInset, density) {
                    with(density) {
                        (systemStatusBarInset + com.lostf1sh.pixelplayeross.presentation.utils.ADAPTIVE_TOP_BAR_TOP_OFFSET).toPx()
                    }
                }
                val sheetCollapsedTargetY = when {
                    isTopRightDocked && showPlayerContentInitially && !shouldHideMiniPlayer -> topDockedYPx
                    isTabletPortraitSplitDock && showPlayerContentInitially && !shouldHideMiniPlayer ->
                        screenHeightPx - totalSheetHeightWhenContentCollapsedPx - tabletDockBottomPx
                    else -> calculatePlayerSheetCollapsedTargetY(
                        containerHeightPx = screenHeightPx,
                        collapsedContentHeightPx = totalSheetHeightWhenContentCollapsedPx,
                        bottomMarginPx = bottomMarginPx,
                        bottomSpacerPx = spacerPx
                    )
                }

                var isTabletSidebarExpanded by rememberSaveable { mutableStateOf(false) }
                var isTabletSidebarOverlayOpen by remember { mutableStateOf(false) }
                var tabletPlayerMode by rememberSaveable {
                    mutableStateOf(com.lostf1sh.pixelplayeross.presentation.components.TabletPlayerMode.MINI)
                }
                val tabletSidePanelMorphProgress = remember {
                    androidx.compose.animation.core.Animatable(0f)
                }
                val tabletFullScreenProgress = remember {
                    androidx.compose.animation.core.Animatable(0f)
                }
                var tabletSidebarOccupiedWidth by remember { mutableStateOf(80.dp) }

                var sessionSidePanelWidthDp by remember { mutableStateOf<Float?>(null) }
                var isDraggingSidePanel by remember { mutableStateOf(false) }
                val isLandscapeContainer = containerWidth >= containerHeight
                LaunchedEffect(tabletPlayerAutoWidth, tabletPlayerWidthPercent, isLandscapeContainer) {
                    sessionSidePanelWidthDp = null
                }
                val tabletStatusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val tabletNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val tabletPanelHeightDp = (containerHeight - tabletStatusBarInset - tabletNavBarInset - 24.dp)
                    .value
                    .coerceAtLeast(360f)
                val defaultSidePanelWidth = com.lostf1sh.pixelplayeross.presentation.components
                    .computeTabletSidePanelWidthDp(
                        containerWidthDp = containerWidth.value,
                        panelHeightDp = tabletPanelHeightDp,
                        autoWidth = tabletPlayerAutoWidth,
                        manualWidthPercent = tabletPlayerWidthPercent,
                        isRetracted = false
                    ).dp
                val sidePanelPushesContent = containerWidth >= 760.dp &&
                    (containerWidth - defaultSidePanelWidth) >= 420.dp
                val sidePanelDragBounds = com.lostf1sh.pixelplayeross.presentation.components
                    .computeTabletSidePanelDragBoundsDp(
                        containerWidthDp = containerWidth.value,
                        sidebarWidthDp = if (shouldHideTabletSidebar) 0f else tabletSidebarOccupiedWidth.value,
                        pushesContent = sidePanelPushesContent
                    )
                val desiredSidePanelWidth = (
                    sessionSidePanelWidthDp?.coerceIn(
                        sidePanelDragBounds.minWidthDp,
                        sidePanelDragBounds.maxWidthDp
                    ) ?: defaultSidePanelWidth.value
                    ).dp
                val animatedSidePanelWidth by androidx.compose.animation.core.animateDpAsState(
                    targetValue = desiredSidePanelWidth,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f),
                    label = "tabletSidePanelWidth"
                )
                val effectiveSidePanelWidth = if (isDraggingSidePanel) desiredSidePanelWidth else animatedSidePanelWidth
                val remainingWidthForSidebar = if (
                    sidePanelPushesContent &&
                    tabletPlayerMode == com.lostf1sh.pixelplayeross.presentation.components.TabletPlayerMode.SIDE_PANEL
                ) {
                    containerWidth - effectiveSidePanelWidth
                } else {
                    containerWidth
                }
                val useOverlaySidebar = remainingWidthForSidebar < 820.dp

                LaunchedEffect(useOverlaySidebar) {
                    if (useOverlaySidebar) {
                        isTabletSidebarExpanded = false
                    } else {
                        isTabletSidebarOverlayOpen = false
                    }
                }
                LaunchedEffect(useRedesignedTablet) {
                    if (!useRedesignedTablet) {
                        isTabletSidebarOverlayOpen = false
                    }
                }

                val onSearchIconDoubleTap = remember(playerViewModel) {
                    { playerViewModel.onSearchNavIconDoubleTapped() }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (useRedesignedTablet) {
                                MaterialTheme.colorScheme.background
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        )
                ) {
                    if (useRedesignedTablet) {
                        AnimatedVisibility(
                            visible = !shouldHideTabletSidebar,
                            enter = expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f)
                            ) + fadeIn(animationSpec = tween(200)),
                            exit = shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f)
                            ) + fadeOut(animationSpec = tween(160))
                        ) {
                            com.lostf1sh.pixelplayeross.presentation.components.TabletPillNavigationSidebar(
                                navController = navController,
                                pinnedNavItems = pinnedNavItems,
                                unpinnedTabs = unpinnedNavTabs,
                                enabledShortcuts = sidebarShortcuts,
                                currentRoute = currentRoute,
                                isExpanded = isTabletSidebarExpanded && !useOverlaySidebar,
                                onToggleExpand = {
                                    if (useOverlaySidebar) {
                                        isTabletSidebarOverlayOpen = !isTabletSidebarOverlayOpen
                                    } else {
                                        isTabletSidebarExpanded = !isTabletSidebarExpanded
                                    }
                                },
                                onSearchIconDoubleTap = onSearchIconDoubleTap,
                                modifier = Modifier.onSizeChanged { size ->
                                    if (size.width > 0) {
                                        tabletSidebarOccupiedWidth = with(density) { size.width.toDp() }
                                    }
                                }
                            )
                        }
                    } else if (useNavigationRail) {
                        AnimatedVisibility(
                            visible = !shouldHideNavigationBar,
                            enter = expandHorizontally(
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f)
                            ) + fadeIn(animationSpec = tween(200)),
                            exit = shrinkHorizontally(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f)
                            ) + fadeOut(animationSpec = tween(160))
                        ) {
                            PlayerNavigationRail(
                                navController = navController,
                                navItems = pinnedNavItems,
                                currentRoute = currentRoute,
                                railWidth = adaptiveRailWidth,
                                compactMode = navBarCompactMode,
                                onOpenSidebar = openSidebarDrawer,
                                onSearchIconDoubleTap = onSearchIconDoubleTap
                            )
                        }
                    }

                    val contentPaneDimensionsState = remember {
                        mutableStateOf(containerWidth.value to containerHeight.value)
                    }
                    val isTabletSidePanelActivelyPushing = useRedesignedTablet &&
                        sidePanelPushesContent &&
                        tabletPlayerMode == com.lostf1sh.pixelplayeross.presentation.components.TabletPlayerMode.SIDE_PANEL &&
                        showPlayerContentInitially &&
                        !shouldHideMiniPlayer
                    val scaffoldTrailingCornerCache = remember {
                        object {
                            var lastDpInt: Int = -1
                            var shape: RoundedCornerShape = RoundedCornerShape(0.dp)
                            fun get(radius: Dp): RoundedCornerShape {
                                val dpInt = radius.value.toInt().coerceAtLeast(0)
                                if (dpInt != lastDpInt) {
                                    lastDpInt = dpInt
                                    shape = RoundedCornerShape(topEnd = dpInt.dp, bottomEnd = dpInt.dp)
                                }
                                return shape
                            }
                        }
                    }

                    val targetSidePanelPushDp = if (
                        useRedesignedTablet &&
                        sidePanelPushesContent &&
                        showPlayerContentInitially &&
                        !shouldHideMiniPlayer &&
                        tabletPlayerMode == com.lostf1sh.pixelplayeross.presentation.components.TabletPlayerMode.SIDE_PANEL
                    ) {
                        effectiveSidePanelWidth +
                            12.dp +
                            com.lostf1sh.pixelplayeross.presentation.components.TabletSidePanelGutterWidth
                    } else {
                        0.dp
                    }
                    val targetContentPaneWidthDp = (
                        containerWidth -
                            (if (shouldHideTabletSidebar) 0.dp else tabletSidebarOccupiedWidth) -
                            targetSidePanelPushDp
                        ).value.coerceAtLeast(240f)

                    LaunchedEffect(
                        useRedesignedTablet,
                        sidePanelPushesContent,
                        targetContentPaneWidthDp,
                        containerHeight.value,
                        isDraggingSidePanel
                    ) {
                        if (useRedesignedTablet && sidePanelPushesContent && !isDraggingSidePanel) {
                            val current = contentPaneDimensionsState.value
                            if (kotlin.math.abs(targetContentPaneWidthDp - current.first) >= 0.5f ||
                                kotlin.math.abs(containerHeight.value - current.second) >= 0.5f
                            ) {
                                contentPaneDimensionsState.value = targetContentPaneWidthDp to containerHeight.value
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(
                                if (useRedesignedTablet && sidePanelPushesContent) {
                                    Modifier.graphicsLayer {
                                        val morph = tabletSidePanelMorphProgress.value.coerceIn(0f, 1f)
                                        if (morph > 0.01f) {
                                            val r = 24.dp * morph
                                            shape = scaffoldTrailingCornerCache.get(r)
                                            clip = true
                                        } else {
                                            clip = false
                                        }
                                    }
                                } else if (!useRedesignedTablet && useNavigationRail) {
                                    Modifier.graphicsLayer {
                                        val r = animatedRailContentCornerRadiusState.value
                                        if (r > 0.5.dp) {
                                            shape = railShapeCache.get(r)
                                            clip = true
                                        } else {
                                            clip = false
                                        }
                                    }
                                } else {
                                    Modifier
                                }
                            ),
                bottomBar = {
                    // Reserves the bar's height for innerPadding; the bar itself is drawn above
                    // the player sheet further down.
                    if (!useRedesignedTablet && !useNavigationRail && shouldRenderNavigationBar) {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(navBarOccupiedHeight)
                        )
                    }
                }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { size ->
                                val isSidePanelMorphAnimating = useRedesignedTablet &&
                                    sidePanelPushesContent &&
                                    tabletSidePanelMorphProgress.isRunning &&
                                    !isDraggingSidePanel
                                if (!isSidePanelMorphAnimating && size.width > 0 && size.height > 0) {
                                    val next = with(density) { size.width.toDp().value to size.height.toDp().value }
                                    val current = contentPaneDimensionsState.value
                                    if (kotlin.math.abs(next.first - current.first) >= 0.5f ||
                                        kotlin.math.abs(next.second - current.second) >= 0.5f
                                    ) {
                                        contentPaneDimensionsState.value = next
                                    }
                                }
                            }
                    ) {
                        CompositionLocalProvider(
                            com.lostf1sh.pixelplayeross.presentation.utils.LocalContentPaneDimensionsState provides contentPaneDimensionsState,
                            com.lostf1sh.pixelplayeross.presentation.utils.LocalIsTabletSidePanelOpen provides isTabletSidePanelActivelyPushing,
                            com.lostf1sh.pixelplayeross.presentation.utils.LocalTabletHomeEdgeShadows provides tabletHomeEdgeShadows
                        ) {
                            AppNavigation(
                                playerViewModel = playerViewModel,
                                navController = navController,
                                paddingValues = innerPadding,
                                userPreferencesRepository = userPreferencesRepository,
                                onSearchBarActiveChange = { isSearchBarActive = it },
                                onOpenSidebar = if (useRedesignedTablet) {
                                    {
                                        if (useOverlaySidebar) {
                                            isTabletSidebarOverlayOpen = !isTabletSidebarOverlayOpen
                                        } else {
                                            isTabletSidebarExpanded = !isTabletSidebarExpanded
                                        }
                                    }
                                } else {
                                    openSidebarDrawer
                                }
                            )
                        }

                        val dismissUndoBarSlice by remember {
                            playerViewModel.playerUiState
                                .map { state ->
                                    DismissUndoBarSlice(
                                        isVisible = state.showDismissUndoBar,
                                        durationMillis = state.undoBarVisibleDuration
                                    )
                                }
                                .distinctUntilChanged()
                        }.collectAsStateWithLifecycle(initialValue = DismissUndoBarSlice())
                        val onUndoDismissPlaylist = remember(playerViewModel) {
                            { playerViewModel.undoDismissPlaylist() }
                        }
                        val onCloseDismissUndoBar = remember(playerViewModel) {
                            { playerViewModel.hideDismissUndoBar() }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = dismissUndoBarSlice.isVisible,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = innerPadding.calculateBottomPadding() + MiniPlayerBottomSpacer)
                                .padding(horizontal = horizontalPadding)
                        ) {
                            DismissUndoBar(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(MiniPlayerHeight)
                                    .padding(horizontal = 14.dp),
                                onUndo = onUndoDismissPlaylist,
                                onClose = onCloseDismissUndoBar,
                                durationMillis = dismissUndoBarSlice.durationMillis
                            )
                        }

                        SmartMixHost(
                            playerViewModel = playerViewModel,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = innerPadding.calculateBottomPadding() + MiniPlayerHeight)
                                .padding(horizontal = horizontalPadding)
                        )
                    }
                }

                    if (useRedesignedTablet && sidePanelPushesContent && showPlayerContentInitially && !shouldHideMiniPlayer) {
                        val pushWidth = (
                            effectiveSidePanelWidth +
                                12.dp +
                                com.lostf1sh.pixelplayeross.presentation.components.TabletSidePanelGutterWidth
                            ) * tabletSidePanelMorphProgress.value.coerceIn(0f, 1f)
                        if (pushWidth > 0.5.dp) {
                            Spacer(modifier = Modifier.width(pushWidth))
                        }
                    }
                }

                if (useRedesignedTablet) {
                    com.lostf1sh.pixelplayeross.presentation.components.TabletPillSidebarOverlay(
                        visible = isTabletSidebarOverlayOpen &&
                            useOverlaySidebar &&
                            !shouldHideTabletSidebar &&
                            tabletPlayerMode != com.lostf1sh.pixelplayeross.presentation.components.TabletPlayerMode.FULL_SCREEN,
                        navController = navController,
                        pinnedNavItems = pinnedNavItems,
                        unpinnedTabs = unpinnedNavTabs,
                        enabledShortcuts = sidebarShortcuts,
                        currentRoute = currentRoute,
                        onDismiss = { isTabletSidebarOverlayOpen = false },
                        onSearchIconDoubleTap = onSearchIconDoubleTap,
                        showShadow = tabletOverlaySidebarShadow
                    )

                    com.lostf1sh.pixelplayeross.presentation.components.TabletResponsivePlayerHost(
                        playerViewModel = playerViewModel,
                        navController = navController,
                        containerWidth = containerWidth,
                        containerHeight = containerHeight,
                        sidebarOccupiedWidth = if (shouldHideTabletSidebar) 0.dp else tabletSidebarOccupiedWidth,
                        targetSidePanelWidth = effectiveSidePanelWidth,
                        isDraggingSidePanel = isDraggingSidePanel,
                        onDragSidePanelStart = { isDraggingSidePanel = true },
                        onDragSidePanelDeltaDp = { deltaDp ->
                            val baseWidth = sessionSidePanelWidthDp ?: defaultSidePanelWidth.value
                            sessionSidePanelWidthDp = (baseWidth + deltaDp).coerceIn(
                                sidePanelDragBounds.minWidthDp,
                                sidePanelDragBounds.maxWidthDp
                            )
                        },
                        onDragSidePanelEnd = { isDraggingSidePanel = false },
                        onResetSidePanelWidth = {
                            isDraggingSidePanel = false
                            sessionSidePanelWidthDp = null
                        },
                        sideQueuePlacement = tabletSideQueuePlacement,
                        sidePanelPushesContent = sidePanelPushesContent,
                        centerMiniPlayerOnScreen = tabletMiniPlayerCenterOnScreen,
                        isSplitDetail = isSplitDetail,
                        playerMode = tabletPlayerMode,
                        onPlayerModeChange = { nextMode ->
                            tabletPlayerMode = nextMode
                            if (nextMode == com.lostf1sh.pixelplayeross.presentation.components.TabletPlayerMode.FULL_SCREEN) {
                                isTabletSidebarOverlayOpen = false
                            }
                        },
                        sidePanelMorphProgress = tabletSidePanelMorphProgress,
                        fullScreenProgress = tabletFullScreenProgress,
                        hideMiniPlayer = shouldHideMiniPlayer
                    )
                } else {

                // Overlay the dim scrim and player sheet above both the navigation rail and main
                // scaffold so expanding Now Playing covers the full window smoothly without
                // unmounting the rail or shifting layout width mid-transition.
                val isExpandedOrExpanding by remember {
                    derivedStateOf {
                        playerViewModel.playerContentExpansionFraction.value > 0.01f
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = isExpandedOrExpanding,
                    enter = fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(
                                    alpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.35f else 0.6f
                                )
                            )
                            .pointerInput(Unit) {
                                detectTapGestures {
                                    playerViewModel.collapsePlayerSheet()
                                }
                            }
                    )
                }

                val miniPlayerWidth = 460.dp
                val miniPlayerPaddingStart: Dp
                val miniPlayerPaddingEnd: Dp
                if (isSplitDetail) {
                    val contentWidth = (containerWidth - railOffset).coerceAtLeast(0.dp)
                    val leftPaneWidth =
                        contentWidth * com.lostf1sh.pixelplayeross.presentation.utils.DETAIL_SPLIT_LEFT_FRACTION
                    miniPlayerPaddingStart = railOffset + 12.dp
                    miniPlayerPaddingEnd = (contentWidth - leftPaneWidth + 12.dp).coerceAtLeast(12.dp)
                } else if (useNavigationRail) {
                    val contentWidth = (containerWidth - railOffset).coerceAtLeast(0.dp)
                    when {
                        isTopRightDocked -> {
                            miniPlayerPaddingStart = railOffset + (contentWidth * 0.50f) + 6.dp
                            miniPlayerPaddingEnd = 16.dp
                        }
                        else -> {
                            val centeredPadding = maxOf(12.dp, (contentWidth - miniPlayerWidth) / 2)
                            miniPlayerPaddingStart = railOffset + centeredPadding
                            miniPlayerPaddingEnd = centeredPadding
                        }
                    }
                } else if (isTabletPortraitSplitDock) {
                    miniPlayerPaddingStart = 16.dp
                    miniPlayerPaddingEnd = tabletPortraitNavWidth + 16.dp
                } else {
                    miniPlayerPaddingStart = horizontalPadding
                    miniPlayerPaddingEnd = horizontalPadding
                }

                // For tablet portrait unified bottom pill, draw the shared dock backing Surface
                // behind both the rounded mini-player pill (left) and the dock tabs (right) so the
                // player's rounded right corners nest flush inside the dock color with zero gap.
                val navBarElevation = 3.dp
                val navBarElevationPx = remember(navBarElevation, density) {
                    with(density) { navBarElevation.toPx() }
                }
                val bottomBarPaddingPx = remember(bottomBarPadding, density) {
                    with(density) { bottomBarPadding.toPx() }
                }
                val shadowOverflowPx = remember(navBarElevation, density) {
                    with(density) { (navBarElevation * 8).toPx() }
                }
                val hasActiveSplitSong = showPlayerContentInitially && !shouldHideMiniPlayer
                if (isTabletPortraitSplitDock && shouldRenderNavigationBar) {
                    var backingHeightPx by remember { mutableStateOf(0) }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(navBarOccupiedHeight)
                            .clipToBounds()
                    ) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .then(
                                    if (hasActiveSplitSong) {
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    } else {
                                        Modifier
                                            .width(tabletPortraitNavWidth + 16.dp)
                                            .padding(end = 16.dp)
                                    }
                                )
                                .padding(bottom = bottomBarPadding)
                                .onSizeChanged { backingHeightPx = it.height }
                                .graphicsLayer {
                                    val expansionHide = if (hasActiveSplitSong) {
                                        playerViewModel.playerContentExpansionFraction.value.coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    val routeHide = (1f - navBarVisibilityProgressState.value).coerceIn(0f, 1f)
                                    val hideFraction = maxOf(expansionHide, routeHide)
                                    translationY = (backingHeightPx + shadowOverflowPx + bottomBarPaddingPx) * hideFraction
                                }
                                .height(MiniPlayerHeight)
                                .graphicsLayer {
                                    shape = RoundedCornerShape(32.dp)
                                    clip = true
                                    shadowElevation = navBarElevationPx
                                },
                            color = NavigationBarDefaults.containerColor
                        ) {}
                    }
                }

                UnifiedPlayerSheetV2(
                    playerViewModel = playerViewModel,
                    sheetCollapsedTargetY = sheetCollapsedTargetY,
                    collapsedStateHorizontalPadding = miniPlayerPaddingStart,
                    collapsedStateHorizontalPaddingStart = miniPlayerPaddingStart,
                    collapsedStateHorizontalPaddingEnd = miniPlayerPaddingEnd,
                    hideMiniPlayer = shouldHideMiniPlayer,
                    containerHeight = containerHeight,
                    containerWidth = containerWidth,
                    navController = navController,
                    isNavBarHidden = isNavBarEffectivelyHidden,
                    isTopDocked = isTopRightDocked,
                    isUnifiedSplitLeft = isTabletPortraitSplitDock
                )

                // Phones draw the bottom bar here, above the player sheet. The sheet's container
                // spans the strip below the mini player, so in the Scaffold's bottomBar slot the
                // navigation items sat under it and never received taps (#272).
                if (!useNavigationRail && shouldRenderNavigationBar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        val currentSongId by remember {
                            playerViewModel.stablePlayerState
                                .map { it.currentSong?.id }
                                .distinctUntilChanged()
                        }.collectAsStateWithLifecycle(initialValue = null)
                        val showPlayerContentArea = currentSongId != null

                        val animatedNavBarCornerRadius = animateDpAsState(
                            targetValue = navBarCornerRadius.dp,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
                            label = "NavBarCornerRadius"
                        )

                        val animatedDefaultTopCornerRadius = animateDpAsState(
                            targetValue = if (showPlayerContentArea && !isMiniPlayerDismissing) 10.dp else navBarCornerRadius.dp,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
                            label = "NavBarDefaultTopCornerRadius"
                        )

                        var componentHeightPx by remember { mutableStateOf(0) }
                        val navBarShapeCache = remember { NavBarShapeCache() }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(navBarOccupiedHeight)
                                .clipToBounds()
                        ) {
                            val onSearchIconDoubleTap = remember(playerViewModel) {
                                { playerViewModel.onSearchNavIconDoubleTapped() }
                            }

                            Surface(
                                modifier = Modifier
                                    .align(if (isTabletPortraitSplitDock) Alignment.BottomEnd else Alignment.BottomCenter)
                                    .then(
                                        if (isTabletPortraitSplitDock) {
                                            Modifier.width(tabletPortraitNavWidth + 16.dp)
                                        } else {
                                            Modifier.fillMaxWidth()
                                        }
                                    )
                                    .padding(bottom = bottomBarPadding)
                                    .onSizeChanged { componentHeightPx = it.height }
                                    .graphicsLayer {
                                        val expansionHide = if (showPlayerContentArea) {
                                            playerViewModel.playerContentExpansionFraction.value.coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        val routeHide = (1f - navBarVisibilityProgressState.value).coerceIn(0f, 1f)
                                        val hideFraction = maxOf(expansionHide, routeHide)
                                        translationY = (componentHeightPx + shadowOverflowPx + bottomBarPaddingPx) * hideFraction
                                        alpha = 1f
                                    }
                                    .height(if (isTabletPortraitSplitDock) MiniPlayerHeight else navBarHeight)
                                    .padding(
                                        start = if (isTabletPortraitSplitDock) 0.dp else horizontalPadding,
                                        end = if (isTabletPortraitSplitDock) 16.dp else horizontalPadding
                                    )
                                    .graphicsLayer {
                                        if (isTabletPortraitSplitDock) {
                                            shape = RoundedCornerShape(
                                                topStart = 0.dp,
                                                bottomStart = 0.dp,
                                                topEnd = 32.dp,
                                                bottomEnd = 32.dp
                                            )
                                            clip = true
                                            shadowElevation = 0f
                                        } else {
                                            val fraction = playerViewModel.playerContentExpansionFraction.value
                                            val topDp = when {
                                                navBarStyle == NavBarStyle.DEFAULT -> animatedDefaultTopCornerRadius.value
                                                navBarStyle == NavBarStyle.FULL_WIDTH -> lerp(navBarCornerRadius.dp, 26.dp, fraction)
                                                showPlayerContentArea -> if (fraction < 0.2f) {
                                                    lerp(navBarCornerRadius.dp, 26.dp, (fraction / 0.2f).coerceIn(0f, 1f))
                                                } else {
                                                    26.dp
                                                }
                                                else -> navBarCornerRadius.dp
                                            }
                                            val bottomDp = when (navBarStyle) {
                                                NavBarStyle.FULL_WIDTH -> 0.dp
                                                else -> animatedNavBarCornerRadius.value
                                            }
                                            shape = navBarShapeCache.get(this, topDp.toPx(), bottomDp.toPx(), useSmoothCorners)
                                            clip = true
                                            shadowElevation = navBarElevationPx
                                        }
                                    },
                                color = if (isTabletPortraitSplitDock) androidx.compose.ui.graphics.Color.Transparent else NavigationBarDefaults.containerColor
                            ) {
                                PlayerInternalNavigationBar(
                                    navController = navController,
                                    navItems = pinnedNavItems,
                                    currentRoute = currentRoute,
                                    navBarStyle = navBarStyle,
                                    compactMode = navBarCompactMode,
                                    bottomBarPadding = bottomBarPadding,
                                    onSearchIconDoubleTap = onSearchIconDoubleTap,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                com.lostf1sh.pixelplayeross.presentation.components.AppFloatingContextMenu(
                    visible = isFloatingMenuOpen && useFloatingMenu,
                    selectedRoute = currentRoute ?: Screen.Home.route,
                    enabledShortcuts = sidebarShortcuts,
                    unpinnedTabs = unpinnedNavTabs,
                    onTabSelected = { tab ->
                        isFloatingMenuOpen = false
                        navController.navigateToTopLevelSafely(tab.route)
                    },
                    onDestinationSelected = { destination ->
                        isFloatingMenuOpen = false
                        when (destination) {
                            DrawerDestination.Home -> navController.navigateToTopLevelSafely(Screen.Home.route)
                            DrawerDestination.Stats -> navController.navigateSafely(Screen.Stats.route)
                            DrawerDestination.Equalizer -> navController.navigateSafely(Screen.Equalizer.route)
                            DrawerDestination.Settings -> navController.navigateSafely(Screen.Settings.route)
                        }
                    },
                    onDismiss = { isFloatingMenuOpen = false }
                )
                }
            }
        }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun LoadingOverlay(syncProgress: SyncProgress) {
        val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
            targetValue = syncProgress.progress,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                stiffness = androidx.compose.animation.core.Spring.StiffnessLow
            ),
            label = "SyncProgressAnimation"
        )
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
                .clickable(enabled = false, onClick = {}),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                CircularWavyProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.sync_preparing_library),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                if (syncProgress.hasProgress) {
                    Spacer(modifier = Modifier.height(16.dp))
                    androidx.compose.material3.LinearWavyProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            R.string.sync_scanned_count,
                            syncProgress.currentCount,
                            syncProgress.totalCount
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }


    @androidx.annotation.OptIn(UnstableApi::class)
    override fun onStart() {
        super.onStart()
        LogUtils.d(this, "onStart")
        playerViewModel.onMainActivityStart()

        if (intent.getBooleanExtra("is_benchmark", false)) {
        }

        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        mediaControllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        mediaControllerFuture?.addListener({
        }, MoreExecutors.directExecutor())
    }

    override fun onStop() {
        super.onStop()
        LogUtils.d(this, "onStop")
        mediaControllerFuture?.let {
            MediaController.releaseFuture(it)
        }
    }

    override fun onResume() {
        super.onResume()
    }
}

/**
 * Returns a cached Shape instance for a quantized (top, bottom) radius pair.
 * Because the instance identity is stable while the radii don't move past a
 * sub-pixel threshold, the graphics layer reuses its cached Outline between
 * frames and only re-clips when the radius actually changes.
 */
private class NavBarShapeCache {
    private var lastTopPx: Float = Float.NaN
    private var lastBottomPx: Float = Float.NaN
    private var lastSmooth: Boolean = true
    private var cached: androidx.compose.ui.graphics.Shape = RectangleShape

    fun get(
        density: androidx.compose.ui.unit.Density,
        topPx: Float,
        bottomPx: Float,
        smooth: Boolean
    ): androidx.compose.ui.graphics.Shape {
        if (smooth == lastSmooth &&
            !lastTopPx.isNaN() &&
            kotlin.math.abs(topPx - lastTopPx) < 0.5f &&
            kotlin.math.abs(bottomPx - lastBottomPx) < 0.5f
        ) {
            return cached
        }
        lastTopPx = topPx
        lastBottomPx = bottomPx
        lastSmooth = smooth
        cached = with(density) {
            DynamicSmoothCornerShape(
                useSmoothCorners = smooth,
                topRadius = topPx.toDp(),
                bottomRadius = bottomPx.toDp()
            )
        }
        return cached
    }
}

/**
 * Fixed-radius corner shape. Swaps AbsoluteSmoothCornerShape for a plain
 * RoundedCornerShape when smooth corners are disabled in settings. The radius
 * values are identical in both branches, so the animated radius behavior is
 * unchanged regardless of which delegate is active. The resulting Outline is
 * cached per (size, layoutDirection) so repeated draws are cheap.
 */
private class DynamicSmoothCornerShape(
    private val useSmoothCorners: Boolean,
    private val topRadius: androidx.compose.ui.unit.Dp,
    private val bottomRadius: androidx.compose.ui.unit.Dp
) : androidx.compose.ui.graphics.Shape {

    private var cachedSize: androidx.compose.ui.geometry.Size =
        androidx.compose.ui.geometry.Size.Unspecified
    private var cachedLayoutDirection: androidx.compose.ui.unit.LayoutDirection? = null
    private var cachedOutline: androidx.compose.ui.graphics.Outline? = null

    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        cachedOutline?.let {
            if (cachedSize == size && cachedLayoutDirection == layoutDirection) return it
        }

        val delegate: androidx.compose.ui.graphics.Shape = if (useSmoothCorners) {
            AbsoluteSmoothCornerShape(
                cornerRadiusTL = topRadius,
                smoothnessAsPercentTL = 60,
                cornerRadiusTR = topRadius,
                smoothnessAsPercentTR = 60,
                cornerRadiusBL = bottomRadius,
                smoothnessAsPercentBL = 60,
                cornerRadiusBR = bottomRadius,
                smoothnessAsPercentBR = 60
            )
        } else {
            RoundedCornerShape(
                topStart = topRadius,
                topEnd = topRadius,
                bottomEnd = bottomRadius,
                bottomStart = bottomRadius
            )
        }

        return delegate.createOutline(size, layoutDirection, density).also {
            cachedSize = size
            cachedLayoutDirection = layoutDirection
            cachedOutline = it
        }
    }
}
