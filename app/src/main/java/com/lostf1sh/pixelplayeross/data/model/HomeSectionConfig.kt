package com.lostf1sh.pixelplayeross.data.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.lostf1sh.pixelplayeross.R

/**
 * Individual sections rendered on the Cadence Home screen.
 * Users can toggle visibility and reorder all sections in Settings -> Appearance -> Home screen.
 */
enum class HomeSectionId(
    val storageKey: String,
    @StringRes val titleRes: Int
) {
    QUICK_ACTIONS("quick_actions", R.string.home_custom_section_quick_actions),
    FEATURED_MIXES("featured_mixes", R.string.home_custom_section_featured_mixes),
    RECENTLY_PLAYED_SONGS("recently_played_songs", R.string.home_custom_section_recently_played_songs),
    RECENTLY_ADDED("recently_added", R.string.home_custom_section_recently_added),
    RECENTLY_PLAYED_ALBUMS("recently_played_albums", R.string.home_custom_section_recent_albums),
    RECENT_ARTISTS("recent_artists", R.string.home_custom_section_recent_artists),
    LISTENING_STATS("listening_stats", R.string.home_custom_section_listening_stats),
    ON_REPEAT("on_repeat", R.string.home_custom_section_on_repeat),
    TOP_TRACKS("top_tracks", R.string.home_custom_section_top_tracks),
    TOP_ALBUMS("top_albums", R.string.home_custom_section_top_albums),
    TOP_ARTISTS("top_artists", R.string.home_custom_section_top_artists),
    FAVORITES("favorites", R.string.home_custom_section_favorites);

    companion object {
        val DEFAULT_ORDER: List<HomeSectionId> = listOf(
            QUICK_ACTIONS,
            FEATURED_MIXES,
            RECENTLY_ADDED,
            TOP_ALBUMS,
            RECENT_ARTISTS,
            RECENTLY_PLAYED_SONGS,
            TOP_TRACKS,
            RECENTLY_PLAYED_ALBUMS,
            FAVORITES,
            LISTENING_STATS,
            ON_REPEAT,
            TOP_ARTISTS
        )

        val NEW_OTO_SECTIONS_V2: Set<HomeSectionId> = setOf(
            ON_REPEAT,
            TOP_TRACKS,
            TOP_ALBUMS,
            TOP_ARTISTS,
            FAVORITES
        )

        val DEFAULT_HIDDEN: Set<HomeSectionId> = setOf(
            ON_REPEAT,
            TOP_ARTISTS
        )

        fun fromStorageKey(key: String?): HomeSectionId? =
            entries.firstOrNull { it.storageKey == key }

        fun sanitizeOrder(raw: List<HomeSectionId>): List<HomeSectionId> {
            val seen = LinkedHashSet<HomeSectionId>(entries.size)
            raw.forEach { seen.add(it) }
            DEFAULT_ORDER.forEach { seen.add(it) }
            return seen.toList()
        }

        fun parseOrder(raw: String?): List<HomeSectionId> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(',').mapNotNull { fromStorageKey(it.trim()) }
            return sanitizeOrder(parsed)
        }

        fun serializeOrder(order: List<HomeSectionId>): String =
            sanitizeOrder(order).joinToString(",") { it.storageKey }

        fun parseHidden(raw: String?): Set<HomeSectionId> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(',').mapNotNull { fromStorageKey(it.trim()) }.toSet()
        }

        fun serializeHidden(hidden: Set<HomeSectionId>): String =
            hidden.joinToString(",") { it.storageKey }
    }
}

enum class HomeRecentlyAddedSort(
    val storageKey: String,
    @StringRes val labelRes: Int
) {
    NEWEST_FIRST("newest_first", R.string.home_custom_sort_newest),
    OLDEST_FIRST("oldest_first", R.string.home_custom_sort_oldest),
    TITLE_ASC("title_asc", R.string.home_custom_sort_title);

    companion object {
        fun fromStorageKey(key: String?): HomeRecentlyAddedSort =
            entries.firstOrNull { it.storageKey == key } ?: NEWEST_FIRST
    }
}

enum class HomeAlbumsSort(
    val storageKey: String,
    @StringRes val labelRes: Int
) {
    RECENTLY_PLAYED("recently_played", R.string.home_custom_sort_recent),
    NAME_ASC("name_asc", R.string.home_custom_sort_name),
    MOST_SONGS("most_songs", R.string.home_custom_sort_most_songs);

    companion object {
        fun fromStorageKey(key: String?): HomeAlbumsSort =
            entries.firstOrNull { it.storageKey == key } ?: RECENTLY_PLAYED
    }
}

@Immutable
data class HomeLayoutConfig(
    val orderedSections: List<HomeSectionId> = HomeSectionId.DEFAULT_ORDER,
    val hiddenSections: Set<HomeSectionId> = HomeSectionId.DEFAULT_HIDDEN,
    val recentlyAddedSort: HomeRecentlyAddedSort = HomeRecentlyAddedSort.NEWEST_FIRST,
    val recentlyAddedLimit: Int = DEFAULT_RECENTLY_ADDED_LIMIT,
    val recentAlbumsSort: HomeAlbumsSort = HomeAlbumsSort.RECENTLY_PLAYED,
    val recentAlbumsLimit: Int = DEFAULT_RECENT_ALBUMS_LIMIT,
    val mornyeTopAlbums: Boolean = true,
    val mornyeFeaturedMixes: Boolean = false,
    val mornyeFavorites: Boolean = false
) {
    val visibleSections: List<HomeSectionId>
        get() = HomeSectionId.sanitizeOrder(orderedSections).filterNot { it in hiddenSections }

    fun isVisible(section: HomeSectionId): Boolean = section !in hiddenSections

    companion object {
        const val DEFAULT_RECENTLY_ADDED_LIMIT = 12
        const val DEFAULT_RECENT_ALBUMS_LIMIT = 10
        val RECENTLY_ADDED_LIMIT_OPTIONS = listOf(6, 12, 18, 24)
        val RECENT_ALBUMS_LIMIT_OPTIONS = listOf(6, 10, 16)
    }
}
