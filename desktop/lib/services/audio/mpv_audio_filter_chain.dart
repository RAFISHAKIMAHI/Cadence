// Adapted from Mornye (https://github.com/mornyeapp/Mornye)
// lib/services/media_kit_audio_filters.dart
// Copyright 2026 zarzet
// SPDX-License-Identifier: LGPL-3.0-only

import 'dart:math' as math;

import 'package:flutter/foundation.dart';

import 'playback_engine.dart';

@immutable
class MpvAudioFilter {
  const MpvAudioFilter(this.id, this.name, {this.options = const {}});

  final String id;
  final String name;
  final Map<String, String> options;

  String get spec {
    if (options.isEmpty) return '$name@$id';
    final opts = options.entries.map((e) => '${e.key}=${e.value}').join(':');
    return '$name@$id=$opts';
  }
}

/// Builds mpv `af` (`lavfi=[...]`) graphs for Cadence's 10-band equalizer,
/// preamp, stereo balance, and peak limiter.
@immutable
class MpvAudioFilterChain {
  const MpvAudioFilterChain(
    this.filters, {
    this.volumeGainDb = 0.0,
  });

  static const empty = MpvAudioFilterChain([]);

  /// Filters an LGPL libmpv build may omit; every build includes `equalizer`.
  static const optionalFilters = {
    'volume',
    'stereotools',
    'alimiter',
  };

  /// Assumed sample rate before the decoder reports the track's actual rate.
  static const int defaultSampleRate = 44100;

  final List<MpvAudioFilter> filters;

  /// Preamp gain to apply via mpv's `volume` property if `volume` lavfi is absent.
  final double volumeGainDb;

  factory MpvAudioFilterChain.fromEqualizer(
    EqualizerSettings settings, {
    int? sampleRate,
    Set<String> unavailable = const {},
  }) {
    if (!settings.enabled || settings.isNeutral) return empty;
    bool has(String name) => !unavailable.contains(name);

    final rate = (sampleRate == null || sampleRate <= 0)
        ? defaultSampleRate
        : sampleRate;
    final freqs = EqualizerPreset.bandFrequenciesHz;
    final gains = settings.bandGainsDb;
    final step = math.pow(freqs.last / freqs.first, 1 / (freqs.length - 1));
    final q = math.sqrt(step) / (step - 1);

    final list = <MpvAudioFilter>[
      if (has('volume') && settings.preampDb.abs() >= 0.05)
        MpvAudioFilter(
          'pre',
          'volume',
          options: {
            'precision': 'float',
            'volume': '${_fmt(settings.preampDb.clamp(-12.0, 12.0))}dB',
          },
        ),
      for (var i = 0; i < math.min(freqs.length, gains.length); i++)
        if (gains[i].abs() >= 0.05)
          MpvAudioFilter(
            'band$i',
            'equalizer',
            options: {
              // Clamp below Nyquist (45% of sample rate) so filters never fail.
              'f': _fmt(math.min(freqs[i].toDouble(), rate * 0.45)),
              't': 'q',
              'w': _fmt(q),
              'g': _fmt(gains[i].clamp(-15.0, 15.0)),
            },
          ),
      if (settings.balance.abs() >= 0.01 && has('stereotools'))
        MpvAudioFilter(
          'balance',
          'stereotools',
          options: {
            'balance_out': _fmt(settings.balance.clamp(-1.0, 1.0)),
          },
        ),
      if (settings.limiter && has('alimiter'))
        MpvAudioFilter(
          'limiter',
          'alimiter',
          options: {
            'limit': _fmt(math.pow(10, -0.5 / 20)),
            'attack': '5',
            'release': '60',
            'level': '0',
          },
        ),
    ];

    return MpvAudioFilterChain(
      list,
      volumeGainDb: has('volume') ? 0.0 : settings.preampDb.clamp(-12.0, 12.0),
    );
  }

  /// Value passed to mpv's `af` property (empty string clears the graph).
  String get spec {
    if (filters.isEmpty) return '';
    return '@cadence_format:format=format=floatp,'
        '@cadence_dsp:lavfi=[${filters.map((f) => f.spec).join(',')}]';
  }

  bool get isEmpty => filters.isEmpty;

  static String _fmt(num value, {int digits = 4}) {
    final text = value.toStringAsFixed(digits);
    final trimmed = text.contains('.')
        ? text.replaceFirst(RegExp(r'\.?0+$'), '')
        : text;
    return trimmed == '-0' ? '0' : trimmed;
  }
}
