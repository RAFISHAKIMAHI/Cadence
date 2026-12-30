package com.lostf1sh.pixelplayeross.presentation.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeCardsGeometryTest {

    @Test
    fun `top album banner stays wide landscape across phone and tablet widths`() {
        val widths = listOf(360f, 390f, 412f, 720f, 800f, 1160f)
        widths.forEach { available ->
            val cardWidth = computeTopAlbumBannerWidthDp(available)
            val aspectRatio = cardWidth / OTO_TOP_ALBUM_BANNER_HEIGHT_DP
            assertTrue(
                aspectRatio >= 1.65f,
                "Expected landscape aspect ratio >= 1.65 for width=$available, got cardWidth=$cardWidth ratio=$aspectRatio"
            )
            assertTrue(cardWidth < available, "Card width $cardWidth should leave peek room in $available")
        }
        assertEquals(286f, computeTopAlbumBannerWidthDp(0f), 0.01f)
    }

    @Test
    fun `mornye notch geometry is active and finite on hero card`() {
        val g = computeMornyeNotchGeometry(
            widthPx = 310f,
            heightPx = 252f,
            cornerRadiusPx = 30f,
            playRadiusPx = 38f,
            playOverhangBottomPx = 10f,
            notchGapPx = 8f,
            notchProgress = 1f
        )

        assertTrue(g.isActive)
        assertTrue(g.sweepDeg in -210f..-90f, "Unexpected sweepDeg=${g.sweepDeg}")
        assertTrue(g.yRight in 30f..252f, "Unexpected yRight=${g.yRight}")
        assertTrue(g.xBottom in 30f..310f, "Unexpected xBottom=${g.xBottom}")
        assertTrue(g.arcStartX.isFinite() && g.arcStartY.isFinite())
        assertTrue(g.ease >= 0f)
    }

    @Test
    fun `mornye notch geometry is inactive on narrow strip or zero progress`() {
        val strip = computeMornyeNotchGeometry(
            widthPx = 64f,
            heightPx = 252f,
            cornerRadiusPx = 30f,
            playRadiusPx = 38f,
            playOverhangBottomPx = 10f,
            notchGapPx = 8f,
            notchProgress = 1f
        )
        val zeroProgress = computeMornyeNotchGeometry(
            widthPx = 310f,
            heightPx = 252f,
            cornerRadiusPx = 30f,
            playRadiusPx = 38f,
            playOverhangBottomPx = 10f,
            notchGapPx = 8f,
            notchProgress = 0f
        )

        assertFalse(strip.isActive)
        assertFalse(zeroProgress.isActive)
    }

    @Test
    fun `mornye hero width leaves peeking strips on phone and tablet`() {
        val single = computeMornyeHeroWidthDp(availableWidthDp = 390f, itemCount = 1)
        val phone = computeMornyeHeroWidthDp(availableWidthDp = 390f, itemCount = 4)
        val tabletPortrait = computeMornyeHeroWidthDp(availableWidthDp = 768f, itemCount = 4)
        val tabletLandscape = computeMornyeHeroWidthDp(availableWidthDp = 1180f, itemCount = 4)

        assertEquals(358f, single, 0.01f)
        assertEquals(286f, phone, 0.01f)
        assertTrue(tabletPortrait in 280f..400f)
        assertTrue(tabletLandscape in 320f..420f)
    }
}
