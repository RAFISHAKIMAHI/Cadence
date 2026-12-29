package com.lostf1sh.pixelplayeross.data.navidrome.model

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize

/**
 * Represents an album from a Navidrome/Subsonic server.
 *
 * Based on the Subsonic API "AlbumID3" entity.
 *
 */
@Immutable
@Parcelize
data class NavidromeAlbum(
    val id: String,
    val name: String,
    val artist: String,
    val artistId: String? = null,
    val coverArt: String? = null,
    val songCount: Int = 0,
    val duration: Long = 0L,
    val playCount: Int = 0,
    val year: Int = 0,
    val genre: String? = null
) : Parcelable {
    companion object {
        fun empty() = NavidromeAlbum(
            id = "",
            name = "",
            artist = "",
            artistId = null,
            coverArt = null,
            songCount = 0,
            duration = 0L,
            playCount = 0,
            year = 0,
            genre = null
        )
    }
}
