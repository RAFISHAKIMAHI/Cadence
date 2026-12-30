package com.lostf1sh.pixelplayeross.presentation.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HomeExpressiveEdgeTransformTest {

    @Test
    fun `fully visible item stays unscaled and fully opaque`() {
        val t = computeExpressiveEdgeTransform(
            itemOffset = 100,
            itemSize = 200,
            viewportStart = 0,
            viewportEnd = 1000,
            isCircular = false
        )

        assertEquals(1f, t.scale, 0.0001f)
        assertEquals(1f, t.alpha, 0.0001f)
    }

    @Test
    fun `item exiting leading edge shrinks toward trailing pivot and fades`() {
        val t = computeExpressiveEdgeTransform(
            itemOffset = -100,
            itemSize = 200,
            viewportStart = 0,
            viewportEnd = 1000,
            isCircular = false
        )

        assertTrue(t.scale < 1f)
        assertTrue(t.alpha < 1f)
        assertTrue(t.pivotX > 0.8f)
    }

    @Test
    fun `item exiting trailing edge shrinks toward leading pivot and fades`() {
        val t = computeExpressiveEdgeTransform(
            itemOffset = 900,
            itemSize = 200,
            viewportStart = 0,
            viewportEnd = 1000,
            isCircular = true
        )

        assertTrue(t.scale < 1f)
        assertTrue(t.alpha < 1f)
        assertTrue(t.pivotX < 0.2f)
    }

    @Test
    fun `circular items shrink more aggressively than cards at same visibility`() {
        val card = computeExpressiveEdgeTransform(
            itemOffset = -120,
            itemSize = 200,
            viewportStart = 0,
            viewportEnd = 1000,
            isCircular = false
        )
        val circle = computeExpressiveEdgeTransform(
            itemOffset = -120,
            itemSize = 200,
            viewportStart = 0,
            viewportEnd = 1000,
            isCircular = true
        )

        assertTrue(circle.scale < card.scale)
    }
}
