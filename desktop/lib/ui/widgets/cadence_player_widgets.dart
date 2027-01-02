import 'package:flutter/material.dart' hide RepeatMode;

import '../../app/app_state.dart';
import '../../models/library_models.dart';
import '../../services/audio/audio_controller.dart';
import '../../services/audio/playback_engine.dart';
import '../widgets/artwork_widget.dart';
import '../widgets/wavy_slider_expressive.dart';

/// Compact floating mini-player capsule positioned bottom-center, matching
/// Cadence's tablet mini-player (circular art, title/artist, prev/play-pause/next,
/// no bottom progress bar).
class CadenceFloatingMiniPlayer extends StatelessWidget {
  const CadenceFloatingMiniPlayer({
    super.key,
    required this.audio,
    required this.onExpand,
    this.maxWidth = 430,
    this.embedded = false,
  });

  final AudioController audio;
  final VoidCallback onExpand;
  final double maxWidth;
  final bool embedded;

  @override
  Widget build(BuildContext context) {
    final song = audio.currentSong;
    if (song == null) return const SizedBox.shrink();
    final scheme = Theme.of(context).colorScheme;
    final capsuleColor = Color.lerp(scheme.primaryContainer, scheme.surfaceContainerHigh, 0.30)!;

    final inner = InkWell(
      onTap: onExpand,
      customBorder: const StadiumBorder(),
      child: SizedBox(
        height: 64,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(9, 7, 10, 7),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                ArtworkWidget(path: song.artworkPath, size: 46, circular: true),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        song.title,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5),
                      ),
                      Text(
                        song.artist,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 6),
                IconButton(
                  tooltip: 'Previous',
                  iconSize: 21,
                  visualDensity: VisualDensity.compact,
                  onPressed: audio.canSkipPrevious ? audio.skipPrevious : null,
                  icon: const Icon(Icons.skip_previous_rounded),
                ),
                IconButton.filled(
                  tooltip: audio.isPlaying ? 'Pause' : 'Play',
                  onPressed: audio.togglePlayPause,
                  style: IconButton.styleFrom(
                    minimumSize: const Size(40, 40),
                    padding: EdgeInsets.zero,
                  ),
                  icon: Icon(
                    audio.isPlaying ? Icons.pause_rounded : Icons.play_arrow_rounded,
                    size: 22,
                  ),
                ),
                IconButton(
                  tooltip: 'Next',
                  iconSize: 21,
                  visualDensity: VisualDensity.compact,
                  onPressed: audio.canSkipNext ? audio.skipNext : null,
                  icon: const Icon(Icons.skip_next_rounded),
                ),
              ],
            ),
          ),
        ),
      );

    if (embedded) return inner;
    return ConstrainedBox(
      constraints: BoxConstraints(maxWidth: maxWidth, minWidth: 260),
      child: Material(
        elevation: 6,
        shadowColor: Colors.black.withValues(alpha: 0.30),
        color: capsuleColor,
        shape: const StadiumBorder(),
        child: inner,
      ),
    );
  }
}

/// Right-side pushed expanded player panel matching Cadence's tablet portrait
/// side panel design (album-art tinted container, swipeable artwork, wavy seek bar).
class CadenceSidePlayerPanel extends StatelessWidget {
  const CadenceSidePlayerPanel({
    super.key,
    required this.appState,
    required this.audio,
    this.embedded = false,
  });

  final CadenceAppState appState;
  final AudioController audio;
  final bool embedded;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final song = audio.currentSong;
    final panelColor = Color.lerp(scheme.primaryContainer, scheme.surfaceContainerHigh, 0.35)!;

    final body = song == null
        ? Center(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Icon(Icons.music_note_rounded, size: 42, color: scheme.onSurfaceVariant),
                const SizedBox(height: 8),
                Text('Nothing playing', style: TextStyle(color: scheme.onSurfaceVariant)),
              ],
            ),
          )
        : Padding(
            padding: const EdgeInsets.fromLTRB(18, 12, 18, 16),
            child: Column(
              children: [
                // Panel header
                Row(
                  children: [
                    IconButton(
                      tooltip: 'Collapse to mini-player',
                      onPressed: () =>
                          appState.setPlayerPresentation(PlayerPresentation.mini),
                      icon: const Icon(Icons.keyboard_arrow_down_rounded),
                    ),
                    const Expanded(
                      child: Text(
                        'Now Playing',
                        textAlign: TextAlign.center,
                        style: TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5),
                      ),
                    ),
                    IconButton(
                      tooltip: 'Full-screen player (F11)',
                      onPressed: appState.toggleFullScreenPlayer,
                      icon: const Icon(Icons.open_in_full_rounded, size: 19),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                // Responsive swipeable square artwork (left = next, right = previous)
                Expanded(
                  child: Center(
                    child: _SwipeableAlbumArt(
                      audio: audio,
                      child: AspectRatio(
                        aspectRatio: 1,
                        child: Container(
                          decoration: BoxDecoration(
                            borderRadius: BorderRadius.circular(24),
                            boxShadow: [
                              BoxShadow(
                                color: Colors.black.withValues(alpha: 0.28),
                                blurRadius: 22,
                                offset: const Offset(0, 10),
                              ),
                            ],
                          ),
                          child: ArtworkWidget(
                            path: song.artworkPath,
                            borderRadius: 24,
                            fallbackIcon: Icons.album_rounded,
                          ),
                        ),
                      ),
                    ),
                  ),
                ),
                    const SizedBox(height: 16),
                    if (song.formatBadge.isNotEmpty || audio.exclusiveStatus == ExclusiveOutputStatus.active)
                      Padding(
                        padding: const EdgeInsets.only(bottom: 10),
                        child: Wrap(
                          spacing: 6,
                          runSpacing: 4,
                          alignment: WrapAlignment.center,
                          children: [
                            if (song.formatBadge.isNotEmpty)
                              _BadgePill(label: song.formatBadge),
                            if (audio.exclusiveStatus == ExclusiveOutputStatus.active)
                              _BadgePill(
                                label: 'WASAPI EXCL',
                                color: scheme.primaryContainer,
                                textColor: scheme.onPrimaryContainer,
                              ),
                          ],
                        ),
                      ),
                    // Track metadata + favorite
                    Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                song.title,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(fontSize: 19, fontWeight: FontWeight.w700),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                song.artist,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: TextStyle(fontSize: 13.5, color: scheme.onSurfaceVariant),
                              ),
                            ],
                          ),
                        ),
                        IconButton(
                          tooltip: song.isFavorite ? 'Remove from Favorites' : 'Add to Favorites',
                          onPressed: () => appState.toggleFavorite(song),
                          icon: Icon(
                            song.isFavorite
                                ? Icons.favorite_rounded
                                : Icons.favorite_border_rounded,
                            color: song.isFavorite ? scheme.primary : scheme.onSurfaceVariant,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    _PlayerSeekBar(audio: audio),
                    const SizedBox(height: 6),
                    _PlayerTransportControls(audio: audio, compact: false),
                    const SizedBox(height: 10),
                    _VolumeRow(audio: audio),
                    const SizedBox(height: 8),
                    // Bottom utility toggle row matching Cadence portrait player
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                      children: [
                        IconButton(
                          tooltip: 'Lyrics (Ctrl+L)',
                          onPressed: appState.openLyricsPane,
                          icon: const Icon(Icons.lyrics_outlined, size: 20),
                        ),
                        IconButton(
                          tooltip: 'Queue (Ctrl+Shift+Q)',
                          onPressed: appState.openQueuePane,
                          icon: const Icon(Icons.queue_music_rounded, size: 20),
                        ),
                        IconButton(
                          tooltip: 'Equalizer',
                          onPressed: () => appState.navigate(NavDestination.equalizer),
                          icon: Icon(
                            Icons.equalizer_rounded,
                            size: 20,
                            color: audio.equalizer.enabled ? scheme.primary : null,
                          ),
                        ),
                        IconButton(
                          tooltip: 'Output & Audio Settings',
                          onPressed: () => appState.navigate(NavDestination.settings),
                          icon: const Icon(Icons.speaker_outlined, size: 20),
                        ),
                        _SpeedButton(audio: audio),
                      ],
                    ),
                ],
              ),
            );

    if (embedded) return body;
    return Container(
      decoration: BoxDecoration(
        color: panelColor,
        borderRadius: BorderRadius.circular(28),
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(28),
        child: body,
      ),
    );
  }
}

/// Three-segment full-screen player mirroring Cadence's tablet full-screen layout:
/// - Top-left: Large rounded album artwork
/// - Bottom-left: Track info, seek bar, transport controls, volume
/// - Entire right side: Synchronized Lyrics OR live drag-to-reorder Queue
class CadenceFullScreenPlayer extends StatelessWidget {
  const CadenceFullScreenPlayer({
    super.key,
    required this.appState,
    required this.audio,
  });

  final CadenceAppState appState;
  final AudioController audio;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final song = audio.currentSong;
    if (song == null) return const SizedBox.shrink();

    return Material(
      color: scheme.surfaceContainerLowest,
      child: Container(
        decoration: BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topLeft,
            end: Alignment.bottomRight,
            colors: [
              scheme.primaryContainer.withValues(alpha: 0.28),
              scheme.surfaceContainerLowest,
              scheme.surfaceContainerLow,
            ],
          ),
        ),
        padding: const EdgeInsets.fromLTRB(28, 20, 28, 28),
        child: Column(
          children: [
            // Top bar
            Row(
              children: [
                IconButton.filledTonal(
                  tooltip: 'Exit full-screen (Esc)',
                  onPressed: () =>
                      appState.setPlayerPresentation(PlayerPresentation.sidePanel),
                  icon: const Icon(Icons.close_fullscreen_rounded),
                ),
                const SizedBox(width: 12),
                if (song.formatBadge.isNotEmpty) _BadgePill(label: song.formatBadge),
                const Spacer(),
                SegmentedButton<FullScreenRightPane>(
                  segments: const [
                    ButtonSegment(
                      value: FullScreenRightPane.lyrics,
                      icon: Icon(Icons.lyrics_outlined, size: 18),
                      label: Text('Lyrics'),
                    ),
                    ButtonSegment(
                      value: FullScreenRightPane.queue,
                      icon: Icon(Icons.queue_music_rounded, size: 18),
                      label: Text('Queue'),
                    ),
                  ],
                  selected: {appState.fullScreenRightPane},
                  onSelectionChanged: (s) => appState.setFullScreenRightPane(s.first),
                ),
              ],
            ),
            const SizedBox(height: 20),
            Expanded(
              child: Row(
                children: [
                  // Left segment: Top artwork + Bottom controls
                  Expanded(
                    flex: 48,
                    child: Column(
                      children: [
                        Expanded(
                          child: Center(
                            child: _SwipeableAlbumArt(
                              audio: audio,
                              child: AspectRatio(
                                aspectRatio: 1,
                                child: Container(
                                  decoration: BoxDecoration(
                                    borderRadius: BorderRadius.circular(32),
                                    boxShadow: [
                                      BoxShadow(
                                        color: Colors.black.withValues(alpha: 0.35),
                                        blurRadius: 36,
                                        offset: const Offset(0, 14),
                                      ),
                                    ],
                                  ),
                                  child: ArtworkWidget(
                                    path: song.artworkPath,
                                    borderRadius: 32,
                                    fallbackIcon: Icons.album_rounded,
                                  ),
                                ),
                              ),
                            ),
                          ),
                        ),
                        const SizedBox(height: 22),
                        ConstrainedBox(
                          constraints: const BoxConstraints(maxWidth: 460),
                          child: Column(
                            children: [
                              Row(
                                children: [
                                  Expanded(
                                    child: Column(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          song.title,
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: const TextStyle(
                                            fontSize: 24,
                                            fontWeight: FontWeight.w700,
                                          ),
                                        ),
                                        const SizedBox(height: 2),
                                        Text(
                                          '${song.artist} • ${song.album}',
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                          style: TextStyle(
                                            fontSize: 14,
                                            color: scheme.onSurfaceVariant,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                  IconButton(
                                    onPressed: () => appState.toggleFavorite(song),
                                    icon: Icon(
                                      song.isFavorite
                                          ? Icons.favorite_rounded
                                          : Icons.favorite_border_rounded,
                                      color: song.isFavorite ? scheme.primary : null,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 12),
                              _PlayerSeekBar(audio: audio),
                              const SizedBox(height: 8),
                              _PlayerTransportControls(audio: audio, compact: false),
                              const SizedBox(height: 12),
                              _VolumeRow(audio: audio),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(width: 28),
                  // Right segment: Synchronized Lyrics OR Live Queue
                  Expanded(
                    flex: 52,
                    child: Container(
                      decoration: BoxDecoration(
                        color: scheme.surfaceContainer.withValues(alpha: 0.65),
                        borderRadius: BorderRadius.circular(28),
                        border: Border.all(
                          color: scheme.outlineVariant.withValues(alpha: 0.25),
                        ),
                      ),
                      padding: const EdgeInsets.all(20),
                      child: appState.fullScreenRightPane == FullScreenRightPane.lyrics
                          ? _EmbeddedLyricsView(audio: audio)
                          : _EmbeddedQueueView(audio: audio),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _EmbeddedLyricsView extends StatefulWidget {
  const _EmbeddedLyricsView({required this.audio});
  final AudioController audio;

  @override
  State<_EmbeddedLyricsView> createState() => _EmbeddedLyricsViewState();
}

class _EmbeddedLyricsViewState extends State<_EmbeddedLyricsView> {
  final ScrollController _scroll = ScrollController();
  int _lastActive = -1;

  @override
  void dispose() {
    _scroll.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final lrc = widget.audio.parsedLrc;
    final raw = widget.audio.lyrics?.lyricsText;

    if (lrc.isNotEmpty) {
      final active = widget.audio.activeLyricIndex;
      if (active != _lastActive && active >= 0 && _scroll.hasClients) {
        _lastActive = active;
        WidgetsBinding.instance.addPostFrameCallback((_) {
          if (!_scroll.hasClients) return;
          final target = (active * 54.0 - 160.0).clamp(0.0, _scroll.position.maxScrollExtent);
          _scroll.animateTo(
            target,
            duration: const Duration(milliseconds: 300),
            curve: Curves.easeOutCubic,
          );
        });
      }
      return ListView.builder(
        controller: _scroll,
        itemCount: lrc.length,
        itemBuilder: (context, i) {
          final line = lrc[i];
          final isCurrent = i == active;
          return InkWell(
            borderRadius: BorderRadius.circular(14),
            onTap: () => widget.audio.seek(line.timestamp),
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
              child: AnimatedDefaultTextStyle(
                duration: const Duration(milliseconds: 220),
                style: TextStyle(
                  fontFamily: 'GoogleSansFlex',
                  fontSize: isCurrent ? 24 : 18,
                  fontWeight: isCurrent ? FontWeight.w700 : FontWeight.w500,
                  color: isCurrent
                      ? scheme.onSurface
                      : scheme.onSurfaceVariant.withValues(alpha: i < active ? 0.52 : 0.72),
                ),
                child: Text(line.text),
              ),
            ),
          );
        },
      );
    }

    if (raw != null && raw.trim().isNotEmpty) {
      return SingleChildScrollView(
        child: Padding(
          padding: const EdgeInsets.all(12),
          child: SelectableText(
            raw,
            style: TextStyle(
              fontSize: 17,
              height: 1.65,
              color: scheme.onSurface.withValues(alpha: 0.9),
            ),
          ),
        ),
      );
    }

    return Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(Icons.lyrics_outlined, size: 48, color: scheme.onSurfaceVariant.withValues(alpha: 0.5)),
          const SizedBox(height: 12),
          Text(
            'No lyrics found for this track',
            style: TextStyle(color: scheme.onSurfaceVariant, fontSize: 15),
          ),
          const SizedBox(height: 6),
          Text(
            'Place a matching .lrc or .txt file next to your audio file.',
            style: TextStyle(color: scheme.onSurfaceVariant.withValues(alpha: 0.7), fontSize: 12.5),
          ),
        ],
      ),
    );
  }
}

class _EmbeddedQueueView extends StatelessWidget {
  const _EmbeddedQueueView({required this.audio});
  final AudioController audio;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final queue = audio.queue;
    if (queue.isEmpty) {
      return Center(
        child: Text('Queue is empty', style: TextStyle(color: scheme.onSurfaceVariant)),
      );
    }
    return ReorderableListView.builder(
      buildDefaultDragHandles: false,
      itemCount: queue.length,
      onReorder: audio.reorderQueue,
      itemBuilder: (context, i) {
        final s = queue[i];
        final isCurrent = i == audio.currentIndex;
        return ListTile(
          key: ValueKey('fsq_${s.id}_$i'),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
          tileColor: isCurrent ? scheme.primaryContainer.withValues(alpha: 0.45) : null,
          leading: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              ReorderableDragStartListener(
                index: i,
                child: Icon(Icons.drag_handle_rounded, color: scheme.onSurfaceVariant, size: 18),
              ),
              const SizedBox(width: 8),
              ArtworkWidget(path: s.artworkPath, size: 40, borderRadius: 10),
            ],
          ),
          title: Text(
            s.title,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(fontWeight: isCurrent ? FontWeight.w700 : FontWeight.w500),
          ),
          subtitle: Text(
            s.artist,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
          trailing: IconButton(
            tooltip: 'Remove from queue',
            icon: const Icon(Icons.close_rounded, size: 18),
            onPressed: () => audio.removeFromQueue(i),
          ),
          onTap: () => audio.jumpToQueueIndex(i),
        );
      },
    );
  }
}

class _PlayerSeekBar extends StatefulWidget {
  const _PlayerSeekBar({required this.audio});
  final AudioController audio;

  @override
  State<_PlayerSeekBar> createState() => _PlayerSeekBarState();
}

class _PlayerSeekBarState extends State<_PlayerSeekBar> {
  double? _dragMs;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final durMs = widget.audio.duration.inMilliseconds.toDouble().clamp(1.0, double.infinity);
    final valMs = (_dragMs ?? widget.audio.position.inMilliseconds.toDouble()).clamp(0.0, durMs);
    final fraction = (valMs / durMs).clamp(0.0, 1.0);

    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        WavySliderExpressive(
          value: fraction,
          isPlaying: widget.audio.isPlaying,
          activeColor: scheme.primary,
          inactiveColor: scheme.onSurfaceVariant.withValues(alpha: 0.24),
          thumbColor: scheme.primary,
          onChanged: (v) => setState(() => _dragMs = v * durMs),
          onChangeEnd: (v) {
            setState(() => _dragMs = null);
            widget.audio.seek(Duration(milliseconds: (v * durMs).round()));
          },
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 10),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                formatDuration(Duration(milliseconds: valMs.round())),
                style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
              ),
              Text(
                formatDuration(widget.audio.duration),
                style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _PlayerTransportControls extends StatelessWidget {
  const _PlayerTransportControls({required this.audio, required this.compact});
  final AudioController audio;
  final bool compact;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final repeatIcon = switch (audio.repeatMode) {
      RepeatMode.one => Icons.repeat_one_rounded,
      _ => Icons.repeat_rounded,
    };

    return Row(
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        IconButton(
          tooltip: 'Shuffle (S)',
          onPressed: audio.toggleShuffle,
          icon: Icon(
            Icons.shuffle_rounded,
            color: audio.shuffle ? scheme.primary : scheme.onSurfaceVariant,
          ),
        ),
        const SizedBox(width: 6),
        IconButton(
          tooltip: 'Previous (Ctrl+Left)',
          iconSize: compact ? 26 : 30,
          onPressed: audio.canSkipPrevious ? audio.skipPrevious : null,
          icon: const Icon(Icons.skip_previous_rounded),
        ),
        const SizedBox(width: 8),
        AnimatedContainer(
          duration: const Duration(milliseconds: 220),
          curve: Curves.easeOutBack,
          width: compact ? 54 : 64,
          height: compact ? 54 : 64,
          decoration: BoxDecoration(
            color: scheme.primary,
            borderRadius: BorderRadius.circular(audio.isPlaying ? 20 : 32),
          ),
          child: IconButton(
            tooltip: audio.isPlaying ? 'Pause (Space)' : 'Play (Space)',
            onPressed: audio.togglePlayPause,
            icon: Icon(
              audio.isPlaying ? Icons.pause_rounded : Icons.play_arrow_rounded,
              color: scheme.onPrimary,
              size: compact ? 28 : 34,
            ),
          ),
        ),
        const SizedBox(width: 8),
        IconButton(
          tooltip: 'Next (Ctrl+Right)',
          iconSize: compact ? 26 : 30,
          onPressed: audio.canSkipNext ? audio.skipNext : null,
          icon: const Icon(Icons.skip_next_rounded),
        ),
        const SizedBox(width: 6),
        IconButton(
          tooltip: 'Repeat: ${audio.repeatMode.name} (R)',
          onPressed: audio.cycleRepeatMode,
          icon: Icon(
            repeatIcon,
            color: audio.repeatMode != RepeatMode.off
                ? scheme.primary
                : scheme.onSurfaceVariant,
          ),
        ),
      ],
    );
  }
}

class _VolumeRow extends StatelessWidget {
  const _VolumeRow({required this.audio});
  final AudioController audio;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final icon = audio.isMuted || audio.volume <= 0.001
        ? Icons.volume_off_rounded
        : (audio.volume < 0.5 ? Icons.volume_down_rounded : Icons.volume_up_rounded);
    return Row(
      children: [
        IconButton(
          tooltip: 'Mute (M)',
          visualDensity: VisualDensity.compact,
          onPressed: audio.toggleMute,
          icon: Icon(icon, size: 19, color: scheme.onSurfaceVariant),
        ),
        Expanded(
          child: Slider(
            value: audio.volume.clamp(0.0, 1.0),
            onChanged: audio.setVolume,
          ),
        ),
        SizedBox(
          width: 38,
          child: Text(
            '${(audio.volume * 100).round()}%',
            textAlign: TextAlign.end,
            style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
          ),
        ),
      ],
    );
  }
}

class _SpeedButton extends StatelessWidget {
  const _SpeedButton({required this.audio});
  final AudioController audio;

  @override
  Widget build(BuildContext context) {
    const speeds = [0.75, 1.0, 1.25, 1.5, 2.0];
    return PopupMenuButton<double>(
      tooltip: 'Playback speed',
      onSelected: (s) => audio.setSpeed(s),
      itemBuilder: (_) => [
        for (final s in speeds)
          PopupMenuItem(
            value: s,
            child: Text('${s}x${(audio.speed - s).abs() < 0.01 ? ' ✓' : ''}'),
          ),
      ],
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
        child: Text(
          '${audio.speed == audio.speed.roundToDouble() ? audio.speed.toInt() : audio.speed}x',
          style: TextStyle(
            fontSize: 12,
            fontWeight: FontWeight.w700,
            color: (audio.speed - 1.0).abs() > 0.01
                ? Theme.of(context).colorScheme.primary
                : Theme.of(context).colorScheme.onSurfaceVariant,
          ),
        ),
      ),
    );
  }
}

class _BadgePill extends StatelessWidget {
  const _BadgePill({required this.label, this.color, this.textColor});
  final String label;
  final Color? color;
  final Color? textColor;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: color ?? scheme.surfaceContainerHighest.withValues(alpha: 0.75),
        borderRadius: BorderRadius.circular(99),
      ),
      child: Text(
        label,
        style: TextStyle(
          fontSize: 11,
          fontWeight: FontWeight.w700,
          letterSpacing: 0.3,
          color: textColor ?? scheme.onSurfaceVariant,
        ),
      ),
    );
  }
}

/// Horizontal swipeable album artwork container matching Cadence Android's
/// swipe-to-skip gesture (drag left = next track, drag right = previous track).
class _SwipeableAlbumArt extends StatefulWidget {
  const _SwipeableAlbumArt({
    required this.audio,
    required this.child,
  });

  final AudioController audio;
  final Widget child;

  @override
  State<_SwipeableAlbumArt> createState() => _SwipeableAlbumArtState();
}

class _SwipeableAlbumArtState extends State<_SwipeableAlbumArt>
    with SingleTickerProviderStateMixin {
  double _dragDx = 0.0;
  late final AnimationController _snapController;
  double _snapStartDx = 0.0;

  @override
  void initState() {
    super.initState();
    _snapController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 240),
    )..addListener(() {
        setState(() {
          final t = Curves.easeOutBack.transform(_snapController.value);
          _dragDx = _snapStartDx * (1.0 - t);
        });
      });
  }

  @override
  void dispose() {
    _snapController.dispose();
    super.dispose();
  }

  void _snapBack() {
    _snapStartDx = _dragDx;
    _snapController.forward(from: 0.0);
  }

  @override
  Widget build(BuildContext context) {
    final norm = (_dragDx.abs() / 180.0).clamp(0.0, 1.0);
    final scale = 1.0 - norm * 0.08;

    return GestureDetector(
      behavior: HitTestBehavior.translucent,
      onHorizontalDragStart: (_) {
        if (_snapController.isAnimating) _snapController.stop();
      },
      onHorizontalDragUpdate: (d) {
        setState(() {
          _dragDx = (_dragDx + d.delta.dx).clamp(-140.0, 140.0);
        });
      },
      onHorizontalDragEnd: (d) {
        final vx = d.primaryVelocity ?? 0.0;
        if (_dragDx < -72.0 || vx < -350.0) {
          if (widget.audio.canSkipNext) widget.audio.skipNext();
        } else if (_dragDx > 72.0 || vx > 350.0) {
          if (widget.audio.canSkipPrevious) widget.audio.skipPrevious();
        }
        _snapBack();
      },
      onHorizontalDragCancel: _snapBack,
      child: Transform.translate(
        offset: Offset(_dragDx * 0.65, 0),
        child: Transform.scale(
          scale: scale,
          child: widget.child,
        ),
      ),
    );
  }
}
