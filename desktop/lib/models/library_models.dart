import 'package:flutter/foundation.dart';

@immutable
class Song {
  const Song({
    required this.id,
    required this.title,
    required this.artist,
    required this.albumArtist,
    required this.album,
    required this.genre,
    this.trackNumber,
    this.discNumber,
    this.year,
    required this.durationMs,
    required this.filePath,
    required this.parentDir,
    this.fileSize = 0,
    this.modifiedMs = 0,
    this.dateAddedMs = 0,
    this.codec = '',
    this.bitrateKbps,
    this.sampleRateHz,
    this.bitDepth,
    this.channels,
    this.artworkPath,
    this.replayGainTrackDb,
    this.replayGainTrackPeak,
    this.replayGainAlbumDb,
    this.replayGainAlbumPeak,
    this.hasLyrics = false,
    this.isFavorite = false,
    this.playCount = 0,
    this.lastPlayedMs = 0,
  });

  final String id;
  final String title;
  final String artist;
  final String albumArtist;
  final String album;
  final String genre;
  final int? trackNumber;
  final int? discNumber;
  final int? year;
  final int durationMs;
  final String filePath;
  final String parentDir;
  final int fileSize;
  final int modifiedMs;
  final int dateAddedMs;
  final String codec;
  final int? bitrateKbps;
  final int? sampleRateHz;
  final int? bitDepth;
  final int? channels;
  final String? artworkPath;
  final double? replayGainTrackDb;
  final double? replayGainTrackPeak;
  final double? replayGainAlbumDb;
  final double? replayGainAlbumPeak;
  final bool hasLyrics;
  final bool isFavorite;
  final int playCount;
  final int lastPlayedMs;

  Duration get duration => Duration(milliseconds: durationMs < 0 ? 0 : durationMs);

  String get formatBadge {
    final parts = <String>[];
    if (codec.isNotEmpty) parts.add(codec.toUpperCase());
    if (bitDepth != null && bitDepth! > 0) parts.add('${bitDepth!}-bit');
    if (sampleRateHz != null && sampleRateHz! > 0) {
      final khz = sampleRateHz! / 1000.0;
      parts.add('${khz == khz.roundToDouble() ? khz.toInt() : khz.toStringAsFixed(1)} kHz');
    } else if (bitrateKbps != null && bitrateKbps! > 0) {
      parts.add('${bitrateKbps!} kbps');
    }
    return parts.join(' • ');
  }

  Song copyWith({
    bool? isFavorite,
    int? playCount,
    int? lastPlayedMs,
    bool? hasLyrics,
  }) =>
      Song(
        id: id,
        title: title,
        artist: artist,
        albumArtist: albumArtist,
        album: album,
        genre: genre,
        trackNumber: trackNumber,
        discNumber: discNumber,
        year: year,
        durationMs: durationMs,
        filePath: filePath,
        parentDir: parentDir,
        fileSize: fileSize,
        modifiedMs: modifiedMs,
        dateAddedMs: dateAddedMs,
        codec: codec,
        bitrateKbps: bitrateKbps,
        sampleRateHz: sampleRateHz,
        bitDepth: bitDepth,
        channels: channels,
        artworkPath: artworkPath,
        replayGainTrackDb: replayGainTrackDb,
        replayGainTrackPeak: replayGainTrackPeak,
        replayGainAlbumDb: replayGainAlbumDb,
        replayGainAlbumPeak: replayGainAlbumPeak,
        hasLyrics: hasLyrics ?? this.hasLyrics,
        isFavorite: isFavorite ?? this.isFavorite,
        playCount: playCount ?? this.playCount,
        lastPlayedMs: lastPlayedMs ?? this.lastPlayedMs,
      );

  factory Song.fromJson(Map<String, dynamic> j) => Song(
        id: j['id'] as String? ?? '',
        title: j['title'] as String? ?? 'Unknown Track',
        artist: j['artist'] as String? ?? 'Unknown Artist',
        albumArtist: j['album_artist'] as String? ?? j['artist'] as String? ?? 'Unknown Artist',
        album: j['album'] as String? ?? 'Unknown Album',
        genre: j['genre'] as String? ?? '',
        trackNumber: (j['track_number'] as num?)?.toInt(),
        discNumber: (j['disc_number'] as num?)?.toInt(),
        year: (j['year'] as num?)?.toInt(),
        durationMs: (j['duration_ms'] as num?)?.toInt() ?? 0,
        filePath: j['file_path'] as String? ?? '',
        parentDir: j['parent_dir'] as String? ?? '',
        fileSize: (j['file_size'] as num?)?.toInt() ?? 0,
        modifiedMs: (j['modified_ms'] as num?)?.toInt() ?? 0,
        dateAddedMs: (j['date_added_ms'] as num?)?.toInt() ?? 0,
        codec: j['codec'] as String? ?? '',
        bitrateKbps: (j['bitrate_kbps'] as num?)?.toInt(),
        sampleRateHz: (j['sample_rate_hz'] as num?)?.toInt(),
        bitDepth: (j['bit_depth'] as num?)?.toInt(),
        channels: (j['channels'] as num?)?.toInt(),
        artworkPath: j['artwork_path'] as String?,
        replayGainTrackDb: (j['replaygain_track_db'] as num?)?.toDouble(),
        replayGainTrackPeak: (j['replaygain_track_peak'] as num?)?.toDouble(),
        replayGainAlbumDb: (j['replaygain_album_db'] as num?)?.toDouble(),
        replayGainAlbumPeak: (j['replaygain_album_peak'] as num?)?.toDouble(),
        hasLyrics: j['has_lyrics'] as bool? ?? false,
        isFavorite: j['is_favorite'] as bool? ?? false,
        playCount: (j['play_count'] as num?)?.toInt() ?? 0,
        lastPlayedMs: (j['last_played_ms'] as num?)?.toInt() ?? 0,
      );
}

@immutable
class AlbumSummary {
  const AlbumSummary({
    required this.name,
    required this.artist,
    this.year,
    required this.songCount,
    required this.totalDurationMs,
    this.artworkPath,
    this.dateAddedMs = 0,
    this.playCount = 0,
  });

  final String name;
  final String artist;
  final int? year;
  final int songCount;
  final int totalDurationMs;
  final String? artworkPath;
  final int dateAddedMs;
  final int playCount;

  factory AlbumSummary.fromJson(Map<String, dynamic> j) => AlbumSummary(
        name: j['name'] as String? ?? 'Unknown Album',
        artist: j['artist'] as String? ?? 'Unknown Artist',
        year: (j['year'] as num?)?.toInt(),
        songCount: (j['song_count'] as num?)?.toInt() ?? 0,
        totalDurationMs: (j['total_duration_ms'] as num?)?.toInt() ?? 0,
        artworkPath: j['artwork_path'] as String?,
        dateAddedMs: (j['date_added_ms'] as num?)?.toInt() ?? 0,
        playCount: (j['play_count'] as num?)?.toInt() ?? 0,
      );
}

@immutable
class ArtistSummary {
  const ArtistSummary({
    required this.name,
    required this.songCount,
    required this.albumCount,
    required this.totalDurationMs,
    this.artworkPath,
    this.playCount = 0,
  });

  final String name;
  final int songCount;
  final int albumCount;
  final int totalDurationMs;
  final String? artworkPath;
  final int playCount;

  factory ArtistSummary.fromJson(Map<String, dynamic> j) => ArtistSummary(
        name: j['name'] as String? ?? 'Unknown Artist',
        songCount: (j['song_count'] as num?)?.toInt() ?? 0,
        albumCount: (j['album_count'] as num?)?.toInt() ?? 0,
        totalDurationMs: (j['total_duration_ms'] as num?)?.toInt() ?? 0,
        artworkPath: j['artwork_path'] as String?,
        playCount: (j['play_count'] as num?)?.toInt() ?? 0,
      );
}

@immutable
class ArtistDetail {
  const ArtistDetail({
    required this.artist,
    required this.albums,
    required this.songs,
  });

  final ArtistSummary artist;
  final List<AlbumSummary> albums;
  final List<Song> songs;

  factory ArtistDetail.fromJson(Map<String, dynamic> j) => ArtistDetail(
        artist: ArtistSummary.fromJson(j['artist'] as Map<String, dynamic>),
        albums: (j['albums'] as List<dynamic>? ?? const [])
            .map((e) => AlbumSummary.fromJson(e as Map<String, dynamic>))
            .toList(),
        songs: (j['songs'] as List<dynamic>? ?? const [])
            .map((e) => Song.fromJson(e as Map<String, dynamic>))
            .toList(),
      );
}

@immutable
class GenreSummary {
  const GenreSummary({
    required this.name,
    required this.songCount,
    this.artworkPath,
  });

  final String name;
  final int songCount;
  final String? artworkPath;

  factory GenreSummary.fromJson(Map<String, dynamic> j) => GenreSummary(
        name: j['name'] as String? ?? '',
        songCount: (j['song_count'] as num?)?.toInt() ?? 0,
        artworkPath: j['artwork_path'] as String?,
      );
}

@immutable
class FolderSummary {
  const FolderSummary({
    required this.path,
    required this.name,
    required this.songCount,
    this.artworkPath,
    this.isWatchedRoot = false,
  });

  final String path;
  final String name;
  final int songCount;
  final String? artworkPath;
  final bool isWatchedRoot;

  factory FolderSummary.fromJson(Map<String, dynamic> j) => FolderSummary(
        path: j['path'] as String? ?? '',
        name: j['name'] as String? ?? '',
        songCount: (j['song_count'] as num?)?.toInt() ?? 0,
        artworkPath: j['artwork_path'] as String?,
        isWatchedRoot: j['is_watched_root'] as bool? ?? false,
      );
}

@immutable
class WatchedFolder {
  const WatchedFolder({
    required this.path,
    required this.addedAtMs,
    this.enabled = true,
    this.exists = true,
    this.songCount = 0,
  });

  final String path;
  final int addedAtMs;
  final bool enabled;
  final bool exists;
  final int songCount;

  factory WatchedFolder.fromJson(Map<String, dynamic> j) => WatchedFolder(
        path: j['path'] as String? ?? '',
        addedAtMs: (j['added_at_ms'] as num?)?.toInt() ?? 0,
        enabled: j['enabled'] as bool? ?? true,
        exists: j['exists'] as bool? ?? true,
        songCount: (j['song_count'] as num?)?.toInt() ?? 0,
      );
}

@immutable
class PlaylistSummary {
  const PlaylistSummary({
    required this.id,
    required this.name,
    required this.createdAtMs,
    required this.lastModifiedMs,
    this.coverColorArgb,
    required this.songCount,
    required this.totalDurationMs,
    required this.coverArtPaths,
    required this.songIds,
  });

  final String id;
  final String name;
  final int createdAtMs;
  final int lastModifiedMs;
  final int? coverColorArgb;
  final int songCount;
  final int totalDurationMs;
  final List<String> coverArtPaths;
  final List<String> songIds;

  factory PlaylistSummary.fromJson(Map<String, dynamic> j) => PlaylistSummary(
        id: j['id'] as String? ?? '',
        name: j['name'] as String? ?? 'Playlist',
        createdAtMs: (j['created_at_ms'] as num?)?.toInt() ?? 0,
        lastModifiedMs: (j['last_modified_ms'] as num?)?.toInt() ?? 0,
        coverColorArgb: (j['cover_color_argb'] as num?)?.toInt(),
        songCount: (j['song_count'] as num?)?.toInt() ?? 0,
        totalDurationMs: (j['total_duration_ms'] as num?)?.toInt() ?? 0,
        coverArtPaths: (j['cover_art_paths'] as List<dynamic>? ?? const [])
            .map((e) => e.toString())
            .toList(),
        songIds: (j['song_ids'] as List<dynamic>? ?? const [])
            .map((e) => e.toString())
            .toList(),
      );
}

@immutable
class LyricsResult {
  const LyricsResult({
    required this.songId,
    this.lyricsText,
    this.isSynced = false,
    this.source = 'none',
  });

  final String songId;
  final String? lyricsText;
  final bool isSynced;
  final String source;

  factory LyricsResult.fromJson(Map<String, dynamic> j) => LyricsResult(
        songId: j['song_id'] as String? ?? '',
        lyricsText: j['lyrics_text'] as String?,
        isSynced: j['is_synced'] as bool? ?? false,
        source: j['source'] as String? ?? 'none',
      );
}

@immutable
class LibrarySummary {
  const LibrarySummary({
    this.songCount = 0,
    this.albumCount = 0,
    this.artistCount = 0,
    this.playlistCount = 0,
    this.favoriteCount = 0,
    this.watchedFolderCount = 0,
    this.totalDurationMs = 0,
  });

  final int songCount;
  final int albumCount;
  final int artistCount;
  final int playlistCount;
  final int favoriteCount;
  final int watchedFolderCount;
  final int totalDurationMs;

  factory LibrarySummary.fromJson(Map<String, dynamic> j) => LibrarySummary(
        songCount: (j['song_count'] as num?)?.toInt() ?? 0,
        albumCount: (j['album_count'] as num?)?.toInt() ?? 0,
        artistCount: (j['artist_count'] as num?)?.toInt() ?? 0,
        playlistCount: (j['playlist_count'] as num?)?.toInt() ?? 0,
        favoriteCount: (j['favorite_count'] as num?)?.toInt() ?? 0,
        watchedFolderCount: (j['watched_folder_count'] as num?)?.toInt() ?? 0,
        totalDurationMs: (j['total_duration_ms'] as num?)?.toInt() ?? 0,
      );
}

@immutable
class ListeningStats {
  const ListeningStats({
    this.totalPlays = 0,
    this.totalListenMs = 0,
    this.uniqueSongsPlayed = 0,
    this.library = const LibrarySummary(),
    this.topSongs = const [],
    this.topAlbums = const [],
    this.topArtists = const [],
    this.recentlyPlayed = const [],
  });

  final int totalPlays;
  final int totalListenMs;
  final int uniqueSongsPlayed;
  final LibrarySummary library;
  final List<Song> topSongs;
  final List<AlbumSummary> topAlbums;
  final List<ArtistSummary> topArtists;
  final List<Song> recentlyPlayed;

  factory ListeningStats.fromJson(Map<String, dynamic> j) => ListeningStats(
        totalPlays: (j['total_plays'] as num?)?.toInt() ?? 0,
        totalListenMs: (j['total_listen_ms'] as num?)?.toInt() ?? 0,
        uniqueSongsPlayed: (j['unique_songs_played'] as num?)?.toInt() ?? 0,
        library: j['library'] is Map<String, dynamic>
            ? LibrarySummary.fromJson(j['library'] as Map<String, dynamic>)
            : const LibrarySummary(),
        topSongs: (j['top_songs'] as List<dynamic>? ?? const [])
            .map((e) => Song.fromJson(e as Map<String, dynamic>))
            .toList(),
        topAlbums: (j['top_albums'] as List<dynamic>? ?? const [])
            .map((e) => AlbumSummary.fromJson(e as Map<String, dynamic>))
            .toList(),
        topArtists: (j['top_artists'] as List<dynamic>? ?? const [])
            .map((e) => ArtistSummary.fromJson(e as Map<String, dynamic>))
            .toList(),
        recentlyPlayed: (j['recently_played'] as List<dynamic>? ?? const [])
            .map((e) => Song.fromJson(e as Map<String, dynamic>))
            .toList(),
      );
}

@immutable
class MixesSnapshot {
  const MixesSnapshot({
    this.timeOfDaySongs = const [],
    this.rediscoverSongs = const [],
    this.yourMixSongs = const [],
  });

  final List<Song> timeOfDaySongs;
  final List<Song> rediscoverSongs;
  final List<Song> yourMixSongs;

  factory MixesSnapshot.fromJson(Map<String, dynamic> j) => MixesSnapshot(
        timeOfDaySongs: (j['time_of_day_songs'] as List<dynamic>? ?? const [])
            .map((e) => Song.fromJson(e as Map<String, dynamic>))
            .toList(),
        rediscoverSongs: (j['rediscover_songs'] as List<dynamic>? ?? const [])
            .map((e) => Song.fromJson(e as Map<String, dynamic>))
            .toList(),
        yourMixSongs: (j['your_mix_songs'] as List<dynamic>? ?? const [])
            .map((e) => Song.fromJson(e as Map<String, dynamic>))
            .toList(),
      );
}

@immutable
class SearchResults {
  const SearchResults({
    this.query = '',
    this.songs = const [],
    this.albums = const [],
    this.artists = const [],
    this.playlists = const [],
  });

  final String query;
  final List<Song> songs;
  final List<AlbumSummary> albums;
  final List<ArtistSummary> artists;
  final List<PlaylistSummary> playlists;

  bool get isEmpty =>
      songs.isEmpty && albums.isEmpty && artists.isEmpty && playlists.isEmpty;

  factory SearchResults.fromJson(Map<String, dynamic> j) => SearchResults(
        query: j['query'] as String? ?? '',
        songs: (j['songs'] as List<dynamic>? ?? const [])
            .map((e) => Song.fromJson(e as Map<String, dynamic>))
            .toList(),
        albums: (j['albums'] as List<dynamic>? ?? const [])
            .map((e) => AlbumSummary.fromJson(e as Map<String, dynamic>))
            .toList(),
        artists: (j['artists'] as List<dynamic>? ?? const [])
            .map((e) => ArtistSummary.fromJson(e as Map<String, dynamic>))
            .toList(),
        playlists: (j['playlists'] as List<dynamic>? ?? const [])
            .map((e) => PlaylistSummary.fromJson(e as Map<String, dynamic>))
            .toList(),
      );
}

@immutable
class PlaybackSession {
  const PlaybackSession({
    this.queueSongIds = const [],
    this.currentIndex = -1,
    this.positionMs = 0,
    this.shuffle = false,
    this.repeatMode = 'off',
  });

  final List<String> queueSongIds;
  final int currentIndex;
  final int positionMs;
  final bool shuffle;
  final String repeatMode;

  Map<String, dynamic> toJson() => {
        'queue_song_ids': queueSongIds,
        'current_index': currentIndex,
        'position_ms': positionMs,
        'shuffle': shuffle,
        'repeat_mode': repeatMode,
      };

  factory PlaybackSession.fromJson(Map<String, dynamic> j) => PlaybackSession(
        queueSongIds: (j['queue_song_ids'] as List<dynamic>? ?? const [])
            .map((e) => e.toString())
            .toList(),
        currentIndex: (j['current_index'] as num?)?.toInt() ?? -1,
        positionMs: (j['position_ms'] as num?)?.toInt() ?? 0,
        shuffle: j['shuffle'] as bool? ?? false,
        repeatMode: j['repeat_mode'] as String? ?? 'off',
      );
}

@immutable
class ScanProgress {
  const ScanProgress({
    this.scanning = false,
    this.scannedFiles = 0,
    this.totalFiles = 0,
    this.addedOrUpdated = 0,
    this.skippedUnchanged = 0,
    this.removedMissing = 0,
    this.errors = 0,
    this.currentPath = '',
    this.lastCompletedMs,
    this.lastError,
  });

  final bool scanning;
  final int scannedFiles;
  final int totalFiles;
  final int addedOrUpdated;
  final int skippedUnchanged;
  final int removedMissing;
  final int errors;
  final String currentPath;
  final int? lastCompletedMs;
  final String? lastError;

  double? get fraction =>
      totalFiles > 0 ? (scannedFiles / totalFiles).clamp(0.0, 1.0) : null;

  factory ScanProgress.fromJson(Map<String, dynamic> j) => ScanProgress(
        scanning: j['scanning'] as bool? ?? false,
        scannedFiles: (j['scanned_files'] as num?)?.toInt() ?? 0,
        totalFiles: (j['total_files'] as num?)?.toInt() ?? 0,
        addedOrUpdated: (j['added_or_updated'] as num?)?.toInt() ?? 0,
        skippedUnchanged: (j['skipped_unchanged'] as num?)?.toInt() ?? 0,
        removedMissing: (j['removed_missing'] as num?)?.toInt() ?? 0,
        errors: (j['errors'] as num?)?.toInt() ?? 0,
        currentPath: j['current_path'] as String? ?? '',
        lastCompletedMs: (j['last_completed_ms'] as num?)?.toInt(),
        lastError: j['last_error'] as String?,
      );
}

String formatDuration(Duration d) {
  final totalSeconds = d.inSeconds < 0 ? 0 : d.inSeconds;
  final hours = totalSeconds ~/ 3600;
  final minutes = (totalSeconds % 3600) ~/ 60;
  final seconds = totalSeconds % 60;
  final mm = minutes.toString().padLeft(hours > 0 ? 2 : 1, '0');
  final ss = seconds.toString().padLeft(2, '0');
  return hours > 0 ? '$hours:$mm:$ss' : '$mm:$ss';
}
