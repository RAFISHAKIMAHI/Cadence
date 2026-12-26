package com.lostf1sh.pixelplayeross.presentation.utils

import android.content.res.Configuration
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen

/**
 * True on tablets (width >= 600dp) and smartphones in landscape orientation
 * (landscape with width >= 540dp). Portrait phones always return false so
 * portrait UX stays untouched.
 */
@Composable
fun rememberIsWideAdaptiveLayout(): Boolean {
    val configuration = LocalConfiguration.current
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isMediumOrExpandedWidth =
        windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isLandscapePhone =
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
            configuration.screenWidthDp >= 540
    return isMediumOrExpandedWidth || isLandscapePhone
}

/**
 * True on compact-height landscape phones (shorter than 520dp tall), as opposed to tablets.
 */
@Composable
fun rememberIsCompactHeightLandscape(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        configuration.screenHeightDp < 520
}

/**
 * Width of the left navigation rail in adaptive landscape/tablet layouts.
 */
@Composable
fun rememberAdaptiveRailWidth(): Dp =
    if (rememberIsCompactHeightLandscape()) 68.dp else 80.dp

/**
 * Detail routes that use the locked-in Split Detail layout on landscape phones and tablets:
 * Left ~42% holds Banner -> Title -> Action buttons -> docked Mini-Player;
 * Right ~58% holds a pure scrollable song list.
 */
fun isSplitDetailRoute(route: String?): Boolean {
    if (route == null) return false
    return route == Screen.Favorites.route ||
        route == Screen.DailyMixScreen.route ||
        route == Screen.RediscoverMix.route ||
        route == Screen.YourMix.route ||
        route.startsWith("playlist_detail/") ||
        route.startsWith("album_detail/") ||
        route.startsWith("artist_detail/") ||
        route.startsWith("genre_detail/")
}

/**
 * Routes where the collapsed Mini-Player docks into the top-right 50% header slot on
 * landscape phones and tablets, leaving the left 50% for the Search bar or full tab title.
 */
fun isTopRightMiniPlayerRoute(route: String?): Boolean {
    if (route == null) return true
    if (isSplitDetailRoute(route)) return false
    return route == Screen.Home.route ||
        route == Screen.Songs.route ||
        route == Screen.Playlists.route ||
        route == Screen.Folders.route ||
        route == Screen.Albums.route ||
        route == Screen.Artists.route ||
        route == Screen.Genres.route ||
        route == Screen.Queue.route ||
        route == Screen.Library.route ||
        route == Screen.Settings.route
}

/** Fraction of screen width used by the left pane on Split Detail screens. */
const val DETAIL_SPLIT_LEFT_FRACTION = 0.42f

/** Vertical offset below status bar for the top 50/50 bar in landscape/tablet layouts. */
val ADAPTIVE_TOP_BAR_TOP_OFFSET = 8.dp

/** Standard height matching MiniPlayerHeight for the top 50/50 header row. */
val ADAPTIVE_TOP_BAR_HEIGHT = 64.dp
