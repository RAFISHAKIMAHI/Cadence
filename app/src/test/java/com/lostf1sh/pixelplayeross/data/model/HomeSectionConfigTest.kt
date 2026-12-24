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
}
