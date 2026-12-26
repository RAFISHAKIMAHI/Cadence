package com.lostf1sh.pixelplayeross.presentation.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen

/**
 * Reads the live window dimensions in dp directly from Compose's [LocalWindowInfo] container
 * size (updated immediately on every layout / rotation / resize pass), falling back to
 * [LocalConfiguration] only before the first layout pass.
 *
 * Avoids stale `WindowMetricsCalculator` / `currentWindowAdaptiveInfo()` values when an Activity
 * handles `orientation|screenSize` config changes without recreating.
 */
@Composable
fun rememberLiveWindowDimensionsDp(): Pair<Float, Float> {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val containerSize = LocalWindowInfo.current.containerSize
    val widthDp = if (containerSize.width > 0) {
        containerSize.width / density.density
    } else {
        configuration.screenWidthDp.toFloat()
    }
    val heightDp = if (containerSize.height > 0) {
        containerSize.height / density.density
    } else {
        configuration.screenHeightDp.toFloat()
    }
    return widthDp to heightDp
}

/**
 * True on tablets / unfolded foldables (live width >= 600dp) and smartphones in landscape
 * orientation (live width > height and width >= 480dp).
 * Portrait phones always return false so mobile portrait UI engages reliably on every rotation.
 */
@Composable
fun rememberIsWideAdaptiveLayout(): Boolean {
    val (widthDp, heightDp) = rememberLiveWindowDimensionsDp()
    val isTabletOrUnfolded = widthDp >= 600f
    val isLandscapePhone = widthDp > heightDp && widthDp >= 480f
    return isTabletOrUnfolded || isLandscapePhone
}

/**
 * True on compact-height landscape phones (wider than tall and shorter than 520dp), as opposed
 * to tablets or portrait screens.
 */
@Composable
fun rememberIsCompactHeightLandscape(): Boolean {
    val (widthDp, heightDp) = rememberLiveWindowDimensionsDp()
    return widthDp > heightDp && heightDp < 520f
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
