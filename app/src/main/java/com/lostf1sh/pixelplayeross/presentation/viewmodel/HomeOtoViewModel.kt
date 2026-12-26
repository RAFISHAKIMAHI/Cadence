package com.lostf1sh.pixelplayeross.presentation.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lostf1sh.pixelplayeross.data.model.Album
import com.lostf1sh.pixelplayeross.data.model.Artist
import com.lostf1sh.pixelplayeross.data.model.Song
import com.lostf1sh.pixelplayeross.data.repository.ArtistImageRepository
import com.lostf1sh.pixelplayeross.data.repository.MusicRepository
import com.lostf1sh.pixelplayeross.data.stats.PlaybackStatsRepository
import com.lostf1sh.pixelplayeross.data.stats.StatsTimeRange
import com.lostf1sh.pixelplayeross.di.DispatcherProvider
import com.lostf1sh.pixelplayeross.presentation.stats.resolveStatsArtistImages
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

@Immutable
data class HomeOtoUiState(
    val recentlyPlayedAlbums: ImmutableList<Album> = persistentListOf(),
    val recentArtists: ImmutableList<Artist> = persistentListOf(),
    val rediscoverSongs: ImmutableList<Song> = persistentListOf(),
    val mostPlayedSongs: ImmutableList<Song> = persistentListOf(),
    val isLoading: Boolean = true
)

/**
 * Provides the Oto-style Home feed data: recently played albums, recent artists with resolved
 * portraits, a daily "Rediscover" selection from older/unplayed tracks, and most-played tracks.
 */
@HiltViewModel
class HomeOtoViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackStatsRepository: PlaybackStatsRepository,
    private val artistImageRepository: ArtistImageRepository,
    private val dispatchers: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeOtoUiState())
    val uiState: StateFlow<HomeOtoUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    init {
        refresh()
        observeStatsRefresh()
    }

    private fun observeStatsRefresh() {
        viewModelScope.launch {
            playbackStatsRepository.refreshFlow
                .drop(1)
                .collectLatest {
                    refresh()
                }
        }
    }

    @Volatile
    private var rediscoverSalt: Long = 0L

    fun refresh(reshuffleRediscover: Boolean = false) {
        if (reshuffleRediscover) {
            rediscoverSalt = System.nanoTime()
        }
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            try {
                val loaded = withContext(dispatchers.io) { buildFeedState() }
                _uiState.value = loaded
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (throwable: Exception) {
                Timber.e(throwable, "Failed to load Oto home feed")
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    suspend fun getAlbumSongs(albumId: Long): List<Song> = withContext(dispatchers.io) {
        musicRepository.getSongsForAlbum(albumId).first().sortedWith(
            compareBy<Song> { it.discNumber ?: 1 }
                .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                .thenBy { it.title.lowercase() }
        )
    }

    private suspend fun buildFeedState(): HomeOtoUiState {
        val allSongs = musicRepository.getAllSongsOnce()
        val allAlbums = musicRepository.getAllAlbumsOnce()
        val allArtists = musicRepository.getAllArtistsOnce()
        val history = playbackStatsRepository.loadPlaybackHistory(limit = HISTORY_SCAN_LIMIT)

        val songsById = allSongs.associateBy { it.id }
        val albumsById = allAlbums.associateBy { it.id }
        val artistsById = allArtists.associateBy { it.id }
        val artistsByNameLower = allArtists.associateBy { it.name.trim().lowercase() }

        // 1. Recently played albums in play-recency order, padded with newest albums when needed.
        val recentAlbums = LinkedHashMap<Long, Album>()
        for (entry in history) {
            val song = songsById[entry.songId] ?: continue
            val album = albumsById[song.albumId] ?: continue
            if (recentAlbums.putIfAbsent(album.id, album) == null && recentAlbums.size >= MAX_HOME_ALBUMS) {
                break
            }
        }
        if (recentAlbums.size < MIN_FALLBACK_ALBUMS) {
            allAlbums
                .sortedByDescending { it.dateAdded }
                .forEach { album ->
                    if (recentAlbums.size < MAX_HOME_ALBUMS) {
                        recentAlbums.putIfAbsent(album.id, album)
                    }
                }
        }

        // 2. Recent artists in play-recency order, padded with top library artists when needed.
        val recentArtistsMap = LinkedHashMap<Long, Artist>()
        for (entry in history) {
            val song = songsById[entry.songId] ?: continue
            val artist = artistsById[song.artistId]
                ?: artistsByNameLower[song.artist.trim().lowercase()]
                ?: continue
            if (recentArtistsMap.putIfAbsent(artist.id, artist) == null && recentArtistsMap.size >= MAX_HOME_ARTISTS) {
                break
            }
        }
        if (recentArtistsMap.size < MIN_FALLBACK_ARTISTS) {
            allArtists
                .sortedByDescending { it.songCount }
                .forEach { artist ->
                    if (recentArtistsMap.size < MAX_HOME_ARTISTS) {
                        recentArtistsMap.putIfAbsent(artist.id, artist)
                    }
                }
        }

        val resolvedArtistImages = runCatching {
            resolveStatsArtistImages(
                names = recentArtistsMap.values.map { it.name },
                musicRepository = musicRepository,
                artistImageRepository = artistImageRepository
            )
        }.getOrDefault(emptyMap())

        val hydratedArtists = recentArtistsMap.values.map { artist ->
            if (artist.effectiveImageUrl != null) {
                artist
            } else {
                val resolvedUrl = resolvedArtistImages[artist.name]
                if (resolvedUrl != null) artist.copy(imageUrl = resolvedUrl) else artist
            }
        }

        // 3. Rediscover ("From your past"): tracks not played recently, favoring older additions.
        val rediscoverSongs = buildRediscoverMix(allSongs = allSongs, history = history)

        // 4. Most played songs across all time for quick playback / shortcut support.
        val allTimeSummary = runCatching {
            playbackStatsRepository.loadSummary(StatsTimeRange.ALL, allSongs)
        }.getOrNull()
        val mostPlayed = allTimeSummary?.topSongs
            ?.mapNotNull { songsById[it.songId] }
            ?.take(MAX_MIX_SONGS)
            .orEmpty()

        return HomeOtoUiState(
            recentlyPlayedAlbums = recentAlbums.values.toImmutableList(),
            recentArtists = hydratedArtists.toImmutableList(),
            rediscoverSongs = rediscoverSongs.toImmutableList(),
            mostPlayedSongs = mostPlayed.toImmutableList(),
            isLoading = false
        )
    }

    private fun buildRediscoverMix(
        allSongs: List<Song>,
        history: List<PlaybackStatsRepository.PlaybackHistoryEntry>
    ): List<Song> {
        if (allSongs.isEmpty()) return emptyList()

        val now = System.currentTimeMillis()
        val recentCutoff = now - TimeUnit.DAYS.toMillis(REDISCOVER_RECENT_DAYS)
        val recentlyPlayedIds = history
            .asSequence()
            .filter { it.timestamp >= recentCutoff }
            .map { it.songId }
            .toHashSet()
        val everPlayedLastTimestamp = HashMap<String, Long>(history.size)
        for (entry in history) {
            val prev = everPlayedLastTimestamp[entry.songId]
            if (prev == null || entry.timestamp > prev) {
                everPlayedLastTimestamp[entry.songId] = entry.timestamp
            }
        }

        // Prefer songs played in the past (older than 14 days), then older unplayed songs.
        val forgottenPlayed = allSongs.filter { song ->
            val lastPlayed = everPlayedLastTimestamp[song.id]
            lastPlayed != null && lastPlayed < recentCutoff
        }
        val unplayedOlder = allSongs
            .filter { it.id !in everPlayedLastTimestamp }
            .sortedBy { it.dateAdded }

        val seed = (LocalDate.now().toEpochDay() * 31L + 17L) xor (rediscoverSalt * 0x4F1BBCDCBA7D5A21L)
        val rng = Random(seed)

        val candidates = ArrayList<Song>(MAX_MIX_SONGS * 2)
        candidates += forgottenPlayed.shuffled(rng)
        candidates += unplayedOlder.take(MAX_MIX_SONGS * 3).shuffled(rng)

        if (candidates.size < MAX_MIX_SONGS) {
            val seen = candidates.mapTo(HashSet()) { it.id }
            val remaining = allSongs
                .filter { it.id !in seen && it.id !in recentlyPlayedIds }
                .shuffled(rng)
            candidates += remaining
        }
        if (candidates.isEmpty()) {
            candidates += allSongs.shuffled(rng)
        }
        return candidates.distinctBy { it.id }.take(MAX_MIX_SONGS)
    }

    private companion object {
        const val HISTORY_SCAN_LIMIT = 250
        const val MAX_HOME_ALBUMS = 12
        const val MIN_FALLBACK_ALBUMS = 4
        const val MAX_HOME_ARTISTS = 12
        const val MIN_FALLBACK_ARTISTS = 4
        const val MAX_MIX_SONGS = 25
        const val REDISCOVER_RECENT_DAYS = 14L
    }
}
