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
}
