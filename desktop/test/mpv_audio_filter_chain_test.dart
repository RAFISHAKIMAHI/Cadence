import 'package:cadence_desktop/services/audio/mpv_audio_filter_chain.dart';
import 'package:cadence_desktop/services/audio/playback_engine.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('MpvAudioFilterChain', () {
    test('disabled or neutral EQ returns empty spec', () {
      const disabled = EqualizerSettings(enabled: false, bandGainsDb: [5, 5, 0, 0, 0, 0, 0, 0, 0, 0]);
      expect(MpvAudioFilterChain.fromEqualizer(disabled).isEmpty, isTrue);
      expect(MpvAudioFilterChain.fromEqualizer(disabled).spec, '');

      const flat = EqualizerSettings(enabled: true, bandGainsDb: [0, 0, 0, 0, 0, 0, 0, 0, 0, 0]);
      expect(MpvAudioFilterChain.fromEqualizer(flat).isEmpty, isTrue);
    });

    test('builds 10-band EQ, preamp, balance, and limiter graph', () {
      final eq = EqualizerSettings(
        enabled: true,
        presetName: 'rock',
        bandGainsDb: EqualizerPreset.rock.bandLevels,
        preampDb: -2.5,
        balance: 0.25,
        limiter: true,
      );
      final chain = MpvAudioFilterChain.fromEqualizer(eq, sampleRate: 44100);
      final spec = chain.spec;
      expect(spec, contains('@cadence_format:format=format=floatp'));
      expect(spec, contains('volume@pre=precision=float:volume=-2.5dB'));
      expect(spec, contains('equalizer@band0='));
      expect(spec, contains('stereotools@balance=balance_out=0.25'));
      expect(spec, contains('alimiter@limiter='));
      expect(chain.volumeGainDb, 0.0);
    });

    test('clamps high frequencies below Nyquist on low sample rate sources', () {
      final eq = EqualizerSettings(
        enabled: true,
        presetName: 'treble_boost',
        bandGainsDb: EqualizerPreset.trebleBoost.bandLevels,
      );
      final chain = MpvAudioFilterChain.fromEqualizer(eq, sampleRate: 22050);
      // 16kHz must clamp to 22050 * 0.45 = 9922.5
      expect(chain.spec, contains('f=9922.5'));
    });

    test('falls back preamp gain to volumeGainDb when lavfi volume filter missing', () {
      const eq = EqualizerSettings(
        enabled: true,
        preampDb: 3.0,
        bandGainsDb: [4, 0, 0, 0, 0, 0, 0, 0, 0, 0],
      );
      final chain = MpvAudioFilterChain.fromEqualizer(
        eq,
        unavailable: const {'volume', 'stereotools', 'alimiter'},
      );
      expect(chain.volumeGainDb, 3.0);
      expect(chain.spec, isNot(contains('volume@pre')));
      expect(chain.spec, isNot(contains('alimiter')));
      expect(chain.spec, contains('equalizer@band0='));
    });
  });
}
