package com.lostf1sh.pixelplayeross.data.navidrome.model

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize

/**
 * Represents a playlist from a Navidrome/Subsonic server.
 *
 * Based on the Subsonic API "Playlist" entity.
 *
 * @property public Whether the playlist is public
 */
@Immutable
@Parcelize
data class NavidromePlaylist(
    val id: String,
    val name: String,
    val comment: String? = null,
    val owner: String? = null,
    val songCount: Int = 0,
    val duration: Long = 0L,
    val coverArt: String? = null,
    val public: Boolean = false,
    val created: Long = 0L,
    val changed: Long = 0L
) : Parcelable {
    companion object {
        fun empty() = NavidromePlaylist(
            id = "",
            name = "",
            comment = null,
            owner = null,
            songCount = 0,
            duration = 0L,
            coverArt = null,
            public = false,
            created = 0L,
            changed = 0L
        )
    }
}
