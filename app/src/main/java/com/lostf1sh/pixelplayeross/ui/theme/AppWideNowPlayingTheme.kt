package com.lostf1sh.pixelplayeross.ui.theme

import com.lostf1sh.pixelplayeross.presentation.viewmodel.ColorSchemePair

/**
 * Selects the optional application-wide now-playing palette.
 *
 * When a song has album art and its palette is still being extracted (for example, when jumping
 * to an uncached song from Search or another playlist), the previous valid palette is retained
 * so the app transitions smoothly without flashing back to the default blue theme.
 */
internal fun resolveAppWideNowPlayingColorSchemePair(
    enabled: Boolean,
    currentSongId: String?,
    isPlaying: Boolean,
    currentSongScheme: ColorSchemePair?,
    lastValidSongId: String?,
    lastValidScheme: ColorSchemePair?,
    hasAlbumArt: Boolean = true
): ColorSchemePair? {
    if (!enabled || currentSongId == null || !hasAlbumArt) return null
    return currentSongScheme ?: lastValidScheme
}
