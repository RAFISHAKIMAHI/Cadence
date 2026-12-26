package com.lostf1sh.pixelplayeross.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.lostf1sh.pixelplayeross.R
import com.lostf1sh.pixelplayeross.presentation.navigation.Screen

/**
 * Top-level navigation tabs for Cadence.
 * Up to [MAX_PINNED] tabs can be pinned to the bottom navigation bar (default [DEFAULT_PINNED]);
 * every unpinned tab automatically appears in the side navigation drawer.
 */
enum class AppTabId(
    val storageKey: String,
    val route: String,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    @DrawableRes val selectedIconRes: Int
) {
    HOME(
        storageKey = "HOME",
        route = Screen.Home.route,
        labelRes = R.string.tab_home,
        iconRes = R.drawable.rounded_home_24,
        selectedIconRes = R.drawable.home_24_rounded_filled
    ),
    SONGS(
        storageKey = "SONGS",
        route = Screen.Songs.route,
        labelRes = R.string.library_tab_songs,
        iconRes = R.drawable.rounded_music_note_24,
        selectedIconRes = R.drawable.rounded_music_note_24
    ),
    PLAYLISTS(
        storageKey = "PLAYLISTS",
        route = Screen.Playlists.route,
        labelRes = R.string.library_tab_playlists,
        iconRes = R.drawable.rounded_playlist_beamed_24,
        selectedIconRes = R.drawable.rounded_playlist_beamed_24
    ),
    FOLDERS(
        storageKey = "FOLDERS",
        route = Screen.Folders.route,
        labelRes = R.string.library_tab_folders,
        iconRes = R.drawable.rounded_folder_24,
        selectedIconRes = R.drawable.rounded_folder_24
    ),
    ALBUMS(
        storageKey = "ALBUMS",
        route = Screen.Albums.route,
        labelRes = R.string.library_tab_albums,
        iconRes = R.drawable.rounded_album_24,
        selectedIconRes = R.drawable.rounded_album_24
    ),
    ARTISTS(
        storageKey = "ARTISTS",
        route = Screen.Artists.route,
        labelRes = R.string.library_tab_artists,
        iconRes = R.drawable.rounded_artist_24,
        selectedIconRes = R.drawable.rounded_artist_24
    ),
    GENRES(
        storageKey = "GENRES",
        route = Screen.Genres.route,
        labelRes = R.string.library_tab_genres,
        iconRes = R.drawable.rounded_category_24,
        selectedIconRes = R.drawable.rounded_category_24
    ),
    QUEUE(
        storageKey = "QUEUE",
        route = Screen.Queue.route,
        labelRes = R.string.tab_queue,
        iconRes = R.drawable.rounded_playlist_play_24,
        selectedIconRes = R.drawable.rounded_playlist_play_24
    );

    @DrawableRes
    fun resolveIconRes(useClassicPlaylistIcon: Boolean): Int =
        if (this == PLAYLISTS && useClassicPlaylistIcon) {
            R.drawable.rounded_queue_music_24
        } else {
            iconRes
        }

    @DrawableRes
    fun resolveSelectedIconRes(useClassicPlaylistIcon: Boolean): Int =
        if (this == PLAYLISTS && useClassicPlaylistIcon) {
            R.drawable.rounded_queue_music_24
        } else {
            selectedIconRes
        }

    companion object {
        const val MIN_PINNED = 2
        const val MAX_PINNED = 6

        val DEFAULT_PINNED: List<AppTabId> = listOf(HOME, SONGS, PLAYLISTS, FOLDERS)

        fun fromStorageKey(key: String?): AppTabId? =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) }

        fun fromRoute(route: String?): AppTabId? =
            entries.firstOrNull { it.route == route }

        fun sanitizePinnedKeys(keys: List<String>): List<String> {
            val valid = keys.mapNotNull(::fromStorageKey).distinct().take(MAX_PINNED)
            return if (valid.size >= MIN_PINNED) {
                valid.map { it.storageKey }
            } else {
                DEFAULT_PINNED.map { it.storageKey }
            }
        }

        fun resolvePinnedTabs(keys: List<String>): List<AppTabId> =
            sanitizePinnedKeys(keys).mapNotNull(::fromStorageKey)

        fun resolveUnpinnedTabs(pinned: List<AppTabId>): List<AppTabId> {
            val pinnedSet = pinned.toSet()
            return entries.filterNot { it in pinnedSet }
        }
    }
}
