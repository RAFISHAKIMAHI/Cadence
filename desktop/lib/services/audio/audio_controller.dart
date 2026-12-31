import 'dart:async';
import 'dart:math' as math;

import 'package:flutter/foundation.dart';

import '../../models/library_models.dart';
import '../backend/library_backend.dart';
import 'lrc_parser.dart';
import 'playback_engine.dart';

class AudioController extends ChangeNotifier {
  AudioController({
    required this.engine,
    required this.backend,
    this.onTrackChanged,
    this.onPlaybackStateChanged,
    this.onPositionChanged,
  }) {
    _bindEngineStreams();
  }

  final PlaybackEngine engine;
  final LibraryBackend backend;
  final void Function(Song? song)? onTrackChanged;
  final void Function(bool isPlaying, bool hasTrack)? onPlaybackStateChanged;
  final void Function(Duration pos, Duration dur)? onPositionChanged;

  final List<StreamSubscription<dynamic>> _subs = [];
  final math.Random _rng = math.Random();

  // Queue state
  List<Song> _originalQueue = [];
  List<Song> _activeQueue = [];
  int _currentIndex = -1;
  bool _shuffle = false;
  RepeatMode _repeatMode = RepeatMode.off;

  // Playback state
  PlaybackEngineState _state = PlaybackEngineState.stopped;
  Duration _position = Duration.zero;
  Duration _duration = Duration.zero;
  double _volume = 0.85;
  bool _muted = false;
  double _preMuteVolume = 0.85;
  double _speed = 1.0;
  bool _keepPitch = true;
  bool _gaplessEnabled = true;
  ReplayGainMode _replayGainMode = ReplayGainMode.off;
  double _replayGainPreampDb = 0.0;
  EqualizerSettings _equalizer = const EqualizerSettings();

  // Device & exclusive state
  List<AudioOutputDevice> _outputDevices = const [AudioOutputDevice.auto];
  String _selectedDevice = 'auto';
  bool _exclusiveRequested = false;
  ExclusiveOutputStatus _exclusiveStatus = ExclusiveOutputStatus.off;
  AudioStreamInfo _streamInfo = const AudioStreamInfo();
  String? _lastError;

  // Lyrics & engagement
  LyricsResult? _lyrics;
  List<LrcLine> _parsedLrc = const [];
  bool _recordedPlayForCurrent = false;
  Timer? _sessionSaveTimer;
  String? _queuedNextSongId;

  // Getters
  List<Song> get queue => List.unmodifiable(_activeQueue);
  int get currentIndex => _currentIndex;
  Song? get currentSong =>
      (_currentIndex >= 0 && _currentIndex < _activeQueue.length)
          ? _activeQueue[_currentIndex]
          : null;
  bool get hasTrack => currentSong != null;
  bool get isPlaying => _state == PlaybackEngineState.playing;
  PlaybackEngineState get state => _state;
  bool get shuffle => _shuffle;
  RepeatMode get repeatMode => _repeatMode;
  Duration get position => _position;
  Duration get duration =>
      _duration > Duration.zero ? _duration : (currentSong?.duration ?? Duration.zero);
  double get volume => _muted ? 0.0 : _volume;
  double get unmutedVolume => _volume;
  bool get isMuted => _muted;
  double get speed => _speed;
  bool get keepPitch => _keepPitch;
  bool get gaplessEnabled => _gaplessEnabled;
  ReplayGainMode get replayGainMode => _replayGainMode;
  double get replayGainPreampDb => _replayGainPreampDb;
  EqualizerSettings get equalizer => _equalizer;
  List<AudioOutputDevice> get outputDevices => _outputDevices;
  String get selectedDevice => _selectedDevice;
  bool get exclusiveRequested => _exclusiveRequested;
  ExclusiveOutputStatus get exclusiveStatus => _exclusiveStatus;
  AudioStreamInfo get streamInfo => _streamInfo;
  String? get lastError => _lastError;
  LyricsResult? get lyrics => _lyrics;
  List<LrcLine> get parsedLrc => _parsedLrc;
  int get activeLyricIndex => LrcParser.activeIndex(_parsedLrc, _position);

  bool get canSkipPrevious =>
      _activeQueue.isNotEmpty &&
      (_currentIndex > 0 || _repeatMode == RepeatMode.all || _position > const Duration(seconds: 3));
  bool get canSkipNext =>
      _activeQueue.isNotEmpty &&
      (_currentIndex + 1 < _activeQueue.length || _repeatMode == RepeatMode.all);

  BitPerfectDiagnostics get bitPerfectDiagnostics => BitPerfectDiagnostics(
        exclusiveRequested: _exclusiveRequested,
        exclusiveActive: engine.isExclusiveActive,
        volumeUnity: !_muted && (_volume - 1.0).abs() < 0.005,
        equalizerOff: _equalizer.isNeutral,
        replayGainOff: _replayGainMode == ReplayGainMode.off,
        speedNormal: (_speed - 1.0).abs() < 0.005,
        pitchNormal: true,
        sampleRatesMatch: _streamInfo.sampleRatesMatch,
        streamInfo: _streamInfo,
      );

  void _bindEngineStreams() {
    _subs.add(engine.stateStream.listen((s) {
      _state = s;
      onPlaybackStateChanged?.call(isPlaying, hasTrack);
      notifyListeners();
    }));
    _subs.add(engine.positionStream.listen((pos) {
      _position = pos;
      onPositionChanged?.call(pos, duration);
      _maybeRecordEngagement(pos);
      notifyListeners();
    }));
    _subs.add(engine.durationStream.listen((dur) {
      _duration = dur;
      onPositionChanged?.call(_position, duration);
      notifyListeners();
    }));
    _subs.add(engine.completedStream.listen((_) {
      unawaited(_handleTrackCompleted());
    }));
    _subs.add(engine.streamInfoStream.listen((info) {
      _streamInfo = info;
      notifyListeners();
    }));
    _subs.add(engine.exclusiveStatusStream.listen((st) {
      _exclusiveStatus = st;
      notifyListeners();
    }));
    _subs.add(engine.errorStream.listen((err) {
      _lastError = err;
      notifyListeners();
    }));
  }

  void clearError() {
    _lastError = null;
    notifyListeners();
  }

  Future<void> initialize({Map<String, dynamic>? savedSettings}) async {
    await engine.initialize();
    if (savedSettings != null) {
      _volume = (savedSettings['volume'] as num?)?.toDouble().clamp(0.0, 1.0) ?? _volume;
      _speed = (savedSettings['speed'] as num?)?.toDouble().clamp(0.25, 3.0) ?? 1.0;
      _keepPitch = savedSettings['keep_pitch'] as bool? ?? true;
      _gaplessEnabled = savedSettings['gapless'] as bool? ?? true;
      _replayGainPreampDb =
          (savedSettings['replaygain_preamp_db'] as num?)?.toDouble() ?? 0.0;
      _replayGainMode = switch (savedSettings['replaygain_mode']?.toString()) {
        'track' => ReplayGainMode.track,
        'album' => ReplayGainMode.album,
        _ => ReplayGainMode.off,
      };
      _selectedDevice = savedSettings['output_device']?.toString() ?? 'auto';
      _exclusiveRequested = savedSettings['wasapi_exclusive'] as bool? ?? false;
      if (savedSettings['equalizer'] is Map<String, dynamic>) {
        _equalizer =
            EqualizerSettings.fromJson(savedSettings['equalizer'] as Map<String, dynamic>);
      }
    }
    await engine.setVolume(_muted ? 0.0 : _volume);
    await engine.setSpeed(_speed, keepPitch: _keepPitch);
    await engine.setGaplessEnabled(_gaplessEnabled);
    await engine.setEqualizer(_equalizer);
    if (_selectedDevice != 'auto') {
      await engine.setOutputDevice(_selectedDevice);
    }
    if (_exclusiveRequested) {
      await engine.setExclusiveMode(true, reload: false);
    }
    await refreshOutputDevices();
    notifyListeners();
  }

  Future<void> refreshOutputDevices() async {
    try {
      _outputDevices = await engine.listOutputDevices();
      notifyListeners();
    } catch (_) {}
  }

  Future<void> restoreSession(List<Song> allSongs) async {
    if (!backend.isAvailable || allSongs.isEmpty) return;
    final session = await backend.loadPlaybackSession();
    if (session == null || session.queueSongIds.isEmpty) return;
    final byId = {for (final s in allSongs) s.id: s};
    final restored = session.queueSongIds.map((id) => byId[id]).whereType<Song>().toList();
    if (restored.isEmpty) return;

    _originalQueue = List.of(restored);
    _activeQueue = List.of(restored);
    _shuffle = session.shuffle;
    _repeatMode = switch (session.repeatMode) {
      'all' => RepeatMode.all,
      'one' => RepeatMode.one,
      _ => RepeatMode.off,
    };
    _currentIndex = session.currentIndex.clamp(0, restored.length - 1);
    _position = Duration(milliseconds: session.positionMs);
    onTrackChanged?.call(currentSong);
    unawaited(_loadLyricsForCurrent());
    notifyListeners();
  }

  void _scheduleSaveSession() {
    _sessionSaveTimer?.cancel();
    _sessionSaveTimer = Timer(const Duration(milliseconds: 800), () {
      if (!backend.isAvailable) return;
      unawaited(
        backend.savePlaybackSession(
          PlaybackSession(
            queueSongIds: _activeQueue.map((s) => s.id).toList(),
            currentIndex: _currentIndex,
            positionMs: _position.inMilliseconds,
            shuffle: _shuffle,
            repeatMode: _repeatMode.name,
          ),
        ),
      );
    });
  }

  double computeReplayGainLinear(Song song) {
    if (_replayGainMode == ReplayGainMode.off) return 1.0;
    double? db;
    double? peak;
    if (_replayGainMode == ReplayGainMode.album) {
      db = song.replayGainAlbumDb ?? song.replayGainTrackDb;
      peak = song.replayGainAlbumPeak ?? song.replayGainTrackPeak;
    } else {
      db = song.replayGainTrackDb ?? song.replayGainAlbumDb;
      peak = song.replayGainTrackPeak ?? song.replayGainAlbumPeak;
    }
    final totalDb = (db ?? 0.0) + _replayGainPreampDb;
    var linear = math.pow(10.0, totalDb / 20.0).toDouble();
    if (peak != null && peak > 0 && linear * peak > 1.0) {
      linear = 1.0 / peak;
    }
    return linear.clamp(0.05, 4.0);
  }

  List<Song> _fisherYatesShuffle(List<Song> input, {Song? pinFirst}) {
    final copy = List<Song>.from(input);
    if (pinFirst != null) {
      copy.removeWhere((s) => s.id == pinFirst.id);
    }
    for (var i = copy.length - 1; i > 0; i--) {
      final j = _rng.nextInt(i + 1);
      final tmp = copy[i];
      copy[i] = copy[j];
      copy[j] = tmp;
    }
    if (pinFirst != null) {
      copy.insert(0, pinFirst);
    }
    return copy;
  }

  Future<void> playQueue(List<Song> songs, {int startIndex = 0, bool shuffle = false}) async {
    if (songs.isEmpty) return;
    final clampedIndex = startIndex.clamp(0, songs.length - 1);
    final chosen = songs[clampedIndex];
    _originalQueue = List.of(songs);
    _shuffle = shuffle;
    if (shuffle) {
      _activeQueue = _fisherYatesShuffle(songs, pinFirst: chosen);
      _currentIndex = 0;
    } else {
      _activeQueue = List.of(songs);
      _currentIndex = clampedIndex;
    }
    await _playCurrent(autoPlay: true);
    _scheduleSaveSession();
  }

  Future<void> playSong(Song song) async {
    final existingIdx = _activeQueue.indexWhere((s) => s.id == song.id);
    if (existingIdx >= 0) {
      _currentIndex = existingIdx;
      await _playCurrent(autoPlay: true);
    } else {
      await playQueue([song], startIndex: 0);
    }
    _scheduleSaveSession();
  }

  void addToQueue(Song song, {bool playNext = false}) {
    if (_activeQueue.isEmpty) {
      unawaited(playQueue([song]));
      return;
    }
    if (playNext && _currentIndex >= 0) {
      final insertIdx = (_currentIndex + 1).clamp(0, _activeQueue.length);
      _activeQueue.insert(insertIdx, song);
      _originalQueue.add(song);
    } else {
      _activeQueue.add(song);
      _originalQueue.add(song);
    }
    unawaited(_syncGaplessNext());
    _scheduleSaveSession();
    notifyListeners();
  }

  void removeFromQueue(int index) {
    if (index < 0 || index >= _activeQueue.length) return;
    final removed = _activeQueue.removeAt(index);
    _originalQueue.removeWhere((s) => s.id == removed.id);
    if (index < _currentIndex) {
      _currentIndex--;
    } else if (index == _currentIndex) {
      if (_activeQueue.isEmpty) {
        _currentIndex = -1;
        unawaited(engine.stop());
        onTrackChanged?.call(null);
      } else {
        _currentIndex = _currentIndex.clamp(0, _activeQueue.length - 1);
        unawaited(_playCurrent(autoPlay: isPlaying));
      }
    }
    unawaited(_syncGaplessNext());
    _scheduleSaveSession();
    notifyListeners();
  }

  void reorderQueue(int oldIndex, int newIndex) {
    if (oldIndex < 0 || oldIndex >= _activeQueue.length) return;
    if (newIndex > oldIndex) newIndex--;
    newIndex = newIndex.clamp(0, _activeQueue.length - 1);
    final current = currentSong;
    final item = _activeQueue.removeAt(oldIndex);
    _activeQueue.insert(newIndex, item);
    if (current != null) {
      _currentIndex = _activeQueue.indexWhere((s) => s.id == current.id);
    }
    unawaited(_syncGaplessNext());
    _scheduleSaveSession();
    notifyListeners();
  }

  void clearQueue() {
    _activeQueue.clear();
    _originalQueue.clear();
    _currentIndex = -1;
    _lyrics = null;
    _parsedLrc = const [];
    unawaited(engine.stop());
    onTrackChanged?.call(null);
    _scheduleSaveSession();
    notifyListeners();
  }

  Future<void> jumpToQueueIndex(int index) async {
    if (index < 0 || index >= _activeQueue.length) return;
    _currentIndex = index;
    await _playCurrent(autoPlay: true);
    _scheduleSaveSession();
  }

  Future<void> _playCurrent({required bool autoPlay}) async {
    final song = currentSong;
    if (song == null) return;
    _recordedPlayForCurrent = false;
    _queuedNextSongId = null;
    _position = Duration.zero;
    _duration = song.duration;
    _lastError = null;
    onTrackChanged?.call(song);
    unawaited(_loadLyricsForCurrent());
    notifyListeners();

    try {
      await engine.open(
        song.filePath,
        linearGain: computeReplayGainLinear(song),
        autoPlay: autoPlay,
      );
      await _syncGaplessNext();
    } catch (e) {
      _lastError = 'Unable to play "${song.title}": $e';
      _state = PlaybackEngineState.error;
      notifyListeners();
    }
  }

  Future<void> _syncGaplessNext() async {
    if (!_gaplessEnabled || _activeQueue.isEmpty || _repeatMode == RepeatMode.one) {
      _queuedNextSongId = null;
      await engine.clearNextSource();
      return;
    }
    int nextIdx = _currentIndex + 1;
    if (nextIdx >= _activeQueue.length) {
      if (_repeatMode == RepeatMode.all && _activeQueue.length > 1) {
        nextIdx = 0;
      } else {
        _queuedNextSongId = null;
        await engine.clearNextSource();
        return;
      }
    }
    final nextSong = _activeQueue[nextIdx];
    if (_queuedNextSongId == nextSong.id) return;
    _queuedNextSongId = nextSong.id;
    await engine.queueNextSource(
      nextSong.filePath,
      linearGain: computeReplayGainLinear(nextSong),
      onStarted: () {
        _currentIndex = nextIdx;
        _recordedPlayForCurrent = false;
        _queuedNextSongId = null;
        _position = Duration.zero;
        _duration = nextSong.duration;
        onTrackChanged?.call(currentSong);
        unawaited(_loadLyricsForCurrent());
        unawaited(_syncGaplessNext());
        _scheduleSaveSession();
        notifyListeners();
      },
    );
  }

  Future<void> _handleTrackCompleted() async {
    if (_activeQueue.isEmpty) return;
    if (_repeatMode == RepeatMode.one) {
      await _playCurrent(autoPlay: true);
      return;
    }
    if (_currentIndex + 1 < _activeQueue.length) {
      _currentIndex++;
      await _playCurrent(autoPlay: true);
    } else if (_repeatMode == RepeatMode.all) {
      _currentIndex = 0;
      await _playCurrent(autoPlay: true);
    } else {
      await engine.pause();
      await engine.seek(Duration.zero);
    }
    _scheduleSaveSession();
  }

  Future<void> togglePlayPause() async {
    final song = currentSong;
    if (song == null) return;
    if (isPlaying) {
      await engine.pause();
    } else if (_state == PlaybackEngineState.stopped ||
        _state == PlaybackEngineState.completed) {
      await _playCurrent(autoPlay: true);
      if (_position > Duration.zero) {
        await engine.seek(_position);
      }
    } else {
      await engine.play();
    }
    _scheduleSaveSession();
  }

  Future<void> play() async {
    if (currentSong == null) return;
    if (_state == PlaybackEngineState.stopped) {
      await _playCurrent(autoPlay: true);
    } else {
      await engine.play();
    }
  }

  Future<void> pause() async => engine.pause();

  Future<void> stop() async {
    await engine.stop();
    _position = Duration.zero;
    notifyListeners();
  }

  Future<void> seek(Duration position) async {
    final clamped = position < Duration.zero
        ? Duration.zero
        : (duration > Duration.zero && position > duration ? duration : position);
    await engine.seek(clamped);
    _position = clamped;
    _scheduleSaveSession();
    notifyListeners();
  }

  Future<void> skipNext() async {
    if (_activeQueue.isEmpty) return;
    if (_currentIndex + 1 < _activeQueue.length) {
      _currentIndex++;
      await _playCurrent(autoPlay: true);
    } else if (_repeatMode == RepeatMode.all) {
      _currentIndex = 0;
      await _playCurrent(autoPlay: true);
    }
    _scheduleSaveSession();
  }

  Future<void> skipPrevious() async {
    if (_activeQueue.isEmpty) return;
    if (_position > const Duration(seconds: 3)) {
      await seek(Duration.zero);
      return;
    }
    if (_currentIndex > 0) {
      _currentIndex--;
      await _playCurrent(autoPlay: true);
    } else if (_repeatMode == RepeatMode.all) {
      _currentIndex = _activeQueue.length - 1;
      await _playCurrent(autoPlay: true);
    } else {
      await seek(Duration.zero);
    }
    _scheduleSaveSession();
  }

  void toggleShuffle() {
    final current = currentSong;
    _shuffle = !_shuffle;
    if (_shuffle) {
      _activeQueue = _fisherYatesShuffle(_originalQueue, pinFirst: current);
      _currentIndex = current == null ? -1 : 0;
    } else {
      _activeQueue = List.of(_originalQueue);
      _currentIndex = current == null
          ? -1
          : _activeQueue.indexWhere((s) => s.id == current.id).clamp(-1, _activeQueue.length - 1);
    }
    unawaited(_syncGaplessNext());
    _scheduleSaveSession();
    notifyListeners();
  }

  void cycleRepeatMode() {
    _repeatMode = switch (_repeatMode) {
      RepeatMode.off => RepeatMode.all,
      RepeatMode.all => RepeatMode.one,
      RepeatMode.one => RepeatMode.off,
    };
    unawaited(_syncGaplessNext());
    _scheduleSaveSession();
    notifyListeners();
  }

  Future<void> setVolume(double v) async {
    _volume = v.clamp(0.0, 1.0);
    _muted = _volume <= 0.001;
    await engine.setVolume(_muted ? 0.0 : _volume);
    if (backend.isAvailable) unawaited(backend.setSetting('volume', _volume));
    notifyListeners();
  }

  Future<void> toggleMute() async {
    if (_muted) {
      _muted = false;
      _volume = _preMuteVolume > 0.01 ? _preMuteVolume : 0.5;
    } else {
      _preMuteVolume = _volume;
      _muted = true;
    }
    await engine.setVolume(_muted ? 0.0 : _volume);
    notifyListeners();
  }

  Future<void> setSpeed(double s, {bool? keepPitch}) async {
    _speed = s.clamp(0.25, 3.0);
    if (keepPitch != null) _keepPitch = keepPitch;
    await engine.setSpeed(_speed, keepPitch: _keepPitch);
    if (backend.isAvailable) {
      unawaited(backend.setSetting('speed', _speed));
      unawaited(backend.setSetting('keep_pitch', _keepPitch));
    }
    notifyListeners();
  }

  Future<void> setGaplessEnabled(bool enabled) async {
    _gaplessEnabled = enabled;
    await engine.setGaplessEnabled(enabled);
    await _syncGaplessNext();
    if (backend.isAvailable) unawaited(backend.setSetting('gapless', enabled));
    notifyListeners();
  }

  Future<void> setReplayGain(ReplayGainMode mode, {double? preampDb}) async {
    _replayGainMode = mode;
    if (preampDb != null) _replayGainPreampDb = preampDb.clamp(-12.0, 12.0);
    final song = currentSong;
    if (song != null) {
      await engine.setTrackGain(computeReplayGainLinear(song));
    }
    if (backend.isAvailable) {
      unawaited(backend.setSetting('replaygain_mode', mode.name));
      unawaited(backend.setSetting('replaygain_preamp_db', _replayGainPreampDb));
    }
    notifyListeners();
  }

  Future<void> setEqualizer(EqualizerSettings next) async {
    _equalizer = next;
    await engine.setEqualizer(next);
    if (backend.isAvailable) {
      unawaited(backend.setSetting('equalizer', next.toJson()));
    }
    notifyListeners();
  }

  Future<void> setOutputDevice(String deviceName) async {
    _selectedDevice = deviceName;
    await engine.setOutputDevice(deviceName);
    if (backend.isAvailable) unawaited(backend.setSetting('output_device', deviceName));
    notifyListeners();
  }

  Future<void> setExclusiveMode(bool enabled) async {
    _exclusiveRequested = enabled;
    await engine.setExclusiveMode(enabled);
    if (backend.isAvailable) unawaited(backend.setSetting('wasapi_exclusive', enabled));
    notifyListeners();
  }

  void updateSongFavoriteLocal(String songId, bool isFavorite) {
    _originalQueue = _originalQueue
        .map((s) => s.id == songId ? s.copyWith(isFavorite: isFavorite) : s)
        .toList();
    _activeQueue = _activeQueue
        .map((s) => s.id == songId ? s.copyWith(isFavorite: isFavorite) : s)
        .toList();
    notifyListeners();
  }

  Future<void> _loadLyricsForCurrent() async {
    final song = currentSong;
    if (song == null || !backend.isAvailable) {
      _lyrics = null;
      _parsedLrc = const [];
      return;
    }
    try {
      final res = await backend.getLyrics(song.id);
      if (currentSong?.id != song.id) return;
      _lyrics = res;
      _parsedLrc = (res.isSynced && res.lyricsText != null)
          ? LrcParser.parse(res.lyricsText!)
          : const [];
      notifyListeners();
    } catch (_) {
      _lyrics = null;
      _parsedLrc = const [];
    }
  }

  void _maybeRecordEngagement(Duration pos) {
    final song = currentSong;
    if (song == null || _recordedPlayForCurrent || !backend.isAvailable) return;
    final dur = song.duration;
    final thresholdMs = dur.inMilliseconds > 0
        ? math.min(30000, dur.inMilliseconds ~/ 2)
        : 30000;
    if (pos.inMilliseconds >= thresholdMs) {
      _recordedPlayForCurrent = true;
      unawaited(backend.recordPlay(song.id, pos.inMilliseconds));
    }
  }

  @override
  void dispose() {
    _sessionSaveTimer?.cancel();
    for (final s in _subs) {
      s.cancel();
    }
    _subs.clear();
    unawaited(engine.dispose());
    super.dispose();
  }
}
