import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../services/audio/playback_engine.dart';
import '../theme/cadence_theme.dart';

class SettingsPage extends StatelessWidget {
  const SettingsPage({super.key, required this.appState});
  final CadenceAppState appState;

  Future<void> _addFolder() async {
    final path = await FilePicker.getDirectoryPath(dialogTitle: 'Select Music Folder');
    if (path != null && path.isNotEmpty) {
      await appState.addMusicFolder(path);
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final audio = appState.audio;
    final bp = audio.bitPerfectDiagnostics;

    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Text('Settings', style: Theme.of(context).textTheme.headlineMedium),
        const SizedBox(height: 18),

        // 1. Music Library
        const _SectionLabel('Music Library'),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Text('Watched Folders', style: TextStyle(fontWeight: FontWeight.w600)),
                    const Spacer(),
                    TextButton.icon(
                      onPressed: appState.rescanLibrary,
                      icon: const Icon(Icons.refresh_rounded, size: 18),
                      label: const Text('Rescan'),
                    ),
                    FilledButton.tonalIcon(
                      onPressed: _addFolder,
                      icon: const Icon(Icons.add_rounded, size: 18),
                      label: const Text('Add Folder'),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                if (appState.watchedFolders.isEmpty)
                  Text('No folders added yet.', style: TextStyle(color: scheme.onSurfaceVariant))
                else
                  for (final f in appState.watchedFolders)
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      leading: const Icon(Icons.folder_rounded),
                      title: Text(f.path, maxLines: 1, overflow: TextOverflow.ellipsis),
                      subtitle: Text('${f.songCount} tracks'),
                      trailing: IconButton(
                        tooltip: 'Remove',
                        icon: const Icon(Icons.delete_outline_rounded),
                        onPressed: () => appState.removeMusicFolder(f.path),
                      ),
                    ),
              ],
            ),
          ),
        ),

        // 2. Audio Engine & Output (libmpv + WASAPI)
        const SizedBox(height: 22),
        const _SectionLabel('Audio Engine & Output (libmpv)'),
        Card(
          child: Column(
            children: [
              ListTile(
                leading: const Icon(Icons.speaker_rounded),
                title: const Text('Output Device'),
                subtitle: Text(
                  audio.outputDevices
                      .firstWhere((d) => d.name == audio.selectedDevice, orElse: () => AudioOutputDevice.auto)
                      .description,
                ),
                trailing: DropdownButton<String>(
                  value: audio.outputDevices.any((d) => d.name == audio.selectedDevice)
                      ? audio.selectedDevice
                      : 'auto',
                  underline: const SizedBox.shrink(),
                  onChanged: (v) {
                    if (v != null) audio.setOutputDevice(v);
                  },
                  items: [
                    for (final d in audio.outputDevices)
                      DropdownMenuItem(value: d.name, child: Text(d.description)),
                  ],
                ),
              ),
              SwitchListTile(
                secondary: const Icon(Icons.high_quality_rounded),
                title: const Text('WASAPI Exclusive Mode (Experimental)'),
                subtitle: Text(
                  'Status: ${audio.exclusiveStatus.name}. Automatically falls back to shared mode if a device refuses exclusive access.',
                ),
                value: audio.exclusiveRequested,
                onChanged: audio.setExclusiveMode,
              ),
              SwitchListTile(
                secondary: const Icon(Icons.linear_scale_rounded),
                title: const Text('Gapless Playback'),
                subtitle: const Text('Pre-queues next track via libmpv weak-drain hook'),
                value: audio.gaplessEnabled,
                onChanged: audio.setGaplessEnabled,
              ),
              ListTile(
                leading: const Icon(Icons.graphic_eq_rounded),
                title: const Text('ReplayGain Normalization'),
                trailing: DropdownButton<ReplayGainMode>(
                  value: audio.replayGainMode,
                  underline: const SizedBox.shrink(),
                  onChanged: (m) {
                    if (m != null) audio.setReplayGain(m);
                  },
                  items: const [
                    DropdownMenuItem(value: ReplayGainMode.off, child: Text('Off')),
                    DropdownMenuItem(value: ReplayGainMode.track, child: Text('Track')),
                    DropdownMenuItem(value: ReplayGainMode.album, child: Text('Album')),
                  ],
                ),
              ),
              SwitchListTile(
                secondary: const Icon(Icons.speed_rounded),
                title: const Text('Preserve Pitch When Changing Speed'),
                value: audio.keepPitch,
                onChanged: (v) => audio.setSpeed(audio.speed, keepPitch: v),
              ),
              const Divider(height: 1),
              // Honest Bit-Perfect Path Inspector
              Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Icon(
                          bp.allSoftwareConditionsMet ? Icons.verified_rounded : Icons.info_outline_rounded,
                          size: 18,
                          color: bp.allSoftwareConditionsMet ? Colors.greenAccent : scheme.onSurfaceVariant,
                        ),
                        const SizedBox(width: 8),
                        const Text('Bit-Perfect Path Inspector', style: TextStyle(fontWeight: FontWeight.w700)),
                      ],
                    ),
                    const SizedBox(height: 6),
                    Text(
                      bp.allSoftwareConditionsMet
                          ? 'All observable software conditions are met. End-to-end bit-perfect delivery still requires hardware/DAC verification.'
                          : 'Not currently bit-perfect: ${bp.blockers.join('; ')}.',
                      style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant),
                    ),
                    if (bp.streamInfo.sourceSampleRate != null) ...[
                      const SizedBox(height: 4),
                      Text(
                        'Source: ${bp.streamInfo.sourceSampleRate} Hz (${bp.streamInfo.sourceFormat ?? "?"})  →  Output: ${bp.streamInfo.outputSampleRate ?? "?"} Hz (${bp.streamInfo.audioOutputDriver ?? "auto"})',
                        style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
                      ),
                    ],
                  ],
                ),
              ),
            ],
          ),
        ),

        // 3. Appearance
        const SizedBox(height: 22),
        const _SectionLabel('Appearance & Layout'),
        Card(
          child: Column(
            children: [
              ListTile(
                leading: const Icon(Icons.palette_outlined),
                title: const Text('Theme'),
                trailing: DropdownButton<CadenceThemeMode>(
                  value: appState.themeMode,
                  underline: const SizedBox.shrink(),
                  onChanged: (m) {
                    if (m != null) appState.setThemeMode(m);
                  },
                  items: const [
                    DropdownMenuItem(value: CadenceThemeMode.system, child: Text('System')),
                    DropdownMenuItem(value: CadenceThemeMode.light, child: Text('Light')),
                    DropdownMenuItem(value: CadenceThemeMode.dark, child: Text('Dark (Cadence Purple)')),
                    DropdownMenuItem(value: CadenceThemeMode.amoled, child: Text('AMOLED Black')),
                  ],
                ),
              ),
              SwitchListTile(
                secondary: const Icon(Icons.color_lens_outlined),
                title: const Text('Dynamic Artwork Accent'),
                subtitle: const Text('Tint surfaces from the currently playing album cover'),
                value: appState.dynamicArtworkTint,
                onChanged: appState.setDynamicArtworkTint,
              ),
              SwitchListTile(
                secondary: const Icon(Icons.view_carousel_outlined),
                title: const Text('Mornye Stage Cards: Top Albums'),
                subtitle: const Text('Notched album stage cards with circle → rotating flower play button'),
                value: appState.mornyeTopAlbums,
                onChanged: appState.setMornyeTopAlbums,
              ),
              SwitchListTile(
                secondary: const Icon(Icons.auto_awesome_outlined),
                title: const Text('Mornye Style: Featured Mixes'),
                value: appState.mornyeFeaturedMixes,
                onChanged: appState.setMornyeFeaturedMixes,
              ),
              SwitchListTile(
                secondary: const Icon(Icons.favorite_outline_rounded),
                title: const Text('Mornye Style: Favorites'),
                value: appState.mornyeFavorites,
                onChanged: appState.setMornyeFavorites,
              ),
              ListTile(
                leading: const Icon(Icons.width_normal_rounded),
                title: Text('Side Player Width (${appState.sidePanelWidth.round()} px)'),
                subtitle: Slider(
                  value: appState.sidePanelWidth,
                  min: 300,
                  max: 500,
                  onChanged: (v) => appState.setSidePanelWidth(v),
                  onChangeEnd: (v) => appState.setSidePanelWidth(v, persist: true),
                ),
              ),
            ],
          ),
        ),

        // 3b. Home Screen Customization (matches Android HomeCustomizationSheet)
        const SizedBox(height: 22),
        const _SectionLabel('Home Screen Customization'),
        Card(
          child: Column(
            children: [
              ListTile(
                leading: const Icon(Icons.dashboard_customize_outlined),
                title: const Text('Sections & Order'),
                subtitle: const Text('Toggle visibility or reorder sections shown on Home'),
                trailing: TextButton(
                  onPressed: appState.resetHomeLayout,
                  child: const Text('Reset'),
                ),
              ),
              const Divider(height: 1),
              for (var i = 0; i < appState.homeSectionOrder.length; i++) ...[
                Builder(
                  builder: (context) {
                    final section = appState.homeSectionOrder[i];
                    final visible = !appState.hiddenHomeSections.contains(section);
                    return ListTile(
                      dense: true,
                      leading: Checkbox(
                        value: visible,
                        onChanged: (v) =>
                            appState.toggleHomeSectionVisible(section, v ?? true),
                      ),
                      title: Text(section.label),
                      trailing: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          IconButton(
                            tooltip: 'Move up',
                            icon: const Icon(Icons.arrow_upward_rounded, size: 18),
                            onPressed: i > 0 ? () => appState.moveHomeSection(i, i - 1) : null,
                          ),
                          IconButton(
                            tooltip: 'Move down',
                            icon: const Icon(Icons.arrow_downward_rounded, size: 18),
                            onPressed: i < appState.homeSectionOrder.length - 1
                                ? () => appState.moveHomeSection(i, i + 1)
                                : null,
                          ),
                        ],
                      ),
                    );
                  },
                ),
              ],
            ],
          ),
        ),

        // 4. Keyboard Shortcuts
        const SizedBox(height: 22),
        const _SectionLabel('Keyboard Shortcuts'),
        Card(
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Wrap(
              spacing: 18,
              runSpacing: 8,
              children: const [
                _ShortcutHint('Space', 'Play / Pause'),
                _ShortcutHint('Ctrl + ← / →', 'Prev / Next track'),
                _ShortcutHint('← / →', 'Seek ±5s'),
                _ShortcutHint('Ctrl + ↑ / ↓', 'Volume ±5%'),
                _ShortcutHint('M', 'Mute'),
                _ShortcutHint('S', 'Shuffle'),
                _ShortcutHint('R', 'Repeat'),
                _ShortcutHint('Ctrl + K', 'Search'),
                _ShortcutHint('Ctrl + L', 'Lyrics'),
                _ShortcutHint('Ctrl + Shift + Q', 'Queue'),
                _ShortcutHint('F11', 'Full-screen player'),
                _ShortcutHint('Esc', 'Exit full-screen'),
                _ShortcutHint('Ctrl + 1–7', 'Switch tabs'),
              ],
            ),
          ),
        ),

        // 5. About
        const SizedBox(height: 22),
        const _SectionLabel('About'),
        Card(
          child: Column(
            children: [
              ListTile(
                leading: ClipRRect(
                  borderRadius: BorderRadius.circular(10),
                  child: Image.asset('assets/images/cadence_logo.png', width: 42, height: 42),
                ),
                title: const Text('Cadence 7.0.0', style: TextStyle(fontWeight: FontWeight.w700)),
                subtitle: Text(
                  'Windows x64 Desktop • Flutter + Rust + libmpv\n'
                  'Backend: ${appState.backend.isAvailable ? "Rust native library connected" : (appState.backend.unavailableReason ?? "Unavailable")}',
                ),
                isThreeLine: true,
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.description_outlined),
                title: const Text('Open Source Licenses & Attribution'),
                subtitle: const Text('GPL-3.0, Mornye (LGPL-3.0-only), libmpv (LGPL-2.1+), MIT, OFL-1.1'),
                trailing: const Icon(Icons.chevron_right_rounded),
                onTap: () => appState.navigate(NavDestination.licenses),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _SectionLabel extends StatelessWidget {
  const _SectionLabel(this.text);
  final String text;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(left: 4, bottom: 8),
      child: Text(
        text,
        style: TextStyle(
          fontSize: 12.5,
          fontWeight: FontWeight.w700,
          letterSpacing: 0.4,
          color: Theme.of(context).colorScheme.primary,
        ),
      ),
    );
  }
}

class _ShortcutHint extends StatelessWidget {
  const _ShortcutHint(this.keys, this.action);
  final String keys;
  final String action;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 3),
          decoration: BoxDecoration(
            color: scheme.surfaceContainerHighest,
            borderRadius: BorderRadius.circular(6),
          ),
          child: Text(keys, style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w700)),
        ),
        const SizedBox(width: 6),
        Flexible(
          child: Text(
            action,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant),
          ),
        ),
      ],
    );
  }
}
