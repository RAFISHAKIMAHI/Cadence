// Adapted from Mornye (https://github.com/mornyeapp/Mornye)
// lib/services/media_kit_playback_deck.dart
// Copyright 2026 zarzet
// SPDX-License-Identifier: LGPL-3.0-only

import 'dart:async';
import 'dart:convert';
import 'dart:io';
import 'dart:math' as math;

import 'package:ffi/ffi.dart';
import 'package:media_kit/media_kit.dart';
import 'package:path/path.dart' as p;

import 'mpv_audio_filter_chain.dart';
import 'playback_engine.dart';

/// libmpv-backed [PlaybackEngine] adapted from Mornye's `MediaKitPlaybackDeck`.
///
/// Key desktop capabilities:
/// - Baseline LGPL `libmpv-2.dll` audio decoding (MP3, FLAC, WAV, AAC, ALAC, OGG, Opus, etc.)
/// - Gapless next-track pre-queueing via `gapless-audio=weak` + `onLoadHooks`,
///   draining back to `no` once playback hands off.
/// - WASAPI shared and exclusive mode with stall detection (3s / 6 checks) and
///   automatic fallback to shared mode per refused endpoint.
/// - Output device enumeration & live switching (`audio-device-list` + `ao-reload`).
/// - Cubic volume curve with ReplayGain linear gain + EQ preamp fallback headroom.
/// - 10-band libavfilter equalizer graph with Nyquist frequency clamping.
class MediaKitPlaybackEngine implements PlaybackEngine {
  MediaKitPlaybackEngine({bool headlessNullAudio = false})
      : _headlessNullAudio = headlessNullAudio;

  final bool _headlessNullAudio;
  NativePlayer? _player;
  final List<StreamSubscription<dynamic>> _subs = [];

  final _stateController = StreamController<PlaybackEngineState>.broadcast();
  final _positionController = StreamController<Duration>.broadcast();
  final _durationController = StreamController<Duration>.broadcast();
  final _completedController = StreamController<void>.broadcast();
  final _streamInfoController = StreamController<AudioStreamInfo>.broadcast();
  final _exclusiveController = StreamController<ExclusiveOutputStatus>.broadcast();
  final _errorController = StreamController<String>.broadcast();

  PlaybackEngineState _state = PlaybackEngineState.stopped;
  Duration _position = Duration.zero;
  Duration _duration = Duration.zero;
  AudioStreamInfo _streamInfo = const AudioStreamInfo();
  ExclusiveOutputStatus _exclusiveStatus = ExclusiveOutputStatus.off;

  bool _initialized = false;
  bool _disposed = false;
  bool _gaplessEnabled = true;
  bool _exclusiveRequested = false;
  bool _exclusiveActive = false;
  String _selectedDevice = 'auto';
  String? _currentSource;
  String? _refusedDevice;

  double _userVolume = 1.0; // 0..1
  double _trackGain = 1.0; // ReplayGain linear multiplier
  double _chainGainDb = 0.0; // Preamp fallback when lavfi volume filter missing
  double _speed = 1.0;
  bool _keepPitch = true;
  EqualizerSettings _eqSettings = const EqualizerSettings();
  final Set<String> _missingFilters = {};

  ({int index, void Function() onStarted})? _nextHook;
  int _playlistGeneration = 0;
  Future<void> _playlistWrite = Future.value();

  Timer? _stallTimer;
  Duration? _stallPosition;
  int _stillChecks = 0;
  int _loadToken = 0;

  @override
  Stream<PlaybackEngineState> get stateStream => _stateController.stream;
  @override
  Stream<Duration> get positionStream => _positionController.stream;
  @override
  Stream<Duration> get durationStream => _durationController.stream;
  @override
  Stream<void> get completedStream => _completedController.stream;
  @override
  Stream<AudioStreamInfo> get streamInfoStream => _streamInfoController.stream;
  @override
  Stream<ExclusiveOutputStatus> get exclusiveStatusStream => _exclusiveController.stream;
  @override
  Stream<String> get errorStream => _errorController.stream;

  @override
  PlaybackEngineState get state => _state;
  @override
  Duration get position => _position;
  @override
  Duration get duration => _duration;
  @override
  AudioStreamInfo get streamInfo => _streamInfo;
  @override
  ExclusiveOutputStatus get exclusiveStatus => _exclusiveStatus;
  @override
  bool get isExclusiveActive => _exclusiveActive;

  /// mpv's volume scale is cubic: `100 * cbrt(linear)`.
  double get _mpvVolume {
    final linear = _userVolume.clamp(0.0, 1.0) *
        _trackGain.clamp(0.0, 4.0) *
        math.pow(10, _chainGainDb / 20);
    return 100.0 * math.pow(linear.clamp(0.0, 4.0), 1.0 / 3.0).toDouble();
  }

  void _setState(PlaybackEngineState next) {
    if (_state == next) return;
    _state = next;
    _syncStallWatch();
    if (!_disposed) _stateController.add(next);
  }

  void _setExclusiveStatus(ExclusiveOutputStatus next) {
    if (_exclusiveStatus == next) return;
    _exclusiveStatus = next;
    if (!_disposed) _exclusiveController.add(next);
  }

  @override
  Future<void> initialize() async {
    if (_initialized || _disposed) return;
    String? explicitLibmpv;
    if (Platform.isWindows) {
      final adjacent = p.join(p.dirname(Platform.resolvedExecutable), 'libmpv-2.dll');
      if (File(adjacent).existsSync()) {
        explicitLibmpv = adjacent;
      }
    }
    MediaKit.ensureInitialized(libmpv: explicitLibmpv);

    final player = NativePlayer(
      configuration: const PlayerConfiguration(
        title: 'Cadence',
        logLevel: MPVLogLevel.v,
      ),
    );
    _player = player;
    player.onLoadHooks.add(_onLoadHook);

    await Future.wait([
      _setProp('audio-client-name', 'Cadence'),
      _setProp('cache-on-disk', 'no'),
      _setProp('sub-auto', 'no'),
      _setProp('vid', 'no'),
      _setProp('gapless-audio', 'no'),
      _setProp('volume-max', '200'),
      if (_headlessNullAudio) _setProp('ao', 'null'),
    ]);

    _subs.add(
      player.stream.position.listen((pos) {
        _position = pos;
        if (!_disposed) _positionController.add(pos);
      }),
    );
    _subs.add(
      player.stream.duration.listen((dur) {
        if (dur > Duration.zero) {
          _duration = dur;
          if (!_disposed) _durationController.add(dur);
        }
      }),
    );
    _subs.add(
      player.stream.completed.listen((done) {
        if (done && _state != PlaybackEngineState.stopped) {
          _setState(PlaybackEngineState.completed);
          if (!_disposed) _completedController.add(null);
        }
      }),
    );
    _subs.add(
      player.stream.playing.listen((isPlaying) {
        if (_state == PlaybackEngineState.stopped) return;
        if (isPlaying) {
          _setState(PlaybackEngineState.playing);
        } else if (_state == PlaybackEngineState.playing) {
          _setState(PlaybackEngineState.paused);
        }
      }),
    );
    _subs.add(
      player.stream.audioParams.listen((params) {
        final prevRate = _streamInfo.sourceSampleRate;
        _streamInfo = AudioStreamInfo(
          sourceSampleRate: params.sampleRate,
          outputSampleRate: _streamInfo.outputSampleRate,
          sourceFormat: params.format,
          outputFormat: _streamInfo.outputFormat,
          channels: params.channels,
          audioOutputDriver: _streamInfo.audioOutputDriver,
        );
        if (!_disposed) _streamInfoController.add(_streamInfo);
        unawaited(_refreshOutputAudioParams());
        if (params.sampleRate != null && params.sampleRate != prevRate && _eqSettings.enabled) {
          unawaited(_applyEqualizerNow());
        }
      }),
    );
    _subs.add(
      player.stream.log.listen((log) {
        if (log.level == 'error') {
          final msg = '[${log.prefix}] ${log.text}';
          if (log.prefix.startsWith('ao') && _exclusiveActive) {
            unawaited(_fallBackToShared('Output device refused exclusive mode: ${log.text}'));
            return;
          }
          if (!_disposed) _errorController.add(msg);
        } else if (log.level == 'warn' && log.prefix.startsWith('ao')) {
          if (log.text.toLowerCase().contains('exclusive') && _exclusiveActive) {
            unawaited(_fallBackToShared('Exclusive mode warning: ${log.text}'));
          }
        }
      }),
    );

    _initialized = true;
    await _applyVolumeNow();
  }

  Future<void> _onLoadHook() async {
    final hook = _nextHook;
    if (hook == null) return;
    final generation = _playlistGeneration;
    final posStr = await _getProp('playlist-pos');
    final index = int.tryParse(posStr);
    if (generation != _playlistGeneration || hook != _nextHook || index != hook.index) {
      return;
    }
    _nextHook = null;
    await _setProp('volume', _mpvVolume.toString());
    hook.onStarted();
    unawaited(_drainGaplessOnceStarted(generation));
  }

  Future<void> _drainGaplessOnceStarted(int generation) async {
    final watch = Stopwatch()..start();
    var delayMs = 20;
    while (watch.elapsed < const Duration(seconds: 10)) {
      if (_disposed || generation != _playlistGeneration) return;
      final seeking = await _getProp('seeking');
      if (seeking == 'no') break;
      await Future<void>.delayed(Duration(milliseconds: delayMs));
      if (delayMs < 40) delayMs = math.min(40, delayMs * 2);
    }
    if (_disposed || generation != _playlistGeneration) return;
    await _setProp('gapless-audio', 'no');
  }

  Future<void> _refreshOutputAudioParams() async {
    final raw = await _getProp('audio-out-params');
    final driver = await _getProp('current-ao');
    int? outRate;
    String? outFormat;
    if (raw.isNotEmpty) {
      try {
        final decoded = jsonDecode(raw);
        if (decoded is Map<String, dynamic>) {
          outRate = (decoded['samplerate'] as num?)?.toInt();
          outFormat = decoded['format']?.toString();
        }
      } catch (_) {}
    }
    _streamInfo = AudioStreamInfo(
      sourceSampleRate: _streamInfo.sourceSampleRate,
      outputSampleRate: outRate ?? _streamInfo.sourceSampleRate,
      sourceFormat: _streamInfo.sourceFormat,
      outputFormat: outFormat ?? _streamInfo.sourceFormat,
      channels: _streamInfo.channels,
      audioOutputDriver: driver.isEmpty ? null : driver,
    );
    if (!_disposed) _streamInfoController.add(_streamInfo);
  }

  Future<int> _setProp(String name, String value) async {
    final player = _player;
    if (player == null || _disposed) return -1;
    await player.waitForPlayerInitialization;
    if (player.disposed) return -1;
    final nativeName = name.toNativeUtf8();
    final nativeValue = value.toNativeUtf8();
    try {
      return player.mpv.mpv_set_property_string(
        player.ctx,
        nativeName.cast(),
        nativeValue.cast(),
      );
    } finally {
      calloc.free(nativeName);
      calloc.free(nativeValue);
    }
  }

  Future<String> _getProp(String name) async {
    final player = _player;
    if (player == null || _disposed) return '';
    try {
      return await player.getProperty(name);
    } catch (_) {
      return '';
    }
  }

  Future<void> _applyVolumeNow() async {
    await _setProp('volume', _mpvVolume.toStringAsFixed(2));
  }

  Future<void> _applyEqualizerNow() async {
    final chain = MpvAudioFilterChain.fromEqualizer(
      _eqSettings,
      sampleRate: _streamInfo.sourceSampleRate,
      unavailable: _missingFilters,
    );
    _chainGainDb = chain.volumeGainDb;
    await _applyVolumeNow();
    final rc = await _setProp('af', chain.spec);
    if (rc < 0 && _eqSettings.enabled) {
      // Probe optional filters once and rebuild without missing ones
      for (final opt in MpvAudioFilterChain.optionalFilters) {
        if (!_missingFilters.contains(opt)) {
          _missingFilters.add(opt);
        }
      }
      final fallback = MpvAudioFilterChain.fromEqualizer(
        _eqSettings,
        sampleRate: _streamInfo.sourceSampleRate,
        unavailable: _missingFilters,
      );
      _chainGainDb = fallback.volumeGainDb;
      await _applyVolumeNow();
      await _setProp('af', fallback.spec);
    }
  }

  @override
  Future<void> open(
    String filePath, {
    double linearGain = 1.0,
    bool autoPlay = true,
  }) async {
    await initialize();
    final player = _player;
    if (player == null || _disposed) return;

    _loadToken++;
    _currentSource = filePath;
    _trackGain = linearGain;
    _position = Duration.zero;
    _duration = Duration.zero;
    await clearNextSource();

    // Re-attempt exclusive mode only if requested and not refused on current device
    final wantsExclusive = _exclusiveRequested && !_headlessNullAudio &&
        _refusedDevice != _selectedDevice;
    await _setProp('audio-exclusive', wantsExclusive ? 'yes' : 'no');
    _exclusiveActive = wantsExclusive;
    _setExclusiveStatus(
      wantsExclusive
          ? ExclusiveOutputStatus.active
          : (_exclusiveRequested ? ExclusiveOutputStatus.unavailable : ExclusiveOutputStatus.off),
    );

    await _applyVolumeNow();
    await _setProp('audio-pitch-correction', _keepPitch ? 'yes' : 'no');
    await player.setRate(_speed);
    await player.open(Media(filePath), play: autoPlay);
    _setState(autoPlay ? PlaybackEngineState.playing : PlaybackEngineState.paused);
    unawaited(_refreshOutputAudioParams());
  }

  @override
  Future<void> play() async {
    final player = _player;
    if (player == null || _disposed) return;
    await player.play();
    _setState(PlaybackEngineState.playing);
  }

  @override
  Future<void> pause() async {
    final player = _player;
    if (player == null || _disposed) return;
    await player.pause();
    _setState(PlaybackEngineState.paused);
  }

  @override
  Future<void> stop() async {
    final player = _player;
    if (player == null || _disposed) return;
    await clearNextSource();
    await player.stop();
    _position = Duration.zero;
    _setState(PlaybackEngineState.stopped);
  }

  @override
  Future<void> seek(Duration position) async {
    final player = _player;
    if (player == null || _disposed) return;
    final target = position < Duration.zero ? Duration.zero : position;
    _position = target;
    await player.seek(target);
    if (!_disposed) _positionController.add(target);
  }

  @override
  Future<void> setVolume(double volume) async {
    _userVolume = volume.clamp(0.0, 1.0);
    await _applyVolumeNow();
  }

  @override
  Future<void> setTrackGain(double linearGain) async {
    _trackGain = linearGain.clamp(0.0, 4.0);
    await _applyVolumeNow();
  }

  @override
  Future<void> setSpeed(double speed, {bool keepPitch = true}) async {
    _speed = speed.clamp(0.25, 3.0);
    _keepPitch = keepPitch;
    final player = _player;
    if (player == null || _disposed) return;
    await _setProp('audio-pitch-correction', _keepPitch ? 'yes' : 'no');
    await player.setRate(_speed);
  }

  @override
  Future<void> setEqualizer(EqualizerSettings settings) async {
    _eqSettings = settings;
    if (!_initialized || _disposed) return;
    await _applyEqualizerNow();
  }

  @override
  Future<void> setGaplessEnabled(bool enabled) async {
    _gaplessEnabled = enabled;
    if (!enabled) await clearNextSource();
  }

  @override
  Future<bool> queueNextSource(
    String filePath, {
    double linearGain = 1.0,
    required void Function() onStarted,
  }) async {
    final player = _player;
    if (!_gaplessEnabled || player == null || _disposed) return false;
    final generation = ++_playlistGeneration;
    final op = _playlistWrite.then((_) async {
      if (_disposed || generation != _playlistGeneration) return false;
      final rc = await _setProp('gapless-audio', 'weak');
      if (rc < 0) return false;
      await _trimUpcomingPlaylist(player);
      if (_disposed || generation != _playlistGeneration) return false;
      _nextHook = (
        index: player.state.playlist.medias.length,
        onStarted: () {
          _currentSource = filePath;
          _trackGain = linearGain;
          onStarted();
        },
      );
      await player.add(Media(filePath));
      return true;
    });
    _playlistWrite = op.then((_) {}, onError: (Object _) {});
    return op;
  }

  Future<void> _trimUpcomingPlaylist(NativePlayer player) async {
    final currentPos = int.tryParse(await _getProp('playlist-pos')) ?? 0;
    while (player.state.playlist.medias.length > currentPos + 1) {
      await player.remove(player.state.playlist.medias.length - 1);
    }
    while ((int.tryParse(await _getProp('playlist-pos')) ?? 0) > 0) {
      await player.remove(0);
    }
  }

  @override
  Future<void> clearNextSource() async {
    _playlistGeneration++;
    _nextHook = null;
    final player = _player;
    if (player == null || _disposed) return;
    final op = _playlistWrite.then((_) async {
      if (_disposed) return;
      await _trimUpcomingPlaylist(player);
      await _setProp('gapless-audio', 'no');
    });
    _playlistWrite = op.catchError((Object _) {});
    await op;
  }

  @override
  Future<List<AudioOutputDevice>> listOutputDevices() async {
    await initialize();
    final raw = await _getProp('audio-device-list');
    if (raw.isEmpty) return const [AudioOutputDevice.auto];
    try {
      final list = jsonDecode(raw) as List<dynamic>;
      final devices = <AudioOutputDevice>[];
      for (final item in list) {
        if (item is Map<String, dynamic>) {
          final name = item['name']?.toString() ?? '';
          final desc = item['description']?.toString() ?? name;
          if (name.isNotEmpty) {
            devices.add(AudioOutputDevice(name: name, description: desc));
          }
        }
      }
      return devices.isEmpty ? const [AudioOutputDevice.auto] : devices;
    } catch (_) {
      return const [AudioOutputDevice.auto];
    }
  }

  @override
  Future<void> setOutputDevice(String deviceName) async {
    _selectedDevice = deviceName.isEmpty ? 'auto' : deviceName;
    if (_refusedDevice != _selectedDevice && _exclusiveRequested) {
      _refusedDevice = null;
    }
    await initialize();
    await _setProp('audio-device', _selectedDevice);
    if (_state != PlaybackEngineState.stopped) {
      await _player?.command(const ['ao-reload']);
    }
    unawaited(_refreshOutputAudioParams());
  }

  @override
  Future<void> setExclusiveMode(bool enabled, {bool reload = true}) async {
    _exclusiveRequested = enabled;
    if (!enabled) {
      _exclusiveActive = false;
      _refusedDevice = null;
      _setExclusiveStatus(ExclusiveOutputStatus.off);
      await _setProp('audio-exclusive', 'no');
      if (reload && _state != PlaybackEngineState.stopped) {
        await _player?.command(const ['ao-reload']);
      }
      unawaited(_refreshOutputAudioParams());
      return;
    }
    _refusedDevice = null;
    if (_headlessNullAudio) {
      _exclusiveActive = false;
      _setExclusiveStatus(ExclusiveOutputStatus.unavailable);
      return;
    }
    _setExclusiveStatus(ExclusiveOutputStatus.pending);
    final rc = await _setProp('audio-exclusive', 'yes');
    if (rc < 0) {
      _exclusiveActive = false;
      _setExclusiveStatus(ExclusiveOutputStatus.unavailable);
      return;
    }
    _exclusiveActive = true;
    _setExclusiveStatus(ExclusiveOutputStatus.active);
    if (reload && _state != PlaybackEngineState.stopped) {
      await _player?.command(const ['ao-reload']);
      _syncStallWatch();
    }
    unawaited(_refreshOutputAudioParams());
  }

  void _syncStallWatch() {
    _stallTimer?.cancel();
    _stallTimer = null;
    _stallPosition = null;
    _stillChecks = 0;
    if (_disposed || !_exclusiveActive || _state != PlaybackEngineState.playing) {
      return;
    }
    // Some Windows drivers accept an exclusive stream and never advance it.
    // Check 6 times over 3 seconds and fall back cleanly to shared mode.
    _stallTimer = Timer.periodic(const Duration(milliseconds: 500), (_) {
      if (_disposed || !_exclusiveActive || _state != PlaybackEngineState.playing) {
        _stallTimer?.cancel();
        return;
      }
      if (_stallPosition == _position) {
        _stillChecks++;
        if (_stillChecks >= 6) {
          _stallTimer?.cancel();
          unawaited(_fallBackToShared('Output stalled in WASAPI exclusive mode; switched back to shared mode.'));
        }
      } else {
        _stallPosition = _position;
        _stillChecks = 0;
      }
    });
  }

  Future<void> _fallBackToShared(String reason) async {
    if (_disposed || !_exclusiveActive) return;
    final token = _loadToken;
    final source = _currentSource;
    final resumeAt = _position;
    final wasPlaying = _state == PlaybackEngineState.playing;

    _exclusiveActive = false;
    _refusedDevice = _selectedDevice;
    _setExclusiveStatus(ExclusiveOutputStatus.unavailable);
    if (!_disposed) _errorController.add(reason);

    await _setProp('audio-exclusive', 'no');
    if (_disposed || token != _loadToken || source == null) return;
    await _player?.open(Media(source), play: false);
    if (resumeAt > Duration.zero) {
      await _player?.seek(resumeAt);
    }
    if (wasPlaying) {
      await _player?.play();
    }
    unawaited(_refreshOutputAudioParams());
  }

  @override
  Future<void> dispose() async {
    if (_disposed) return;
    _disposed = true;
    _stallTimer?.cancel();
    for (final s in _subs) {
      await s.cancel();
    }
    _subs.clear();
    _player?.onLoadHooks.remove(_onLoadHook);
    await _player?.dispose();
    await _stateController.close();
    await _positionController.close();
    await _durationController.close();
    await _completedController.close();
    await _streamInfoController.close();
    await _exclusiveController.close();
    await _errorController.close();
  }
}
