import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../services/audio/playback_engine.dart';

class EqualizerPage extends StatelessWidget {
  const EqualizerPage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final audio = appState.audio;
    final eq = audio.equalizer;

    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Row(
          children: [
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('Equalizer', style: Theme.of(context).textTheme.headlineMedium),
                Text(
                  '10-band libavfilter parametric DSP (31Hz – 16kHz)',
                  style: TextStyle(color: scheme.onSurfaceVariant, fontSize: 13),
                ),
              ],
            ),
            const Spacer(),
            Switch(
              value: eq.enabled,
              onChanged: (v) => audio.setEqualizer(eq.copyWith(enabled: v)),
            ),
          ],
        ),
        const SizedBox(height: 18),
        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [
            for (final preset in EqualizerPreset.allPresets)
              ChoiceChip(
                label: Text(preset.displayName),
                selected: eq.presetName == preset.name,
                onSelected: (_) => audio.setEqualizer(
                  eq.copyWith(
                    enabled: true,
                    presetName: preset.name,
                    bandGainsDb: List<double>.from(preset.bandLevels),
                  ),
                ),
              ),
          ],
        ),
        const SizedBox(height: 20),
        Card(
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 24),
            child: SizedBox(
              height: 250,
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                children: [
                  for (var i = 0; i < EqualizerPreset.bandLabels.length; i++)
                    Expanded(
                      child: Column(
                        children: [
                          Text(
                            '${eq.bandGainsDb[i] >= 0 ? '+' : ''}${eq.bandGainsDb[i].toStringAsFixed(0)}',
                            style: TextStyle(
                              fontSize: 11,
                              fontWeight: FontWeight.w700,
                              color: eq.enabled ? scheme.primary : scheme.onSurfaceVariant,
                            ),
                          ),
                          Expanded(
                            child: RotatedBox(
                              quarterTurns: 3,
                              child: Slider(
                                value: eq.bandGainsDb[i].clamp(-12.0, 12.0),
                                min: -12,
                                max: 12,
                                onChanged: eq.enabled
                                    ? (val) {
                                        final next = List<double>.from(eq.bandGainsDb);
                                        next[i] = val;
                                        audio.setEqualizer(
                                          eq.copyWith(presetName: 'custom', bandGainsDb: next),
                                        );
                                      }
                                    : null,
                              ),
                            ),
                          ),
                          Text(
                            EqualizerPreset.bandLabels[i],
                            style: TextStyle(fontSize: 11, color: scheme.onSurfaceVariant),
                          ),
                        ],
                      ),
                    ),
                ],
              ),
            ),
          ),
        ),
        const SizedBox(height: 16),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              children: [
                _LabeledSlider(
                  label: 'Preamp',
                  valueText: '${eq.preampDb >= 0 ? '+' : ''}${eq.preampDb.toStringAsFixed(1)} dB',
                  value: eq.preampDb,
                  min: -12,
                  max: 12,
                  onChanged: (v) => audio.setEqualizer(eq.copyWith(preampDb: v)),
                ),
                const SizedBox(height: 8),
                _LabeledSlider(
                  label: 'Stereo Balance',
                  valueText: eq.balance.abs() < 0.02
                      ? 'Center'
                      : (eq.balance < 0
                          ? 'L ${(-eq.balance * 100).round()}%'
                          : 'R ${(eq.balance * 100).round()}%'),
                  value: eq.balance,
                  min: -1,
                  max: 1,
                  onChanged: (v) => audio.setEqualizer(eq.copyWith(balance: v)),
                ),
                const SizedBox(height: 6),
                SwitchListTile(
                  contentPadding: EdgeInsets.zero,
                  title: const Text('Peak Limiter'),
                  subtitle: const Text('Prevents clipping when boosting EQ bands'),
                  value: eq.limiter,
                  onChanged: (v) => audio.setEqualizer(eq.copyWith(limiter: v)),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}

class _LabeledSlider extends StatelessWidget {
  const _LabeledSlider({
    required this.label,
    required this.valueText,
    required this.value,
    required this.min,
    required this.max,
    required this.onChanged,
  });
  final String label;
  final String valueText;
  final double value;
  final double min;
  final double max;
  final ValueChanged<double> onChanged;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        SizedBox(width: 120, child: Text(label, style: const TextStyle(fontWeight: FontWeight.w600))),
        Expanded(
          child: Slider(value: value.clamp(min, max), min: min, max: max, onChanged: onChanged),
        ),
        SizedBox(
          width: 72,
          child: Text(valueText, textAlign: TextAlign.end, style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant)),
        ),
      ],
    );
  }
}
