package com.lostf1sh.pixelplayeross.data.preferences

import com.lostf1sh.pixelplayeross.data.model.AppTabId

object LaunchTab {
    const val HOME = "Home"
    const val SONGS = "Songs"
    const val PLAYLISTS = "Playlists"
    const val FOLDERS = "Folders"
    const val ALBUMS = "Albums"
    const val ARTISTS = "Artists"
    const val GENRES = "Genres"
    const val QUEUE = "Queue"

    // Legacy values kept only for migrating preferences stored before Cadence split the Library tab.
    const val SEARCH = "Search"
    const val LIBRARY = "Library"

    /** Maps any stored launch-tab value (including legacy Search/Library) to a real [AppTabId]. */
    fun toAppTabId(value: String?): AppTabId = when (value) {
        SONGS, LIBRARY -> AppTabId.SONGS
        PLAYLISTS -> AppTabId.PLAYLISTS
        FOLDERS -> AppTabId.FOLDERS
        ALBUMS -> AppTabId.ALBUMS
        ARTISTS -> AppTabId.ARTISTS
        GENRES -> AppTabId.GENRES
        QUEUE -> AppTabId.QUEUE
        else -> AppTabId.fromStorageKey(value) ?: AppTabId.HOME
    }

    /** Canonical storage string used by Settings -> Appearance -> Default Tab. */
    fun normalize(value: String?): String = when (toAppTabId(value)) {
        AppTabId.HOME -> HOME
        AppTabId.SONGS -> SONGS
        AppTabId.PLAYLISTS -> PLAYLISTS
        AppTabId.FOLDERS -> FOLDERS
        AppTabId.ALBUMS -> ALBUMS
        AppTabId.ARTISTS -> ARTISTS
        AppTabId.GENRES -> GENRES
        AppTabId.QUEUE -> QUEUE
    }
}