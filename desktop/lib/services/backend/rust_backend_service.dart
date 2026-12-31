import 'dart:async';
import 'dart:convert';
import 'dart:ffi' as ffi;
import 'dart:io';

import 'package:ffi/ffi.dart';
import 'package:path/path.dart' as p;

import '../../models/library_models.dart';
import 'library_backend.dart';

typedef _CadenceInitNative = ffi.Int32 Function(ffi.Pointer<Utf8>);
typedef _CadenceInitDart = int Function(ffi.Pointer<Utf8>);

typedef _CadenceCallNative = ffi.Pointer<Utf8> Function(
  ffi.Pointer<Utf8>,
  ffi.Pointer<Utf8>,
);
typedef _CadenceCallDart = ffi.Pointer<Utf8> Function(
  ffi.Pointer<Utf8>,
  ffi.Pointer<Utf8>,
);

typedef _CadencePollNative = ffi.Pointer<Utf8> Function();
typedef _CadencePollDart = ffi.Pointer<Utf8> Function();

typedef _CadenceShutdownNative = ffi.Void Function();
typedef _CadenceShutdownDart = void Function();

typedef _CadenceFreeNative = ffi.Void Function(ffi.Pointer<Utf8>);
typedef _CadenceFreeDart = void Function(ffi.Pointer<Utf8>);

class RustBackendException implements Exception {
  const RustBackendException(this.message);
  final String message;

  @override
  String toString() => 'RustBackendException: $message';
}

/// Concrete [LibraryBackend] backed by the native Rust library
/// (`cadence_backend.dll` on Windows, `libcadence_backend.so` on Linux).
class RustBackendService implements LibraryBackend {
  RustBackendService._({
    required this.libraryPath,
    required this.dataDir,
    ffi.DynamicLibrary? library,
    String? error,
  })  : _lib = library,
        _unavailableReason = error {
    if (_lib != null) {
      _initFn = _lib.lookupFunction<_CadenceInitNative, _CadenceInitDart>('cadence_init');
      _callFn = _lib.lookupFunction<_CadenceCallNative, _CadenceCallDart>('cadence_call_sync');
      _pollFn = _lib.lookupFunction<_CadencePollNative, _CadencePollDart>('cadence_poll_events');
      _shutdownFn = _lib.lookupFunction<_CadenceShutdownNative, _CadenceShutdownDart>('cadence_shutdown');
      _freeFn = _lib.lookupFunction<_CadenceFreeNative, _CadenceFreeDart>('cadence_free_string');
    }
  }

  final String libraryPath;
  final String dataDir;
  final ffi.DynamicLibrary? _lib;
  String? _unavailableReason;

  _CadenceInitDart? _initFn;
  _CadenceCallDart? _callFn;
  _CadencePollDart? _pollFn;
  _CadenceShutdownDart? _shutdownFn;
  _CadenceFreeDart? _freeFn;

  bool _initialized = false;

  @override
  bool get isAvailable => _lib != null && _initialized;

  @override
  String? get unavailableReason => _unavailableReason;

  static String resolveDefaultLibraryPath() {
    final exeDir = p.dirname(Platform.resolvedExecutable);
    if (Platform.isWindows) {
      return p.join(exeDir, 'cadence_backend.dll');
    }
    if (Platform.isLinux) {
      final bundled = p.join(exeDir, 'lib', 'libcadence_backend.so');
      if (File(bundled).existsSync()) return bundled;
      return p.join(exeDir, 'libcadence_backend.so');
    }
    return 'cadence_backend';
  }

  static Future<RustBackendService> open({
    required String dataDir,
    String? libraryPath,
    bool enableWatcher = true,
  }) async {
    final resolvedPath = libraryPath ?? resolveDefaultLibraryPath();
    try {
      final lib = ffi.DynamicLibrary.open(resolvedPath);
      final service = RustBackendService._(
        libraryPath: resolvedPath,
        dataDir: dataDir,
        library: lib,
      );
      final cfgJson = jsonEncode({
        'data_dir': dataDir,
        'enable_watcher': enableWatcher,
      }).toNativeUtf8();
      int rc;
      try {
        rc = service._initFn!(cfgJson);
      } finally {
        calloc.free(cfgJson);
      }
      if (rc != 0) {
        service._unavailableReason = 'cadence_init returned error code $rc';
      } else {
        service._initialized = true;
      }
      return service;
    } on Object catch (e) {
      return RustBackendService._(
        libraryPath: resolvedPath,
        dataDir: dataDir,
        error: 'Failed to load $resolvedPath: $e',
      );
    }
  }

  dynamic _call(String method, [Map<String, dynamic>? args]) {
    if (!isAvailable) {
      throw RustBackendException(_unavailableReason ?? 'Rust backend unavailable');
    }
    final mPtr = method.toNativeUtf8();
    final aPtr = jsonEncode(args ?? const <String, dynamic>{}).toNativeUtf8();
    ffi.Pointer<Utf8> respPtr = ffi.nullptr;
    try {
      respPtr = _callFn!(mPtr, aPtr);
      if (respPtr == ffi.nullptr) {
        throw const RustBackendException('Rust backend returned null pointer');
      }
      final raw = respPtr.toDartString();
      final decoded = jsonDecode(raw) as Map<String, dynamic>;
      if (decoded['ok'] != true) {
        throw RustBackendException(decoded['error']?.toString() ?? 'Unknown backend error');
      }
      return decoded['data'];
    } finally {
      calloc.free(mPtr);
      calloc.free(aPtr);
      if (respPtr != ffi.nullptr) {
        _freeFn!(respPtr);
      }
    }
  }

  @override
  Future<Map<String, dynamic>> ping() async =>
      Map<String, dynamic>.from(_call('ping') as Map);

  @override
  Future<LibrarySummary> getLibrarySummary() async =>
      LibrarySummary.fromJson(Map<String, dynamic>.from(_call('get_library_summary') as Map));

  @override
  Future<List<Song>> getSongs({String sort = 'title', int? limit}) async {
    final data = _call('get_songs', {
      'sort': sort,
      if (limit != null) 'limit': limit,
    }) as List<dynamic>;
    return data.map((e) => Song.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }

  @override
  Future<List<AlbumSummary>> getAlbums({String sort = 'title'}) async {
    final data = _call('get_albums', {'sort': sort}) as List<dynamic>;
    return data
        .map((e) => AlbumSummary.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  @override
  Future<List<Song>> getAlbumSongs(String album, {String artist = ''}) async {
    final data = _call('get_album_songs', {'album': album, 'artist': artist}) as List<dynamic>;
    return data.map((e) => Song.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }

  @override
  Future<List<ArtistSummary>> getArtists({String sort = 'name'}) async {
    final data = _call('get_artists', {'sort': sort}) as List<dynamic>;
    return data
        .map((e) => ArtistSummary.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  @override
  Future<ArtistDetail> getArtistDetail(String name) async =>
      ArtistDetail.fromJson(Map<String, dynamic>.from(_call('get_artist_detail', {'name': name}) as Map));

  @override
  Future<List<GenreSummary>> getGenres() async {
    final data = _call('get_genres') as List<dynamic>;
    return data
        .map((e) => GenreSummary.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  @override
  Future<List<Song>> getGenreSongs(String genre) async {
    final data = _call('get_genre_songs', {'genre': genre}) as List<dynamic>;
    return data.map((e) => Song.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }

  @override
  Future<List<FolderSummary>> getFolders() async {
    final data = _call('get_folders') as List<dynamic>;
    return data
        .map((e) => FolderSummary.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  @override
  Future<List<Song>> getFolderSongs(String path) async {
    final data = _call('get_folder_songs', {'path': path}) as List<dynamic>;
    return data.map((e) => Song.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }

  @override
  Future<List<WatchedFolder>> getWatchedFolders() async {
    final data = _call('get_watched_folders') as List<dynamic>;
    return data
        .map((e) => WatchedFolder.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  @override
  Future<WatchedFolder> addFolder(String path, {bool scan = true}) async =>
      WatchedFolder.fromJson(
        Map<String, dynamic>.from(_call('add_folder', {'path': path, 'scan': scan}) as Map),
      );

  @override
  Future<int> removeFolder(String path) async {
    final res = _call('remove_folder', {'path': path}) as Map;
    return (res['removed_songs'] as num?)?.toInt() ?? 0;
  }

  @override
  Future<void> startScan({bool sync = false}) async {
    _call('start_scan', {'sync': sync});
  }

  @override
  Future<ScanProgress> getScanStatus() async =>
      ScanProgress.fromJson(Map<String, dynamic>.from(_call('get_scan_status') as Map));

  @override
  Future<List<PlaylistSummary>> getPlaylists() async {
    final data = _call('get_playlists') as List<dynamic>;
    return data
        .map((e) => PlaylistSummary.fromJson(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  @override
  Future<List<Song>> getPlaylistSongs(String playlistId) async {
    final data = _call('get_playlist_songs', {'playlist_id': playlistId}) as List<dynamic>;
    return data.map((e) => Song.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }

  @override
  Future<PlaylistSummary> createPlaylist(
    String name, {
    List<String> songIds = const [],
    int? coverColorArgb,
  }) async =>
      PlaylistSummary.fromJson(
        Map<String, dynamic>.from(
          _call('create_playlist', {
            'name': name,
            'song_ids': songIds,
            if (coverColorArgb != null) 'cover_color_argb': coverColorArgb,
          }) as Map,
        ),
      );

  @override
  Future<void> renamePlaylist(String playlistId, String name) async {
    _call('rename_playlist', {'playlist_id': playlistId, 'name': name});
  }

  @override
  Future<void> deletePlaylist(String playlistId) async {
    _call('delete_playlist', {'playlist_id': playlistId});
  }

  @override
  Future<void> addSongsToPlaylist(String playlistId, List<String> songIds) async {
    _call('add_songs_to_playlist', {'playlist_id': playlistId, 'song_ids': songIds});
  }

  @override
  Future<void> removeSongFromPlaylist(String playlistId, String songId) async {
    _call('remove_song_from_playlist', {'playlist_id': playlistId, 'song_id': songId});
  }

  @override
  Future<void> reorderPlaylist(String playlistId, List<String> songIds) async {
    _call('reorder_playlist', {'playlist_id': playlistId, 'song_ids': songIds});
  }

  @override
  Future<bool> toggleFavorite(String songId) async {
    final res = _call('toggle_favorite', {'song_id': songId}) as Map;
    return res['is_favorite'] as bool? ?? false;
  }

  @override
  Future<List<Song>> getFavorites() async {
    final data = _call('get_favorites') as List<dynamic>;
    return data.map((e) => Song.fromJson(Map<String, dynamic>.from(e as Map))).toList();
  }

  @override
  Future<void> recordPlay(String songId, int durationMs) async {
    _call('record_play', {'song_id': songId, 'duration_ms': durationMs});
  }

  @override
  Future<ListeningStats> getStats() async =>
      ListeningStats.fromJson(Map<String, dynamic>.from(_call('get_stats') as Map));

  @override
  Future<MixesSnapshot> getMixes() async =>
      MixesSnapshot.fromJson(Map<String, dynamic>.from(_call('get_mixes') as Map));

  @override
  Future<SearchResults> search(String query) async =>
      SearchResults.fromJson(Map<String, dynamic>.from(_call('search', {'query': query}) as Map));

  @override
  Future<LyricsResult> getLyrics(String songId) async =>
      LyricsResult.fromJson(Map<String, dynamic>.from(_call('get_lyrics', {'song_id': songId}) as Map));

  @override
  Future<void> saveLyrics(String songId, String text, {bool isSynced = false}) async {
    _call('save_lyrics', {'song_id': songId, 'text': text, 'is_synced': isSynced});
  }

  @override
  Future<Map<String, dynamic>> getSettings() async =>
      Map<String, dynamic>.from(_call('get_settings') as Map);

  @override
  Future<void> setSetting(String key, Object? value) async {
    _call('set_setting', {'key': key, 'value': value});
  }

  @override
  Future<void> savePlaybackSession(PlaybackSession session) async {
    _call('save_playback_session', session.toJson());
  }

  @override
  Future<PlaybackSession?> loadPlaybackSession() async {
    final res = _call('load_playback_session');
    if (res == null) return null;
    return PlaybackSession.fromJson(Map<String, dynamic>.from(res as Map));
  }

  @override
  Future<List<String>> importFiles(List<String> paths) async {
    final res = _call('import_files', {'paths': paths}) as Map;
    return (res['imported_ids'] as List<dynamic>? ?? const [])
        .map((e) => e.toString())
        .toList();
  }

  @override
  Future<List<Map<String, dynamic>>> pollEvents() async {
    if (!isAvailable) return const [];
    final ptr = _pollFn!();
    if (ptr == ffi.nullptr) return const [];
    try {
      final list = jsonDecode(ptr.toDartString()) as List<dynamic>;
      return list.map((e) => Map<String, dynamic>.from(e as Map)).toList();
    } finally {
      _freeFn!(ptr);
    }
  }

  @override
  void dispose() {
    if (_initialized) {
      _shutdownFn?.call();
      _initialized = false;
    }
  }
}
