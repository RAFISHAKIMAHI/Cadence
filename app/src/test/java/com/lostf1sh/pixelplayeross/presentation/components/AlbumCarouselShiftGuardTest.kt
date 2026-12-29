package com.lostf1sh.pixelplayeross.presentation.components

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AlbumCarouselShiftGuardTest {

    @Test
    fun returnsFalse_whenFlingInProgressAfterFingerRelease() {
        val result = shouldSnapForQueueShift(
            isUserDragging = false,
            isScrollInProgress = true,
            userScrollSettlePending = true,
            currentSongId = "song_1",
            lastSettledSongId = "song_1",
            requestedTargetIndex = null,
            currentPage = 1,
            effectiveTargetIndex = 0,
            lastHandledTargetIndex = 0
        )

        assertFalse(result)
    }

    @Test
    fun returnsFalse_rightAfterFlingEndsBeforeSongUpdates() {
        val result = shouldSnapForQueueShift(
            isUserDragging = false,
            isScrollInProgress = false,
            userScrollSettlePending = true,
            currentSongId = "song_1",
            lastSettledSongId = "song_1",
            requestedTargetIndex = null,
            currentPage = 1,
            effectiveTargetIndex = 0,
            lastHandledTargetIndex = 0
        )

        assertFalse(result)
    }

    @Test
    fun returnsTrue_onActualIndexOnlyQueueShift() {
        val result = shouldSnapForQueueShift(
            isUserDragging = false,
            isScrollInProgress = false,
            userScrollSettlePending = false,
            currentSongId = "song_1",
            lastSettledSongId = "song_1",
            requestedTargetIndex = null,
            currentPage = 5,
            effectiveTargetIndex = 0,
            lastHandledTargetIndex = 5
        )

        assertTrue(result)
    }

    @Test
    fun returnsFalse_whenUserDragging() {
        val result = shouldSnapForQueueShift(
            isUserDragging = true,
            isScrollInProgress = true,
            userScrollSettlePending = true,
            currentSongId = "song_1",
            lastSettledSongId = "song_1",
            requestedTargetIndex = null,
            currentPage = 4,
            effectiveTargetIndex = 0,
            lastHandledTargetIndex = 5
        )

        assertFalse(result)
    }

    @Test
    fun returnsFalse_whenSongChanged() {
        val result = shouldSnapForQueueShift(
            isUserDragging = false,
            isScrollInProgress = false,
            userScrollSettlePending = false,
            currentSongId = "song_2",
            lastSettledSongId = "song_1",
            requestedTargetIndex = null,
            currentPage = 0,
            effectiveTargetIndex = 1,
            lastHandledTargetIndex = 0
        )

        assertFalse(result)
    }

    @Test
    fun returnsFalse_whenRequestedTargetIndexPresent() {
        val result = shouldSnapForQueueShift(
            isUserDragging = false,
            isScrollInProgress = false,
            userScrollSettlePending = false,
            currentSongId = "song_1",
            lastSettledSongId = "song_1",
            requestedTargetIndex = 2,
            currentPage = 0,
            effectiveTargetIndex = 2,
            lastHandledTargetIndex = 0
        )

        assertFalse(result)
    }
}
