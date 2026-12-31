package com.lostf1sh.pixelplayeross.presentation.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TabletSidePanelWidthTest {

    @Test
    fun `auto width sizes landscape tablet side panel close to phone proportion`() {
        val width = computeTabletSidePanelWidthDp(
            containerWidthDp = 1280f,
            panelHeightDp = 740f,
            autoWidth = true,
            manualWidthPercent = 34,
            isRetracted = false
        )

        assertEquals(370f, width, 0.5f)
        assertTrue(width in 360f..380f)
    }

    @Test
    fun `auto width caps portrait tablet side panel at 48 percent`() {
        val width = computeTabletSidePanelWidthDp(
            containerWidthDp = 800f,
            panelHeightDp = 1220f,
            autoWidth = true,
            manualWidthPercent = 34,
            isRetracted = false
        )

        assertEquals(384f, width, 0.5f)
        assertTrue(width <= 800f * 0.48f + 0.01f)
    }

    @Test
    fun `retracted width narrows panel inside comfortable controls range`() {
        val unretracted = computeTabletSidePanelWidthDp(
            containerWidthDp = 1280f,
            panelHeightDp = 740f,
            autoWidth = true,
            manualWidthPercent = 34,
            isRetracted = false
        )
        val retracted = computeTabletSidePanelWidthDp(
            containerWidthDp = 1280f,
            panelHeightDp = 740f,
            autoWidth = true,
            manualWidthPercent = 34,
            isRetracted = true
        )

        assertTrue(retracted < unretracted)
        assertTrue(retracted in 268f..332f)
    }

    @Test
    fun `manual width overrides auto width when disabled`() {
        val width = computeTabletSidePanelWidthDp(
            containerWidthDp = 1280f,
            panelHeightDp = 740f,
            autoWidth = false,
            manualWidthPercent = 40,
            isRetracted = false
        )

        assertEquals(512f, width, 0.5f)
    }

    @Test
    fun `narrow split screen dimensions never crash coerceIn`() {
        val autoWidth = computeTabletSidePanelWidthDp(
            containerWidthDp = 560f,
            panelHeightDp = 740f,
            autoWidth = true,
            manualWidthPercent = 34,
            isRetracted = false
        )
        val retractedWidth = computeTabletSidePanelWidthDp(
            containerWidthDp = 560f,
            panelHeightDp = 740f,
            autoWidth = true,
            manualWidthPercent = 34,
            isRetracted = true
        )
        val manualWidth = computeTabletSidePanelWidthDp(
            containerWidthDp = 560f,
            panelHeightDp = 740f,
            autoWidth = false,
            manualWidthPercent = 40,
            isRetracted = false
        )

        assertTrue(autoWidth in 268f..268.8f)
        assertTrue(retractedWidth <= autoWidth)
        assertTrue(manualWidth in 268f..268.8f)
    }

    @Test
    fun `drag bounds on landscape tablet allow comfortable resizing while preserving content pane`() {
        val bounds = computeTabletSidePanelDragBoundsDp(
            containerWidthDp = 1280f,
            sidebarWidthDp = 80f,
            pushesContent = true
        )

        assertEquals(272f, bounds.minWidthDp, 0.01f)
        assertEquals(560f, bounds.maxWidthDp, 0.01f)
    }

    @Test
    fun `drag bounds on portrait tablet push mode clamp to preserve 320dp content`() {
        val bounds = computeTabletSidePanelDragBoundsDp(
            containerWidthDp = 800f,
            sidebarWidthDp = 80f,
            pushesContent = true
        )

        assertEquals(272f, bounds.minWidthDp, 0.01f)
        assertEquals(370f, bounds.maxWidthDp, 0.01f)
        assertTrue(bounds.maxWidthDp >= bounds.minWidthDp)
    }

    @Test
    fun `drag bounds in narrow split screen never invert min and max`() {
        val bounds = computeTabletSidePanelDragBoundsDp(
            containerWidthDp = 620f,
            sidebarWidthDp = 80f,
            pushesContent = true
        )

        assertEquals(272f, bounds.minWidthDp, 0.01f)
        assertEquals(272f, bounds.maxWidthDp, 0.01f)
    }

    @Test
    fun `drag bounds in overlay mode cap at 520dp or container minus margins`() {
        val compact = computeTabletSidePanelDragBoundsDp(
            containerWidthDp = 480f,
            sidebarWidthDp = 64f,
            pushesContent = false
        )
        val medium = computeTabletSidePanelDragBoundsDp(
            containerWidthDp = 720f,
            sidebarWidthDp = 80f,
            pushesContent = false
        )

        assertEquals(456f, compact.maxWidthDp, 0.01f)
        assertEquals(520f, medium.maxWidthDp, 0.01f)
    }

    @Test
    fun `mini player dead center aligns symmetrically on landscape tablet`() {
        val collapsedLeft = computeTabletMiniPlayerLeftDp(
            containerWidthDp = 1280f,
            sidebarOccupiedWidthDp = 80f,
            miniWidthDp = 430f,
            centerOnScreen = true
        )
        val expandedLeft = computeTabletMiniPlayerLeftDp(
            containerWidthDp = 1280f,
            sidebarOccupiedWidthDp = 220f,
            miniWidthDp = 430f,
            centerOnScreen = true
        )

        assertEquals(425f, collapsedLeft, 0.01f)
        assertEquals(425f, expandedLeft, 0.01f)
    }

    @Test
    fun `mini player dead center clamps past expanded sidebar on portrait tablet`() {
        val collapsedLeft = computeTabletMiniPlayerLeftDp(
            containerWidthDp = 800f,
            sidebarOccupiedWidthDp = 80f,
            miniWidthDp = 430f,
            centerOnScreen = true
        )
        val expandedLeft = computeTabletMiniPlayerLeftDp(
            containerWidthDp = 800f,
            sidebarOccupiedWidthDp = 220f,
            miniWidthDp = 430f,
            centerOnScreen = true
        )

        assertEquals(185f, collapsedLeft, 0.01f)
        assertEquals(228f, expandedLeft, 0.01f)
        assertTrue(expandedLeft >= 228f)
    }

    @Test
    fun `mini player content centering shifts right of sidebar when screen center disabled`() {
        val left = computeTabletMiniPlayerLeftDp(
            containerWidthDp = 1280f,
            sidebarOccupiedWidthDp = 80f,
            miniWidthDp = 430f,
            centerOnScreen = false
        )

        assertEquals(465f, left, 0.01f)
    }

    @Test
    fun `split detail routes dock mini player inside left pane on tablet portrait and landscape`() {
        val portraitBounds = computeTabletMiniPlayerBoundsDp(
            containerWidthDp = 800f,
            sidebarOccupiedWidthDp = 0f,
            centerOnScreen = true,
            isSplitDetail = true
        )
        val landscapeBounds = computeTabletMiniPlayerBoundsDp(
            containerWidthDp = 1280f,
            sidebarOccupiedWidthDp = 80f,
            centerOnScreen = true,
            isSplitDetail = true
        )

        assertEquals(12f, portraitBounds.leftDp, 0.01f)
        assertTrue(portraitBounds.leftDp + portraitBounds.widthDp <= 800f * 0.42f + 0.01f)

        assertEquals(92f, landscapeBounds.leftDp, 0.01f)
        assertTrue(landscapeBounds.leftDp + landscapeBounds.widthDp <= 80f + 1200f * 0.42f + 0.01f)
    }
}
