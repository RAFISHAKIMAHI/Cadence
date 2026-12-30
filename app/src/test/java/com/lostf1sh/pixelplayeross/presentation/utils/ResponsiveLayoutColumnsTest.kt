package com.lostf1sh.pixelplayeross.presentation.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ResponsiveLayoutColumnsTest {

    @Test
    fun `song columns drop to 1 on portrait phone and narrow tablet pane`() {
        assertEquals(1, computeResponsiveSongColumns(contentWidthDp = 390f, preferredMaxColumns = 3))
        assertEquals(1, computeResponsiveSongColumns(contentWidthDp = 406f, preferredMaxColumns = 3))
        assertEquals(1, computeResponsiveSongColumns(contentWidthDp = 539f, preferredMaxColumns = 4))
    }

    @Test
    fun `song columns scale with wide tablet pane and respect preferredMaxColumns`() {
        assertEquals(2, computeResponsiveSongColumns(contentWidthDp = 600f, preferredMaxColumns = 3))
        assertEquals(2, computeResponsiveSongColumns(contentWidthDp = 780f, preferredMaxColumns = 3))
        assertEquals(3, computeResponsiveSongColumns(contentWidthDp = 840f, preferredMaxColumns = 3))
        assertEquals(3, computeResponsiveSongColumns(contentWidthDp = 1200f, preferredMaxColumns = 3))
        assertEquals(4, computeResponsiveSongColumns(contentWidthDp = 1200f, preferredMaxColumns = 4))
    }

    @Test
    fun `album columns follow content pane width breakpoints`() {
        assertEquals(2, computeResponsiveAlbumColumns(contentWidthDp = 400f))
        assertEquals(2, computeResponsiveAlbumColumns(contentWidthDp = 519f))
        assertEquals(3, computeResponsiveAlbumColumns(contentWidthDp = 520f))
        assertEquals(3, computeResponsiveAlbumColumns(contentWidthDp = 759f))
        assertEquals(4, computeResponsiveAlbumColumns(contentWidthDp = 760f))
        assertEquals(4, computeResponsiveAlbumColumns(contentWidthDp = 1039f))
        assertEquals(5, computeResponsiveAlbumColumns(contentWidthDp = 1040f))
    }

    @Test
    fun `genre columns handle grid and list modes across pane widths`() {
        assertEquals(2, computeResponsiveGenreColumns(contentWidthDp = 420f, isGridView = true))
        assertEquals(3, computeResponsiveGenreColumns(contentWidthDp = 640f, isGridView = true))
        assertEquals(4, computeResponsiveGenreColumns(contentWidthDp = 900f, isGridView = true))

        assertEquals(1, computeResponsiveGenreColumns(contentWidthDp = 420f, isGridView = false))
        assertEquals(1, computeResponsiveGenreColumns(contentWidthDp = 579f, isGridView = false))
        assertEquals(2, computeResponsiveGenreColumns(contentWidthDp = 580f, isGridView = false))
    }

    @Test
    fun `folder explorer columns clamp cleanly between 2 and 6`() {
        assertEquals(2, computeResponsiveFolderExplorerColumns(contentWidthDp = 280f))
        assertEquals(3, computeResponsiveFolderExplorerColumns(contentWidthDp = 560f))
        assertEquals(5, computeResponsiveFolderExplorerColumns(contentWidthDp = 800f))
        assertEquals(6, computeResponsiveFolderExplorerColumns(contentWidthDp = 1280f))
    }
}
