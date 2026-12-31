import 'package:flutter/foundation.dart';

enum PlaybackEngineState { stopped, playing, paused, completed, error }

enum RepeatMode { off, all, one }

enum ReplayGainMode { off, track, album }

enum ExclusiveOutputStatus { off, pending, active, unavailable }

@immutable
class AudioOutputDevice {
  const AudioOutputDevice({
    required this.name,
    required this.description,
  });

  final String name;
  final String description;

  static const auto = AudioOutputDevice(name: 'auto', description: 'System default');

  @override
  bool operator ==(Object other) =>
      other is AudioOutputDevice && other.name == name;

  @override
  int get hashCode => name.hashCode;
}

@immutable
class AudioStreamInfo {
  const AudioStreamInfo({
    this.sourceSampleRate,
    this.outputSampleRate,
    this.sourceFormat,
    this.outputFormat,
    this.channels,
    this.audioOutputDriver,
  });

  final int? sourceSampleRate;
  final int? outputSampleRate;
  final String? sourceFormat;
  final String? outputFormat;
  final String? channels;
  final String? audioOutputDriver;

  bool get sampleRatesMatch =>
      sourceSampleRate != null &&
      outputSampleRate != null &&
      sourceSampleRate == outputSampleRate;
}

@immutable
class BitPerfectDiagnostics {
  const BitPerfectDiagnostics({
    required this.exclusiveRequested,
    required this.exclusiveActive,
    required this.volumeUnity,
    required this.equalizerOff,
    required this.replayGainOff,
    required this.speedNormal,
    required this.pitchNormal,
    required this.sampleRatesMatch,
    required this.streamInfo,
  });

  final bool exclusiveRequested;
  final bool exclusiveActive;
  final bool volumeUnity;
  final bool equalizerOff;
  final bool replayGainOff;
  final bool speedNormal;
  final bool pitchNormal;
  final bool sampleRatesMatch;
  final AudioStreamInfo streamInfo;

  /// True only when every observable software condition is satisfied.
  /// Physical DAC verification is still required to confirm end-to-end
  /// bit-perfect delivery through hardware and Windows drivers.
  bool get allSoftwareConditionsMet =>
      exclusiveRequested &&
      exclusiveActive &&
      volumeUnity &&
      equalizerOff &&
      replayGainOff &&
      speedNormal &&
      pitchNormal &&
      sampleRatesMatch;

  List<String> get blockers {
    final out = <String>[];
    if (!exclusiveRequested) out.add('WASAPI exclusive mode is turned off');
    if (exclusiveRequested && !exclusiveActive) {
      out.add('Exclusive mode is not currently active on this output device');
    }
    if (!volumeUnity) out.add('In-app volume is not at 100%');
    if (!equalizerOff) out.add('Equalizer DSP is enabled');
    if (!replayGainOff) out.add('ReplayGain normalization is enabled');
    if (!speedNormal) out.add('Playback speed is not 1.0x');
    if (!pitchNormal) out.add('Pitch shift is active');
    if (!sampleRatesMatch) {
      out.add('Source and output sample rates differ or are not yet reported');
    }
    return out;
  }
}

/// Cadence's 10-band graphic equalizer preset definitions
/// (matching app/src/main/java/.../data/equalizer/EqualizerPreset.kt).
@immutable
class EqualizerPreset {
  const EqualizerPreset({
    required this.name,
    required this.displayName,
    required this.bandLevels,
    this.isCustom = false,
  });

  final String name;
  final String displayName;
  final List<double> bandLevels;
  final bool isCustom;

  static const List<int> bandFrequenciesHz = [
    31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000,
  ];
  static const List<String> bandLabels = [
    '31Hz', '62Hz', '125Hz', '250Hz', '500Hz', '1kHz', '2kHz', '4kHz', '8kHz', '16kHz',
  ];

  static const flat = EqualizerPreset(
    name: 'flat',
    displayName: 'FLAT',
    bandLevels: [0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
  );
  static const rock = EqualizerPreset(
    name: 'rock',
    displayName: 'ROCK',
    bandLevels: [5, 4, 3, 1, -1, -1, 1, 3, 4, 5],
  );
  static const pop = EqualizerPreset(
    name: 'pop',
    displayName: 'POP',
    bandLevels: [-1, 2, 4, 5, 5, 4, 2, 1, 2, 2],
  );
  static const hipHop = EqualizerPreset(
    name: 'hip_hop',
    displayName: 'HIP HOP',
    bandLevels: [6, 8, 4, 1, -1, -1, 1, 1, 3, 4],
  );
  static const jazz = EqualizerPreset(
    name: 'jazz',
    displayName: 'JAZZ',
    bandLevels: [3, 2, 1, 2, -1, -1, 0, 2, 3, 4],
  );
  static const classical = EqualizerPreset(
    name: 'classical',
    displayName: 'CLASSICAL',
    bandLevels: [4, 3, 2, 1, -1, -1, 0, 2, 4, 4],
  );
  static const electronic = EqualizerPreset(
    name: 'electronic',
    displayName: 'ELECTRONIC',
    bandLevels: [5, 6, 2, 0, -1, 1, 0, 2, 6, 7],
  );
  static const bassBoost = EqualizerPreset(
    name: 'bass_boost',
    displayName: 'BASS BOOST',
    bandLevels: [7, 9, 6, 3, 0, 0, 0, 0, 0, 0],
  );
  static const trebleBoost = EqualizerPreset(
    name: 'treble_boost',
    displayName: 'TREBLE BOOST',
    bandLevels: [0, 0, 0, 0, 0, 1, 3, 6, 8, 9],
  );
  static const vocal = EqualizerPreset(
    name: 'vocal',
    displayName: 'VOCAL',
    bandLevels: [-3, -2, -1, 2, 5, 6, 5, 3, 1, 0],
  );

  static const List<EqualizerPreset> allPresets = [
    flat,
    rock,
    pop,
    hipHop,
    jazz,
    classical,
    electronic,
    bassBoost,
    trebleBoost,
    vocal,
  ];

  static EqualizerPreset fromName(String name) =>
      allPresets.firstWhere((p) => p.name == name, orElse: () => flat);
}

@immutable
class EqualizerSettings {
  const EqualizerSettings({
    this.enabled = false,
    this.presetName = 'flat',
    this.bandGainsDb = const [0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
    this.preampDb = 0.0,
    this.balance = 0.0,
    this.limiter = true,
  });

  final bool enabled;
  final String presetName;
  final List<double> bandGainsDb;
  final double preampDb;
  final double balance;
  final bool limiter;

  bool get isNeutral =>
      !enabled ||
      (bandGainsDb.every((g) => g.abs() < 0.05) &&
          preampDb.abs() < 0.05 &&
          balance.abs() < 0.01);

  EqualizerSettings copyWith({
    bool? enabled,
    String? presetName,
    List<double>? bandGainsDb,
    double? preampDb,
    double? balance,
    bool? limiter,
  }) =>
      EqualizerSettings(
        enabled: enabled ?? this.enabled,
        presetName: presetName ?? this.presetName,
        bandGainsDb: bandGainsDb ?? this.bandGainsDb,
        preampDb: preampDb ?? this.preampDb,
        balance: balance ?? this.balance,
        limiter: limiter ?? this.limiter,
      );

  Map<String, dynamic> toJson() => {
        'enabled': enabled,
        'preset_name': presetName,
        'band_gains_db': bandGainsDb,
        'preamp_db': preampDb,
        'balance': balance,
        'limiter': limiter,
      };

  factory EqualizerSettings.fromJson(Map<String, dynamic> j) => EqualizerSettings(
        enabled: j['enabled'] as bool? ?? false,
        presetName: j['preset_name'] as String? ?? 'flat',
        bandGainsDb: (j['band_gains_db'] as List<dynamic>?)
                ?.map((e) => (e as num).toDouble())
                .toList() ??
            const [0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
        preampDb: (j['preamp_db'] as num?)?.toDouble() ?? 0.0,
        balance: (j['balance'] as num?)?.toDouble() ?? 0.0,
        limiter: j['limiter'] as bool? ?? true,
      );
}

/// Engine-agnostic playback abstraction so Cadence's UI and controller never
/// depend directly on libmpv/media_kit details.
abstract class PlaybackEngine {
  Stream<PlaybackEngineState> get stateStream;
  Stream<Duration> get positionStream;
  Stream<Duration> get durationStream;
  Stream<void> get completedStream;
  Stream<AudioStreamInfo> get streamInfoStream;
  Stream<ExclusiveOutputStatus> get exclusiveStatusStream;
  Stream<String> get errorStream;

  PlaybackEngineState get state;
  Duration get position;
  Duration get duration;
  AudioStreamInfo get streamInfo;
  ExclusiveOutputStatus get exclusiveStatus;
  bool get isExclusiveActive;

  Future<void> initialize();
  Future<void> open(String filePath, {double linearGain = 1.0, bool autoPlay = true});
  Future<void> play();
  Future<void> pause();
  Future<void> stop();
  Future<void> seek(Duration position);
  Future<void> setVolume(double volume); // 0.0 .. 1.0
  Future<void> setTrackGain(double linearGain); // ReplayGain multiplier
  Future<void> setSpeed(double speed, {bool keepPitch = true});
  Future<void> setEqualizer(EqualizerSettings settings);
  Future<void> setGaplessEnabled(bool enabled);
  Future<bool> queueNextSource(
    String filePath, {
    double linearGain = 1.0,
    required void Function() onStarted,
  });
  Future<void> clearNextSource();
  Future<List<AudioOutputDevice>> listOutputDevices();
  Future<void> setOutputDevice(String deviceName);
  Future<void> setExclusiveMode(bool enabled, {bool reload = true});
  Future<void> dispose();
}
