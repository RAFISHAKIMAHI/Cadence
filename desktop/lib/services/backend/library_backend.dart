import '../../models/library_models.dart';

/// Abstract contract between Cadence Flutter UI/state and the native Rust backend.
/// Implemented by [RustBackendService] in production and by fakes in widget tests.
abstract class LibraryBackend {
  bool get isAvailable;
  String? get unavailableReason;

  Future<Map<String, dynamic>> ping();
  Future<LibrarySummary> getLibrarySummary();
  Future<List<Song>> getSongs({String sort = 'title', int? limit});
  Future<List<AlbumSummary>> getAlbums({String sort = 'title'});
  Future<List<Song>> getAlbumSongs(String album, {String artist = ''});
  Future<List<ArtistSummary>> getArtists({String sort = 'name'});
  Future<ArtistDetail> getArtistDetail(String name);
  Future<List<GenreSummary>> getGenres();
  Future<List<Song>> getGenreSongs(String genre);
  Future<List<FolderSummary>> getFolders();
  Future<List<Song>> getFolderSongs(String path);
  Future<List<WatchedFolder>> getWatchedFolders();
  Future<WatchedFolder> addFolder(String path, {bool scan = true});
  Future<int> removeFolder(String path);
  Future<void> startScan({bool sync = false});
  Future<ScanProgress> getScanStatus();
  Future<List<PlaylistSummary>> getPlaylists();
  Future<List<Song>> getPlaylistSongs(String playlistId);
  Future<PlaylistSummary> createPlaylist(String name, {List<String> songIds = const [], int? coverColorArgb});
  Future<void> renamePlaylist(String playlistId, String name);
  Future<void> deletePlaylist(String playlistId);
  Future<void> addSongsToPlaylist(String playlistId, List<String> songIds);
  Future<void> removeSongFromPlaylist(String playlistId, String songId);
  Future<void> reorderPlaylist(String playlistId, List<String> songIds);
  Future<bool> toggleFavorite(String songId);
  Future<List<Song>> getFavorites();
  Future<void> recordPlay(String songId, int durationMs);
  Future<ListeningStats> getStats();
  Future<MixesSnapshot> getMixes();
  Future<SearchResults> search(String query);
  Future<LyricsResult> getLyrics(String songId);
  Future<void> saveLyrics(String songId, String text, {bool isSynced = false});
  Future<Map<String, dynamic>> getSettings();
  Future<void> setSetting(String key, Object? value);
  Future<void> savePlaybackSession(PlaybackSession session);
  Future<PlaybackSession?> loadPlaybackSession();
  Future<List<String>> importFiles(List<String> paths);
  Future<List<Map<String, dynamic>>> pollEvents();
  void dispose();
}
