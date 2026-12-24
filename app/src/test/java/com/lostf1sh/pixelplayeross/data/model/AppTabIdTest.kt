package com.lostf1sh.pixelplayeross.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppTabIdTest {

    @Test
    fun `default pinned tabs are Home Songs Playlists Folders`() {
        assertEquals(
            listOf(AppTabId.HOME, AppTabId.SONGS, AppTabId.PLAYLISTS, AppTabId.FOLDERS),
            AppTabId.DEFAULT_PINNED
        )
    }

    @Test
    fun `unpinned tabs return the remaining tabs for the side drawer`() {
        val unpinned = AppTabId.resolveUnpinnedTabs(AppTabId.DEFAULT_PINNED)
        assertEquals(
            listOf(AppTabId.ALBUMS, AppTabId.ARTISTS, AppTabId.GENRES, AppTabId.QUEUE),
            unpinned
        )
    }

    @Test
    fun `sanitizePinnedKeys enforces max 6 tabs and deduplicates`() {
        val allKeys = AppTabId.entries.map { it.storageKey } + AppTabId.HOME.storageKey
        val sanitized = AppTabId.sanitizePinnedKeys(allKeys)
        assertEquals(AppTabId.MAX_PINNED, sanitized.size)
        assertEquals(sanitized.distinct(), sanitized)
    }

    @Test
    fun `sanitizePinnedKeys falls back to default when fewer than min pinned`() {
        val sanitized = AppTabId.sanitizePinnedKeys(listOf(AppTabId.HOME.storageKey))
        assertEquals(AppTabId.DEFAULT_PINNED.map { it.storageKey }, sanitized)
    }
}
