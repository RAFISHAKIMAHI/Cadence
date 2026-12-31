package com.lostf1sh.pixelplayeross.presentation.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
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
 * Live browsing content-pane dimensions in dp (excluding the docked navigation sidebar and
 * pushed right-side player panel on redesigned tablet layouts). Passed as a [State] holder so
 * consumers using `derivedStateOf` only recompose when a breakpoint or column count changes.
 */
val LocalContentPaneDimensionsState = compositionLocalOf<State<Pair<Float, Float>>?> { null }

/**
 * True when the redesigned tablet right-side player panel is actively open in push mode,
 * signaling horizontal carousels/shelves to show a subtle right-edge shadow before the gutter.
 */
val LocalIsTabletSidePanelOpen = compositionLocalOf { false }

/**
 * Developer-configurable visibility of subtle horizontal edge light shadows on Home shelves.
 * [leftEnabled] is off by default; [rightEnabled] is on by default (only shown when the
 * tablet side player is expanded).
 */
data class TabletHomeEdgeShadows(
    val leftEnabled: Boolean = false,
    val rightEnabled: Boolean = true
)

val LocalTabletHomeEdgeShadows = compositionLocalOf { TabletHomeEdgeShadows() }

/**
 * True when the redesigned split tablet interface is active for the current window.
 * When false, the original interface runs unchanged.
 */
val LocalUseRedesignedTabletInterface = compositionLocalOf { false }

/**
 * True on tablets / unfolded foldables in either orientation (smallest dimension >= 600dp)
 * or wide non-compact windows (width >= 760dp and height >= 520dp).
 */
@Composable
fun rememberIsTabletRedesignedEligible(): Boolean {
    val (widthDp, heightDp) = rememberLiveWindowDimensionsDp()
    return minOf(widthDp, heightDp) >= 600f || (widthDp >= 760f && heightDp >= 520f)
}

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
 * Returns the live browsing content-pane width in dp, falling back to the window width when
 * rendered outside [MainActivity]'s redesigned tablet content host.
 */
@Composable
fun rememberContentPaneWidthDp(): Float {
    val paneState = LocalContentPaneDimensionsState.current
    if (paneState != null) {
        val paneWidth = remember(paneState) {
            derivedStateOf { paneState.value.first }
        }.value
        if (paneWidth > 0f) return paneWidth
    }
    return rememberLiveWindowDimensionsDp().first
}

/**
 * True when the actual available browsing content pane is at least [minWidthDp] wide.
 * Uses `derivedStateOf` so live side-panel drag frames only recompose on breakpoint crossings.
 */
@Composable
fun rememberIsContentPaneWide(minWidthDp: Float = 600f): Boolean {
    val paneState = LocalContentPaneDimensionsState.current
    if (paneState != null) {
        return remember(paneState, minWidthDp) {
            derivedStateOf { paneState.value.first >= minWidthDp }
        }.value
    }
    return rememberLiveWindowDimensionsDp().first >= minWidthDp
}

/**
 * Computes responsive song grid column count for the available browsing pane width.
 * Drops cleanly to 1 column (list view) below 540dp so song rows never squish.
 */
fun computeResponsiveSongColumns(contentWidthDp: Float, preferredMaxColumns: Int): Int {
    if (contentWidthDp < 540f) return 1
    val maxFitting = ((contentWidthDp - 16f) / 264f).toInt().coerceAtLeast(1)
    return preferredMaxColumns.coerceIn(1, 6).coerceAtMost(maxFitting)
}

/**
 * Computes responsive album grid column count for the available browsing pane width.
 */
fun computeResponsiveAlbumColumns(contentWidthDp: Float): Int = when {
    contentWidthDp < 520f -> 2
    contentWidthDp < 760f -> 3
    contentWidthDp < 1040f -> 4
    else -> 5
}

/**
 * Computes responsive genre grid/list column count for the available browsing pane width.
 */
fun computeResponsiveGenreColumns(contentWidthDp: Float, isGridView: Boolean): Int =
    if (isGridView) {
        when {
            contentWidthDp < 520f -> 2
            contentWidthDp < 780f -> 3
            else -> 4
        }
    } else {
        if (contentWidthDp < 580f) 1 else 2
    }

/**
 * Computes responsive folder explorer column count for the available browsing pane width.
 */
fun computeResponsiveFolderExplorerColumns(contentWidthDp: Float): Int =
    ((contentWidthDp - 24f) / 148f).toInt().coerceIn(2, 6)

@Composable
fun rememberResponsiveSongColumns(preferredMaxColumns: Int): Int {
    val paneState = LocalContentPaneDimensionsState.current
    return if (paneState != null) {
        remember(paneState, preferredMaxColumns) {
            derivedStateOf { computeResponsiveSongColumns(paneState.value.first, preferredMaxColumns) }
        }.value
    } else {
        val width = rememberLiveWindowDimensionsDp().first
        remember(width, preferredMaxColumns) {
            computeResponsiveSongColumns(width, preferredMaxColumns)
        }
    }
}

@Composable
fun rememberResponsiveAlbumColumns(): Int {
    val paneState = LocalContentPaneDimensionsState.current
    return if (paneState != null) {
        remember(paneState) {
            derivedStateOf { computeResponsiveAlbumColumns(paneState.value.first) }
        }.value
    } else {
        val width = rememberLiveWindowDimensionsDp().first
        remember(width) { computeResponsiveAlbumColumns(width) }
    }
}

@Composable
fun rememberResponsiveGenreColumns(isGridView: Boolean): Int {
    val paneState = LocalContentPaneDimensionsState.current
    return if (paneState != null) {
        remember(paneState, isGridView) {
            derivedStateOf { computeResponsiveGenreColumns(paneState.value.first, isGridView) }
        }.value
    } else {
        val width = rememberLiveWindowDimensionsDp().first
        remember(width, isGridView) { computeResponsiveGenreColumns(width, isGridView) }
    }
}

@Composable
fun rememberResponsiveFolderExplorerColumns(): Int {
    val paneState = LocalContentPaneDimensionsState.current
    return if (paneState != null) {
        remember(paneState) {
            derivedStateOf { computeResponsiveFolderExplorerColumns(paneState.value.first) }
        }.value
    } else {
        val width = rememberLiveWindowDimensionsDp().first
        remember(width) { computeResponsiveFolderExplorerColumns(width) }
    }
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
 * Detail routes using the two-pane split layout on landscape phones and tablets:
 * left pane holds banner, title, actions, and docked mini-player; right pane scrolls the track list.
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
