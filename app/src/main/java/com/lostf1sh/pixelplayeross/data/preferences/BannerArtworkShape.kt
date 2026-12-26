package com.lostf1sh.pixelplayeross.data.preferences

/** Shape style used for album art tiles in the animated detail screen banner. */
enum class BannerArtworkShape(val storageKey: String) {
    EXPRESSIVE("expressive"),
    ROUNDED_SQUARES("rounded_squares");

    companion object {
        val DEFAULT = EXPRESSIVE

        fun fromStorageKey(key: String?): BannerArtworkShape =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}
