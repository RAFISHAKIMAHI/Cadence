import 'dart:async';
import 'dart:io';

import 'package:flutter/material.dart';

import '../../models/library_models.dart';
import '../../services/audio/audio_controller.dart';
import '../../services/backend/library_backend.dart';
import '../../services/windows/windows_platform_channels.dart';
import '../ui/theme/cadence_theme.dart';

enum NavDestination {
  home,
  songs,
  playlists,
  folders,
  albums,
  artists,
  genres,
  queue,
  stats,
  equalizer,
  search,
  settings,
  licenses,
}

enum PlayerPresentation { mini, sidePanel, fullScreen }

enum FullScreenRightPane { lyrics, queue }

/// Home screen sections matching Android `HomeSectionConfig.kt`.
enum HomeSectionId {
  quickActions('quick_actions', 'Quick Actions'),
  featuredMixes('featured_mixes', 'Featured Mixes'),
  recentlyPlayed('recently_played', 'Recently Played'),
  topAlbums('top_albums', 'Top Albums'),
  artists('artists', 'Artists'),
  recentlyAdded('recently_added', 'Recently Added'),
  topTracks('top_tracks', 'Top Tracks'),
  favorites('favorites', 'Favorites'),
  listeningStats('listening_stats', 'Listening Stats'),
  playlists('playlists', 'Playlists');

  const HomeSectionId(this.storageKey, this.label);
  final String storageKey;
  final String label;

  static const List<HomeSectionId> defaultOrder = [
    quickActions,
    featuredMixes,
    recentlyAdded,
    topAlbums,
    artists,
    recentlyPlayed,
    topTracks,
    favorites,
    listeningStats,
    playlists,
  ];

  static HomeSectionId? fromKey(String key) {
    for (final s in values) {
      if (s.storageKey == key) return s;
    }
    return null;
  }

  static List<HomeSectionId> sanitizeOrder(List<HomeSectionId> raw) {
    final seen = <HomeSectionId>[];
    for (final item in raw) {
      if (!seen.contains(item)) seen.add(item);
    }
    for (final item in defaultOrder) {
      if (!seen.contains(item)) seen.add(item);
    }
    return seen;
  }
}

@immutable
class DetailRoute {
  const DetailRoute.album(this.album)
      : artistName = null,
        playlist = null,
        genre = null,
        folderPath = null;
  const DetailRoute.artist(this.artistName)
      : album = null,
        playlist = null,
        genre = null,
        folderPath = null;
  const DetailRoute.playlist(this.playlist)
      : album = null,
        artistName = null,
        genre = null,
        folderPath = null;
  const DetailRoute.genre(this.genre)
      : album = null,
        artistName = null,
        playlist = null,
        folderPath = null;
  const DetailRoute.folder(this.folderPath)
      : album = null,
        artistName = null,
        playlist = null,
        genre = null;

  final AlbumSummary? album;
  final String? artistName;
  final PlaylistSummary? playlist;
  final String? genre;
  final String? folderPath;
}

class CadenceAppState extends ChangeNotifier {
  CadenceAppState({
    required this.backend,
    required this.audio,
  });

  final LibraryBackend backend;
  final AudioController audio;

  // Navigation
  NavDestination _destination = NavDestination.home;
  DetailRoute? _detail;
  bool _sidebarExpanded = false;
  bool _sidebarOverlayOpen = false;
  PlayerPresentation _playerPresentation = PlayerPresentation.mini;
  FullScreenRightPane _fullScreenRightPane = FullScreenRightPane.lyrics;
  double _sidePanelWidth = 360.0;
  bool _isWindowFullscreen = false;

  // Appearance & UX preferences
  CadenceThemeMode _themeMode = CadenceThemeMode.dark;
  bool _dynamicArtworkTint = true;
  bool _mornyeStageCards = true;
  bool _mornyeFeaturedMixes = false;
  bool _mornyeFavorites = false;
  List<HomeSectionId> _homeSectionOrder = List.of(HomeSectionId.defaultOrder);
  Set<HomeSectionId> _hiddenHomeSections = {};
  Color? _artworkSeedColor;

  // Library state
  bool _loadingLibrary = false;
  LibrarySummary summary = const LibrarySummary();
  List<Song> songs = const [];
  List<AlbumSummary> albums = const [];
  List<ArtistSummary> artists = const [];
  List<GenreSummary> genres = const [];
  List<FolderSummary> folders = const [];
  List<WatchedFolder> watchedFolders = const [];
  List<PlaylistSummary> playlists = const [];
  List<Song> favorites = const [];
  ListeningStats stats = const ListeningStats();
  MixesSnapshot mixes = const MixesSnapshot();
  ScanProgress scanProgress = const ScanProgress();
  String _songsSort = 'title';
  String _albumsSort = 'title';
  String _artistsSort = 'name';
  String? _statusMessage;

  Timer? _eventTimer;
  String? _lastSeedArtPath;

  // Getters
  NavDestination get destination => _destination;
  DetailRoute? get detail => _detail;
  bool get sidebarExpanded => _sidebarExpanded;
  bool get sidebarOverlayOpen => _sidebarOverlayOpen;
  PlayerPresentation get playerPresentation => _playerPresentation;
  FullScreenRightPane get fullScreenRightPane => _fullScreenRightPane;
  double get sidePanelWidth => _sidePanelWidth;
  bool get isWindowFullscreen => _isWindowFullscreen;
  CadenceThemeMode get themeMode => _themeMode;
  bool get dynamicArtworkTint => _dynamicArtworkTint;
  bool get mornyeStageCards => _mornyeStageCards;
  bool get mornyeTopAlbums => _mornyeStageCards;
  bool get mornyeFeaturedMixes => _mornyeFeaturedMixes;
  bool get mornyeFavorites => _mornyeFavorites;
  List<HomeSectionId> get homeSectionOrder => List.unmodifiable(_homeSectionOrder);
  Set<HomeSectionId> get hiddenHomeSections => Set.unmodifiable(_hiddenHomeSections);
  List<HomeSectionId> get visibleHomeSections =>
      _homeSectionOrder.where((s) => !_hiddenHomeSections.contains(s)).toList();
  Color? get artworkSeedColor => _dynamicArtworkTint ? _artworkSeedColor : null;
  bool get loadingLibrary => _loadingLibrary;
  String get songsSort => _songsSort;
  String get albumsSort => _albumsSort;
  String get artistsSort => _artistsSort;
  String? get statusMessage => _statusMessage;

  Future<void> initialize() async {
    Map<String, dynamic> settings = const {};
    if (backend.isAvailable) {
      try {
        settings = await backend.getSettings();
        _applySavedSettings(settings);
      } catch (_) {}
    }

    await audio.initialize(savedSettings: settings);
    await refreshLibrary();
    await audio.restoreSession(songs);
    _syncArtworkSeed(audio.currentSong);

    if (backend.isAvailable) {
      _eventTimer = Timer.periodic(const Duration(milliseconds: 500), (_) {
        unawaited(_pollBackendEvents());
      });
    }
    notifyListeners();
  }

  void _applySavedSettings(Map<String, dynamic> s) {
    _themeMode = switch (s['theme_mode']?.toString()) {
      'system' => CadenceThemeMode.system,
      'light' => CadenceThemeMode.light,
      'amoled' => CadenceThemeMode.amoled,
      _ => CadenceThemeMode.dark,
    };
    _dynamicArtworkTint = s['dynamic_artwork_tint'] as bool? ?? true;
    _mornyeStageCards = s['mornye_stage_cards'] as bool? ?? true;
    _mornyeFeaturedMixes = s['mornye_featured_mixes'] as bool? ?? false;
    _mornyeFavorites = s['mornye_favorites'] as bool? ?? false;
    final rawOrder = s['home_section_order']?.toString();
    final homeSchema = (s['home_layout_schema_version'] as num?)?.toInt() ?? 0;
    if (rawOrder != null && rawOrder.trim().isNotEmpty) {
      final parsed = rawOrder
          .split(',')
          .map((e) => HomeSectionId.fromKey(e.trim()))
          .whereType<HomeSectionId>()
          .toList();
      final sanitized = HomeSectionId.sanitizeOrder(parsed);
      if (homeSchema < 2) {
        final recentlyPlayedIdx = sanitized.indexOf(HomeSectionId.recentlyPlayed);
        final recentlyAddedIdx = sanitized.indexOf(HomeSectionId.recentlyAdded);
        if (recentlyPlayedIdx >= 0 &&
            recentlyAddedIdx >= 0 &&
            recentlyPlayedIdx < recentlyAddedIdx) {
          sanitized[recentlyPlayedIdx] = HomeSectionId.recentlyAdded;
          sanitized[recentlyAddedIdx] = HomeSectionId.recentlyPlayed;
        }
        if (backend.isAvailable) {
          unawaited(
            backend.setSetting(
              'home_section_order',
              sanitized.map((e) => e.storageKey).join(','),
            ),
          );
          unawaited(backend.setSetting('home_layout_schema_version', 2));
        }
      }
      _homeSectionOrder = sanitized;
    } else if (homeSchema < 2 && backend.isAvailable) {
      unawaited(backend.setSetting('home_layout_schema_version', 2));
    }
    final rawHidden = s['home_hidden_sections']?.toString();
    if (rawHidden != null && rawHidden.trim().isNotEmpty) {
      _hiddenHomeSections = rawHidden
          .split(',')
          .map((e) => HomeSectionId.fromKey(e.trim()))
          .whereType<HomeSectionId>()
          .toSet();
    }
    _sidePanelWidth =
        ((s['side_panel_width'] as num?)?.toDouble() ?? 360.0).clamp(300.0, 500.0);
    _sidebarExpanded = s['sidebar_expanded'] as bool? ?? false;
    _songsSort = s['songs_sort']?.toString() ?? 'title';
    _albumsSort = s['albums_sort']?.toString() ?? 'title';
    _artistsSort = s['artists_sort']?.toString() ?? 'name';
  }

  Future<void> _pollBackendEvents() async {
    if (!backend.isAvailable) return;
    try {
      final events = await backend.pollEvents();
      var shouldRefresh = false;
      for (final ev in events) {
        final type = ev['type']?.toString();
        if (type == 'scan_progress' && ev['progress'] is Map) {
          scanProgress =
              ScanProgress.fromJson(Map<String, dynamic>.from(ev['progress'] as Map));
          notifyListeners();
        } else if (type == 'library_changed') {
          shouldRefresh = true;
        }
      }
      if (shouldRefresh) {
        await refreshLibrary();
      }
    } catch (_) {}
  }

  Future<void> refreshLibrary() async {
    if (!backend.isAvailable) return;
    _loadingLibrary = true;
    notifyListeners();
    try {
      final results = await Future.wait<dynamic>([
        backend.getLibrarySummary(),
        backend.getSongs(sort: _songsSort),
        backend.getAlbums(sort: _albumsSort),
        backend.getArtists(sort: _artistsSort),
        backend.getGenres(),
        backend.getFolders(),
        backend.getWatchedFolders(),
        backend.getPlaylists(),
        backend.getFavorites(),
        backend.getStats(),
        backend.getMixes(),
        backend.getScanStatus(),
      ]);
      summary = results[0] as LibrarySummary;
      songs = results[1] as List<Song>;
      albums = results[2] as List<AlbumSummary>;
      artists = results[3] as List<ArtistSummary>;
      genres = results[4] as List<GenreSummary>;
      folders = results[5] as List<FolderSummary>;
      watchedFolders = results[6] as List<WatchedFolder>;
      playlists = results[7] as List<PlaylistSummary>;
      favorites = results[8] as List<Song>;
      stats = results[9] as ListeningStats;
      mixes = results[10] as MixesSnapshot;
      scanProgress = results[11] as ScanProgress;
    } catch (e) {
      _statusMessage = 'Library refresh failed: $e';
    } finally {
      _loadingLibrary = false;
      notifyListeners();
    }
  }

  void clearStatusMessage() {
    _statusMessage = null;
    notifyListeners();
  }

  void showStatus(String msg) {
    _statusMessage = msg;
    notifyListeners();
  }

  // Navigation actions
  void navigate(NavDestination dest) {
    _destination = dest;
    _detail = null;
    _sidebarOverlayOpen = false;
    notifyListeners();
  }

  void openDetail(DetailRoute route) {
    _detail = route;
    notifyListeners();
  }

  void closeDetail() {
    _detail = null;
    notifyListeners();
  }

  void toggleSidebar({required bool isOverlay}) {
    if (isOverlay) {
      _sidebarOverlayOpen = !_sidebarOverlayOpen;
    } else {
      _sidebarExpanded = !_sidebarExpanded;
      if (backend.isAvailable) {
        unawaited(backend.setSetting('sidebar_expanded', _sidebarExpanded));
      }
    }
    notifyListeners();
  }

  void closeSidebarOverlay() {
    if (!_sidebarOverlayOpen) return;
    _sidebarOverlayOpen = false;
    notifyListeners();
  }

  void setPlayerPresentation(PlayerPresentation mode) {
    _playerPresentation = mode;
    notifyListeners();
  }

  void toggleFullScreenPlayer() {
    if (_playerPresentation == PlayerPresentation.fullScreen) {
      _playerPresentation = PlayerPresentation.sidePanel;
    } else if (audio.hasTrack) {
      _playerPresentation = PlayerPresentation.fullScreen;
    }
    notifyListeners();
  }

  void openLyricsPane() {
    _fullScreenRightPane = FullScreenRightPane.lyrics;
    if (audio.hasTrack) {
      _playerPresentation = PlayerPresentation.fullScreen;
    }
    notifyListeners();
  }

  void openQueuePane() {
    _fullScreenRightPane = FullScreenRightPane.queue;
    if (audio.hasTrack) {
      _playerPresentation = PlayerPresentation.fullScreen;
    } else {
      navigate(NavDestination.queue);
    }
    notifyListeners();
  }

  void setFullScreenRightPane(FullScreenRightPane pane) {
    _fullScreenRightPane = pane;
    notifyListeners();
  }

  void setSidePanelWidth(double w, {bool persist = false}) {
    _sidePanelWidth = w.clamp(300.0, 500.0);
    if (persist && backend.isAvailable) {
      unawaited(backend.setSetting('side_panel_width', _sidePanelWidth));
    }
    notifyListeners();
  }

  Future<void> toggleWindowFullscreen() async {
    _isWindowFullscreen = !_isWindowFullscreen;
    await WindowsPlatformChannels.setFullscreen(_isWindowFullscreen);
    notifyListeners();
  }

  // Preferences
  void setThemeMode(CadenceThemeMode mode) {
    _themeMode = mode;
    if (backend.isAvailable) unawaited(backend.setSetting('theme_mode', mode.name));
    notifyListeners();
  }

  void setDynamicArtworkTint(bool enabled) {
    _dynamicArtworkTint = enabled;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('dynamic_artwork_tint', enabled));
    }
    if (enabled) _syncArtworkSeed(audio.currentSong);
    notifyListeners();
  }

  void setMornyeStageCards(bool enabled) => setMornyeTopAlbums(enabled);

  void setMornyeTopAlbums(bool enabled) {
    _mornyeStageCards = enabled;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('mornye_stage_cards', enabled));
    }
    notifyListeners();
  }

  void setMornyeFeaturedMixes(bool enabled) {
    _mornyeFeaturedMixes = enabled;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('mornye_featured_mixes', enabled));
    }
    notifyListeners();
  }

  void setMornyeFavorites(bool enabled) {
    _mornyeFavorites = enabled;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('mornye_favorites', enabled));
    }
    notifyListeners();
  }

  void toggleHomeSectionVisible(HomeSectionId section, bool visible) {
    final next = Set<HomeSectionId>.from(_hiddenHomeSections);
    if (visible) {
      next.remove(section);
    } else {
      next.add(section);
    }
    _hiddenHomeSections = next;
    if (backend.isAvailable) {
      unawaited(
        backend.setSetting(
          'home_hidden_sections',
          _hiddenHomeSections.map((e) => e.storageKey).join(','),
        ),
      );
    }
    notifyListeners();
  }

  void moveHomeSection(int oldIndex, int newIndex) {
    if (oldIndex < 0 ||
        oldIndex >= _homeSectionOrder.length ||
        newIndex < 0 ||
        newIndex >= _homeSectionOrder.length ||
        oldIndex == newIndex) {
      return;
    }
    final next = List<HomeSectionId>.from(_homeSectionOrder);
    final item = next.removeAt(oldIndex);
    next.insert(newIndex, item);
    _homeSectionOrder = next;
    if (backend.isAvailable) {
      unawaited(
        backend.setSetting(
          'home_section_order',
          _homeSectionOrder.map((e) => e.storageKey).join(','),
        ),
      );
      unawaited(backend.setSetting('home_layout_schema_version', 2));
    }
    notifyListeners();
  }

  void resetHomeLayout() {
    _homeSectionOrder = List.of(HomeSectionId.defaultOrder);
    _hiddenHomeSections = {};
    _mornyeStageCards = true;
    _mornyeFeaturedMixes = false;
    _mornyeFavorites = false;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('home_section_order', ''));
      unawaited(backend.setSetting('home_hidden_sections', ''));
      unawaited(backend.setSetting('home_layout_schema_version', 2));
      unawaited(backend.setSetting('mornye_stage_cards', true));
      unawaited(backend.setSetting('mornye_featured_mixes', false));
      unawaited(backend.setSetting('mornye_favorites', false));
    }
    notifyListeners();
  }

  void onTrackChanged(Song? song) {
    _syncArtworkSeed(song);
    final title = song == null ? 'Cadence' : '${song.title} — ${song.artist} · Cadence';
    unawaited(WindowsPlatformChannels.setWindowTitle(title));
  }

  void _syncArtworkSeed(Song? song) {
    final art = song?.artworkPath;
    if (art == _lastSeedArtPath) return;
    _lastSeedArtPath = art;
    if (art == null || art.isEmpty) {
      _artworkSeedColor = null;
      notifyListeners();
      return;
    }
    unawaited(
      CadenceTheme.extractSeedFromImage(art).then((color) {
        if (_lastSeedArtPath != art) return;
        _artworkSeedColor = color;
        notifyListeners();
      }),
    );
  }

  // Library mutations
  Future<void> setSongsSort(String sort) async {
    _songsSort = sort;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('songs_sort', sort));
      songs = await backend.getSongs(sort: sort);
    }
    notifyListeners();
  }

  Future<void> setAlbumsSort(String sort) async {
    _albumsSort = sort;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('albums_sort', sort));
      albums = await backend.getAlbums(sort: sort);
    }
    notifyListeners();
  }

  Future<void> setArtistsSort(String sort) async {
    _artistsSort = sort;
    if (backend.isAvailable) {
      unawaited(backend.setSetting('artists_sort', sort));
      artists = await backend.getArtists(sort: sort);
    }
    notifyListeners();
  }

  Future<void> addMusicFolder(String path) async {
    if (!backend.isAvailable) return;
    await backend.addFolder(path, scan: true);
    watchedFolders = await backend.getWatchedFolders();
    showStatus('Scanning folder: $path');
  }

  Future<void> removeMusicFolder(String path) async {
    if (!backend.isAvailable) return;
    final removed = await backend.removeFolder(path);
    await refreshLibrary();
    showStatus('Removed folder ($removed tracks cleared)');
  }

  Future<void> rescanLibrary() async {
    if (!backend.isAvailable) return;
    await backend.startScan(sync: false);
    showStatus('Rescanning music library…');
  }

  Future<void> handleDroppedPaths(List<String> paths) async {
    if (!backend.isAvailable || paths.isEmpty) return;
    final dirs = <String>[];
    final files = <String>[];
    for (final p in paths) {
      final stat = FileSystemEntity.typeSync(p);
      if (stat == FileSystemEntityType.directory) {
        dirs.add(p);
      } else if (stat == FileSystemEntityType.file) {
        files.add(p);
      }
    }
    for (final d in dirs) {
      await backend.addFolder(d, scan: true);
    }
    if (files.isNotEmpty) {
      final ids = await backend.importFiles(files);
      await refreshLibrary();
      if (ids.isNotEmpty) {
        final imported = songs.where((s) => ids.contains(s.id)).toList();
        if (imported.isNotEmpty) {
          await audio.playQueue(imported, startIndex: 0);
        }
      }
    } else if (dirs.isNotEmpty) {
      showStatus('Added ${dirs.length} folder(s) and started scan');
    }
  }

  Future<void> toggleFavorite(Song song) async {
    if (!backend.isAvailable) return;
    final fav = await backend.toggleFavorite(song.id);
    audio.updateSongFavoriteLocal(song.id, fav);
    await refreshLibrary();
  }

  Future<PlaylistSummary?> createPlaylist(String name, {List<String> songIds = const []}) async {
    if (!backend.isAvailable) return null;
    final created = await backend.createPlaylist(name, songIds: songIds);
    await refreshLibrary();
    showStatus('Created playlist "${created.name}"');
    return created;
  }

  Future<void> renamePlaylist(String playlistId, String name) async {
    if (!backend.isAvailable) return;
    await backend.renamePlaylist(playlistId, name);
    await refreshLibrary();
  }

  Future<void> deletePlaylist(String playlistId) async {
    if (!backend.isAvailable) return;
    await backend.deletePlaylist(playlistId);
    if (_detail?.playlist?.id == playlistId) {
      _detail = null;
    }
    await refreshLibrary();
  }

  Future<void> addSongToPlaylist(String playlistId, String songId) async {
    if (!backend.isAvailable) return;
    await backend.addSongsToPlaylist(playlistId, [songId]);
    await refreshLibrary();
    showStatus('Added song to playlist');
  }

  Future<void> removeSongFromPlaylist(String playlistId, String songId) async {
    if (!backend.isAvailable) return;
    await backend.removeSongFromPlaylist(playlistId, songId);
    await refreshLibrary();
  }

  @override
  void dispose() {
    _eventTimer?.cancel();
    super.dispose();
  }
}
