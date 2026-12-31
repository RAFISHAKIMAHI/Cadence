import 'dart:async';

import 'package:cadence_desktop/models/library_models.dart';
import 'package:cadence_desktop/services/audio/audio_controller.dart';
import 'package:cadence_desktop/services/audio/lrc_parser.dart';
import 'package:cadence_desktop/services/audio/playback_engine.dart';
import 'package:cadence_desktop/services/backend/library_backend.dart';
import 'package:flutter_test/flutter_test.dart';

class FakePlaybackEngine implements PlaybackEngine {
  final _state = StreamController<PlaybackEngineState>.broadcast();
  final _pos = StreamController<Duration>.broadcast();
  final _dur = StreamController<Duration>.broadcast();
  final _done = StreamController<void>.broadcast();
  final _info = StreamController<AudioStreamInfo>.broadcast();
  final _excl = StreamController<ExclusiveOutputStatus>.broadcast();
  final _err = StreamController<String>.broadcast();

  PlaybackEngineState _curState = PlaybackEngineState.stopped;
  Duration _curPos = Duration.zero;
  final Duration _curDur = const Duration(minutes: 3);
  String? lastOpened;
  double lastGain = 1.0;
  double lastVolume = 1.0;
  bool exclusive = false;
  EqualizerSettings lastEq = const EqualizerSettings();

  @override
  Stream<PlaybackEngineState> get stateStream => _state.stream;
  @override
  Stream<Duration> get positionStream => _pos.stream;
  @override
  Stream<Duration> get durationStream => _dur.stream;
  @override
  Stream<void> get completedStream => _done.stream;
  @override
  Stream<AudioStreamInfo> get streamInfoStream => _info.stream;
  @override
  Stream<ExclusiveOutputStatus> get exclusiveStatusStream => _excl.stream;
  @override
  Stream<String> get errorStream => _err.stream;

  @override
  PlaybackEngineState get state => _curState;
  @override
  Duration get position => _curPos;
  @override
  Duration get duration => _curDur;
  @override
  AudioStreamInfo get streamInfo => const AudioStreamInfo(
        sourceSampleRate: 44100,
        outputSampleRate: 44100,
        sourceFormat: 's16',
        outputFormat: 's16',
        audioOutputDriver: 'wasapi',
      );
  @override
  ExclusiveOutputStatus get exclusiveStatus =>
      exclusive ? ExclusiveOutputStatus.active : ExclusiveOutputStatus.off;
  @override
  bool get isExclusiveActive => exclusive;

  @override
  Future<void> initialize() async {}
  @override
  Future<void> open(String filePath, {double linearGain = 1.0, bool autoPlay = true}) async {
    lastOpened = filePath;
    lastGain = linearGain;
    _curState = autoPlay ? PlaybackEngineState.playing : PlaybackEngineState.paused;
    _state.add(_curState);
    _info.add(streamInfo);
  }

  @override
  Future<void> play() async {
    _curState = PlaybackEngineState.playing;
    _state.add(_curState);
  }

  @override
  Future<void> pause() async {
    _curState = PlaybackEngineState.paused;
    _state.add(_curState);
  }

  @override
  Future<void> stop() async {
    _curState = PlaybackEngineState.stopped;
    _state.add(_curState);
  }

  @override
  Future<void> seek(Duration position) async {
    _curPos = position;
    _pos.add(position);
  }

  @override
  Future<void> setVolume(double volume) async => lastVolume = volume;
  @override
  Future<void> setTrackGain(double linearGain) async => lastGain = linearGain;
  @override
  Future<void> setSpeed(double speed, {bool keepPitch = true}) async {}
  @override
  Future<void> setEqualizer(EqualizerSettings settings) async => lastEq = settings;
  @override
  Future<void> setGaplessEnabled(bool enabled) async {}
  @override
  Future<bool> queueNextSource(String filePath, {double linearGain = 1.0, required void Function() onStarted}) async => true;
  @override
  Future<void> clearNextSource() async {}
  @override
  Future<List<AudioOutputDevice>> listOutputDevices() async => const [AudioOutputDevice.auto];
  @override
  Future<void> setOutputDevice(String deviceName) async {}
  @override
  Future<void> setExclusiveMode(bool enabled, {bool reload = true}) async {
    exclusive = enabled;
    _excl.add(exclusiveStatus);
  }

  @override
  Future<void> dispose() async {
    await _state.close();
    await _pos.close();
    await _dur.close();
    await _done.close();
    await _info.close();
    await _excl.close();
    await _err.close();
  }
}

class FakeBackend implements LibraryBackend {
  FakeBackend({this.songs = const []});
  final List<Song> songs;
  final Map<String, dynamic> settings = {};

  @override
  bool get isAvailable => true;
  @override
  String? get unavailableReason => null;
  @override
  Future<Map<String, dynamic>> ping() async => {'status': 'ok', 'version': '6.8.1'};
  @override
  Future<LibrarySummary> getLibrarySummary() async => LibrarySummary(
        songCount: songs.length,
        albumCount: 1,
        artistCount: 1,
      );
  @override
  Future<List<Song>> getSongs({String sort = 'title', int? limit}) async => songs;
  @override
  Future<List<AlbumSummary>> getAlbums({String sort = 'title'}) async => songs.isEmpty
      ? const []
      : [
          AlbumSummary(
            name: songs.first.album,
            artist: songs.first.albumArtist,
            songCount: songs.length,
            totalDurationMs: songs.fold(0, (a, s) => a + s.durationMs),
          ),
        ];
  @override
  Future<List<Song>> getAlbumSongs(String album, {String artist = ''}) async => songs;
  @override
  Future<List<ArtistSummary>> getArtists({String sort = 'name'}) async => songs.isEmpty
      ? const []
      : [
          ArtistSummary(
            name: songs.first.albumArtist,
            songCount: songs.length,
            albumCount: 1,
            totalDurationMs: songs.fold(0, (a, s) => a + s.durationMs),
          ),
        ];
  @override
  Future<ArtistDetail> getArtistDetail(String name) async => ArtistDetail(
        artist: (await getArtists()).first,
        albums: await getAlbums(),
        songs: songs,
      );
  @override
  Future<List<GenreSummary>> getGenres() async => const [];
  @override
  Future<List<Song>> getGenreSongs(String genre) async => const [];
  @override
  Future<List<FolderSummary>> getFolders() async => const [];
  @override
  Future<List<Song>> getFolderSongs(String path) async => const [];
  @override
  Future<List<WatchedFolder>> getWatchedFolders() async => const [];
  @override
  Future<WatchedFolder> addFolder(String path, {bool scan = true}) async =>
      WatchedFolder(path: path, addedAtMs: 0);
  @override
  Future<int> removeFolder(String path) async => 0;
  @override
  Future<void> startScan({bool sync = false}) async {}
  @override
  Future<ScanProgress> getScanStatus() async => const ScanProgress();
  @override
  Future<List<PlaylistSummary>> getPlaylists() async => const [];
  @override
  Future<List<Song>> getPlaylistSongs(String playlistId) async => const [];
  @override
  Future<PlaylistSummary> createPlaylist(String name, {List<String> songIds = const [], int? coverColorArgb}) async =>
      PlaylistSummary(
        id: 'pl_1',
        name: name,
        createdAtMs: 0,
        lastModifiedMs: 0,
        songCount: songIds.length,
        totalDurationMs: 0,
        coverArtPaths: const [],
        songIds: songIds,
      );
  @override
  Future<void> renamePlaylist(String playlistId, String name) async {}
  @override
  Future<void> deletePlaylist(String playlistId) async {}
  @override
  Future<void> addSongsToPlaylist(String playlistId, List<String> songIds) async {}
  @override
  Future<void> removeSongFromPlaylist(String playlistId, String songId) async {}
  @override
  Future<void> reorderPlaylist(String playlistId, List<String> songIds) async {}
  @override
  Future<bool> toggleFavorite(String songId) async => true;
  @override
  Future<List<Song>> getFavorites() async => songs.where((s) => s.isFavorite).toList();
  @override
  Future<void> recordPlay(String songId, int durationMs) async {}
  @override
  Future<ListeningStats> getStats() async => ListeningStats(library: await getLibrarySummary());
  @override
  Future<MixesSnapshot> getMixes() async => MixesSnapshot(
        timeOfDaySongs: songs,
        rediscoverSongs: songs,
        yourMixSongs: songs,
      );
  @override
  Future<SearchResults> search(String query) async =>
      SearchResults(query: query, songs: songs);
  @override
  Future<LyricsResult> getLyrics(String songId) async => LyricsResult(
        songId: songId,
        lyricsText: '[00:00.00] First line\n[00:10.50] Second line',
        isSynced: true,
        source: 'library',
      );
  @override
  Future<void> saveLyrics(String songId, String text, {bool isSynced = false}) async {}
  @override
  Future<Map<String, dynamic>> getSettings() async => settings;
  @override
  Future<void> setSetting(String key, Object? value) async => settings[key] = value;
  @override
  Future<void> savePlaybackSession(PlaybackSession session) async {}
  @override
  Future<PlaybackSession?> loadPlaybackSession() async => null;
  @override
  Future<List<String>> importFiles(List<String> paths) async => const [];
  @override
  Future<List<Map<String, dynamic>>> pollEvents() async => const [];
  @override
  void dispose() {}
}

Song _song(int i, {double? rgTrack}) => Song(
      id: 's$i',
      title: 'Track $i',
      artist: 'Artist A',
      albumArtist: 'Artist A',
      album: 'Album One',
      genre: 'Ambient',
      durationMs: 180000,
      filePath: 'C:/Music/track_$i.flac',
      parentDir: 'C:/Music',
      codec: 'FLAC',
      sampleRateHz: 44100,
      bitDepth: 16,
      replayGainTrackDb: rgTrack,
    );

void main() {
  test('LrcParser parses synced timestamps and resolves active line', () {
    final lines = LrcParser.parse('[00:00.00] Intro\n[00:12.50] Verse\n[01:02.00] Chorus');
    expect(lines.length, 3);
    expect(LrcParser.activeIndex(lines, const Duration(seconds: 5)), 0);
    expect(LrcParser.activeIndex(lines, const Duration(seconds: 15)), 1);
    expect(LrcParser.activeIndex(lines, const Duration(minutes: 2)), 2);
  });

  test('AudioController shuffle pins current song and ReplayGain computes gain', () async {
    final songs = [for (var i = 0; i < 6; i++) _song(i, rgTrack: -6.0)];
    final engine = FakePlaybackEngine();
    final backend = FakeBackend(songs: songs);
    final controller = AudioController(engine: engine, backend: backend);
    await controller.initialize();

    await controller.playQueue(songs, startIndex: 2, shuffle: true);
    expect(controller.currentIndex, 0);
    expect(controller.currentSong?.id, 's2');
    expect(controller.queue.length, 6);

    await controller.setReplayGain(ReplayGainMode.track);
    final rg = controller.computeReplayGainLinear(songs.first);
    expect(rg, closeTo(0.501, 0.01));

    await controller.setVolume(1.0);
    await controller.setExclusiveMode(true);
    expect(controller.bitPerfectDiagnostics.allSoftwareConditionsMet, isFalse);

    await controller.setReplayGain(ReplayGainMode.off);
    expect(controller.bitPerfectDiagnostics.allSoftwareConditionsMet, isTrue);

    controller.dispose();
  });
}
