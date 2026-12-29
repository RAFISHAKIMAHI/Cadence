package com.lostf1sh.pixelplayeross.presentation.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen

/**
 * Live root container dimensions in dp provided directly by [MainActivity]'s root
 * `BoxWithConstraints` layout pass so orientation and window-size changes never lag behind
 * or get stuck on a previous orientation when `configChanges` handles rotation without recreate.
 */
val LocalWindowDimensionsDp = compositionLocalOf<Pair<Float, Float>?> { null }

/**
 * Reads the live window dimensions in dp from [LocalWindowDimensionsDp] (updated directly on
 * every root layout / rotation / resize pass), falling back to [LocalConfiguration] when rendered
 * outside the main activity host (e.g. dialogs or previews).
 */
@Composable
fun rememberLiveWindowDimensionsDp(): Pair<Float, Float> {
    LocalWindowDimensionsDp.current?.let { (w, h) ->
        if (w > 0f && h > 0f) return w to h
    }
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp.toFloat() to configuration.screenHeightDp.toFloat()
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
 * True on tablets / unfolded foldables in either orientation (smallest screen dimension >= 600dp).
 * False on smartphones in both portrait and landscape.
 */
@Composable
fun rememberIsTabletLayout(): Boolean {
    val (widthDp, heightDp) = rememberLiveWindowDimensionsDp()
    return minOf(widthDp, heightDp) >= 600f
}

/**
 * True on tablets / unfolded foldables held in portrait orientation (live width >= 600dp and
 * height >= width). Uses top-right 3-bar menu button + bottom-left mini-player + bottom-right
 * tab dock side-by-side (no side rail).
 */
@Composable
fun rememberIsTabletPortrait(): Boolean {
    val (widthDp, heightDp) = rememberLiveWindowDimensionsDp()
    return widthDp >= 600f && heightDp >= widthDp
}

/**
 * True when the left navigation rail is active (landscape phones and landscape tablets).
 * False for portrait phones and portrait tablets where the bottom dock is shown.
 */
@Composable
fun rememberUseNavigationRail(): Boolean =
    rememberIsWideAdaptiveLayout() && !rememberIsTabletPortrait()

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
        route == Screen.RecentlyPlayed.route ||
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
