package com.lostf1sh.pixelplayeross.presentation.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class BalancedTwoRowShelfTest {

    @Test
    fun `empty item list returns empty placements and zero width`() {
        val (placements, totalWidth) = assignBalancedTwoRowPlacements(emptyList(), horizontalSpacing = 10)
        assertTrue(placements.isEmpty())
        assertEquals(0, totalWidth)
    }

    @Test
    fun `single item places at origin on row 0`() {
        val (placements, totalWidth) = assignBalancedTwoRowPlacements(listOf(180), horizontalSpacing = 10)
        assertEquals(1, placements.size)
        assertEquals(BalancedRowPlacement(index = 0, row = 0, x = 0), placements[0])
        assertEquals(180, totalWidth)
    }

    @Test
    fun `two items place on separate rows at x 0`() {
        val (placements, totalWidth) = assignBalancedTwoRowPlacements(listOf(160, 240), horizontalSpacing = 10)
        assertEquals(BalancedRowPlacement(index = 0, row = 0, x = 0), placements[0])
        assertEquals(BalancedRowPlacement(index = 1, row = 1, x = 0), placements[1])
        assertEquals(240, totalWidth)
    }

    @Test
    fun `one short followed by three long cards places two per row instead of lopsided 1 vs 3`() {
        val widths = listOf(164, 268, 268, 268)
        val spacing = 10
        val (placements, totalWidth) = assignBalancedTwoRowPlacements(widths, horizontalSpacing = spacing)

        val row0 = placements.filter { it.row == 0 }
        val row1 = placements.filter { it.row == 1 }
        assertEquals(2, row0.size)
        assertEquals(2, row1.size)

        val row0Width = row0.maxOf { it.x + widths[it.index] }
        val row1Width = row1.maxOf { it.x + widths[it.index] }
        assertEquals(442, row0Width)
        assertEquals(546, row1Width)
        assertEquals(546, totalWidth)
    }

    @Test
    fun `twenty mixed-width cards remain balanced within one max item width plus spacing`() {
        val widths = listOf(
            164, 260, 190, 268, 170, 240, 210, 268, 165, 255,
            180, 245, 200, 268, 175, 230, 195, 262, 168, 250
        )
        val spacing = 10
        val (placements, totalWidth) = assignBalancedTwoRowPlacements(widths, horizontalSpacing = spacing)

        val row0Width = placements.filter { it.row == 0 }.maxOf { it.x + widths[it.index] }
        val row1Width = placements.filter { it.row == 1 }.maxOf { it.x + widths[it.index] }
        assertEquals(maxOf(row0Width, row1Width), totalWidth)
        assertTrue(abs(row0Width - row1Width) <= widths.max() + spacing)
    }
}
