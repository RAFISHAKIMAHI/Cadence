package com.lostf1sh.pixelplayeross.data.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeSectionConfigTest {

    @Test
    fun `sanitizeOrder preserves user order and appends any missing sections`() {
        val raw = listOf(HomeSectionId.RECENT_ARTISTS, HomeSectionId.QUICK_ACTIONS, HomeSectionId.RECENT_ARTISTS)
        val sanitized = HomeSectionId.sanitizeOrder(raw)

        assertEquals(HomeSectionId.entries.size, sanitized.size)
        assertEquals(HomeSectionId.RECENT_ARTISTS, sanitized[0])
        assertEquals(HomeSectionId.QUICK_ACTIONS, sanitized[1])
        assertTrue(sanitized.containsAll(HomeSectionId.entries))
    }

    @Test
    fun `serialize and parse round-trip preserves order and hidden sections`() {
        val customOrder = HomeSectionId.DEFAULT_ORDER.reversed()
        val hidden = setOf(HomeSectionId.LISTENING_STATS, HomeSectionId.RECENT_ARTISTS)

        val parsedOrder = HomeSectionId.parseOrder(HomeSectionId.serializeOrder(customOrder))
        val parsedHidden = HomeSectionId.parseHidden(HomeSectionId.serializeHidden(hidden))

        assertEquals(customOrder, parsedOrder)
        assertEquals(hidden, parsedHidden)

        val config = HomeLayoutConfig(orderedSections = parsedOrder, hiddenSections = parsedHidden)
        assertFalse(config.isVisible(HomeSectionId.LISTENING_STATS))
        assertFalse(config.visibleSections.contains(HomeSectionId.RECENT_ARTISTS))
        assertTrue(config.visibleSections.contains(HomeSectionId.QUICK_ACTIONS))
    }

    @Test
    fun `default layout v5 swaps recently played and recently added and sets mornye stage defaults`() {
        val defaults = HomeLayoutConfig()

        assertEquals(
            listOf(
                HomeSectionId.QUICK_ACTIONS,
                HomeSectionId.FEATURED_MIXES,
                HomeSectionId.RECENTLY_ADDED,
                HomeSectionId.TOP_ALBUMS,
                HomeSectionId.RECENT_ARTISTS,
                HomeSectionId.RECENTLY_PLAYED_SONGS,
                HomeSectionId.TOP_TRACKS,
                HomeSectionId.RECENTLY_PLAYED_ALBUMS,
                HomeSectionId.FAVORITES,
                HomeSectionId.LISTENING_STATS,
                HomeSectionId.ON_REPEAT,
                HomeSectionId.TOP_ARTISTS
            ),
            HomeSectionId.DEFAULT_ORDER
        )
        assertEquals(HomeSectionId.entries.size, HomeSectionId.DEFAULT_ORDER.size)
        assertTrue(HomeSectionId.DEFAULT_ORDER.containsAll(HomeSectionId.entries))
        assertEquals(
            setOf(HomeSectionId.ON_REPEAT, HomeSectionId.TOP_ARTISTS),
            HomeSectionId.DEFAULT_HIDDEN
        )

        assertTrue(defaults.isVisible(HomeSectionId.QUICK_ACTIONS))
        assertTrue(defaults.isVisible(HomeSectionId.FEATURED_MIXES))
        assertTrue(defaults.isVisible(HomeSectionId.RECENTLY_PLAYED_SONGS))
        assertTrue(defaults.isVisible(HomeSectionId.TOP_ALBUMS))
        assertTrue(defaults.isVisible(HomeSectionId.RECENT_ARTISTS))
        assertTrue(defaults.isVisible(HomeSectionId.RECENTLY_ADDED))
        assertTrue(defaults.isVisible(HomeSectionId.TOP_TRACKS))
        assertTrue(defaults.isVisible(HomeSectionId.RECENTLY_PLAYED_ALBUMS))
        assertTrue(defaults.isVisible(HomeSectionId.FAVORITES))
        assertTrue(defaults.isVisible(HomeSectionId.LISTENING_STATS))

        assertFalse(defaults.isVisible(HomeSectionId.ON_REPEAT))
        assertFalse(defaults.isVisible(HomeSectionId.TOP_ARTISTS))

        assertTrue(defaults.mornyeTopAlbums)
        assertFalse(defaults.mornyeFeaturedMixes)
        assertFalse(defaults.mornyeFavorites)
    }
}
