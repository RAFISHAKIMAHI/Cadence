import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../models/library_models.dart';
import '../../services/windows/windows_platform_channels.dart';
import 'artwork_widget.dart';

class SongRow extends StatefulWidget {
  const SongRow({
    super.key,
    required this.song,
    required this.appState,
    required this.onPlay,
    this.trackNumber,
    this.trailingAction,
  });

  final Song song;
  final CadenceAppState appState;
  final VoidCallback onPlay;
  final int? trackNumber;
  final Widget? trailingAction;

  @override
  State<SongRow> createState() => _SongRowState();
}

class _SongRowState extends State<SongRow> {
  bool _hovered = false;

  Future<void> _showContextMenu(Offset globalPos) async {
    final song = widget.song;
    final app = widget.appState;
    final selected = await showMenu<String>(
      context: context,
      position: RelativeRect.fromLTRB(globalPos.dx, globalPos.dy, globalPos.dx, globalPos.dy),
      items: [
        const PopupMenuItem(value: 'play', child: ListTile(dense: true, leading: Icon(Icons.play_arrow_rounded), title: Text('Play'))),
        const PopupMenuItem(value: 'next', child: ListTile(dense: true, leading: Icon(Icons.queue_play_next_rounded), title: Text('Play next'))),
        const PopupMenuItem(value: 'queue', child: ListTile(dense: true, leading: Icon(Icons.add_to_queue_rounded), title: Text('Add to queue'))),
        PopupMenuItem(
          value: 'fav',
          child: ListTile(
            dense: true,
            leading: Icon(song.isFavorite ? Icons.favorite_rounded : Icons.favorite_border_rounded),
            title: Text(song.isFavorite ? 'Remove favorite' : 'Add to favorites'),
          ),
        ),
        if (app.playlists.isNotEmpty)
          const PopupMenuItem(value: 'playlist', child: ListTile(dense: true, leading: Icon(Icons.playlist_add_rounded), title: Text('Add to playlist…'))),
        const PopupMenuItem(value: 'reveal', child: ListTile(dense: true, leading: Icon(Icons.folder_open_rounded), title: Text('Show in File Explorer'))),
      ],
    );
    if (!mounted || selected == null) return;
    switch (selected) {
      case 'play':
        widget.onPlay();
      case 'next':
        app.audio.addToQueue(song, playNext: true);
      case 'queue':
        app.audio.addToQueue(song);
      case 'fav':
        await app.toggleFavorite(song);
      case 'playlist':
        _pickPlaylist(song);
      case 'reveal':
        await WindowsPlatformChannels.revealInExplorer(song.filePath);
    }
  }

  Future<void> _pickPlaylist(Song song) async {
    final chosen = await showDialog<PlaylistSummary>(
      context: context,
      builder: (ctx) => SimpleDialog(
        title: const Text('Add to playlist'),
        children: [
          for (final pl in widget.appState.playlists)
            SimpleDialogOption(
              onPressed: () => Navigator.pop(ctx, pl),
              child: Text(pl.name),
            ),
        ],
      ),
    );
    if (chosen != null) {
      await widget.appState.addSongToPlaylist(chosen.id, song.id);
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final song = widget.song;
    final isCurrent = widget.appState.audio.currentSong?.id == song.id;

    return MouseRegion(
      cursor: SystemMouseCursors.click,
      onEnter: (_) => setState(() => _hovered = true),
      onExit: (_) => setState(() => _hovered = false),
      child: GestureDetector(
        onTap: widget.onPlay,
        onSecondaryTapUp: (details) => _showContextMenu(details.globalPosition),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 140),
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
          decoration: BoxDecoration(
            color: isCurrent
                ? scheme.primaryContainer.withValues(alpha: 0.36)
                : (_hovered ? scheme.surfaceContainerHigh.withValues(alpha: 0.65) : Colors.transparent),
            borderRadius: BorderRadius.circular(14),
          ),
          child: Row(
            children: [
              if (widget.trackNumber != null)
                SizedBox(
                  width: 30,
                  child: Center(
                    child: _hovered
                        ? Icon(Icons.play_arrow_rounded, size: 18, color: scheme.primary)
                        : Text(
                            '${widget.trackNumber}',
                            style: TextStyle(
                              fontSize: 12.5,
                              color: isCurrent ? scheme.primary : scheme.onSurfaceVariant,
                              fontWeight: isCurrent ? FontWeight.w700 : FontWeight.w500,
                            ),
                          ),
                  ),
                )
              else
                Stack(
                  alignment: Alignment.center,
                  children: [
                    ArtworkWidget(path: song.artworkPath, size: 42, borderRadius: 10),
                    if (_hovered || isCurrent)
                      Container(
                        width: 42,
                        height: 42,
                        decoration: BoxDecoration(
                          color: Colors.black.withValues(alpha: 0.45),
                          borderRadius: BorderRadius.circular(10),
                        ),
                        child: Icon(
                          isCurrent && widget.appState.audio.isPlaying
                              ? Icons.equalizer_rounded
                              : Icons.play_arrow_rounded,
                          color: Colors.white,
                          size: 20,
                        ),
                      ),
                  ],
                ),
              const SizedBox(width: 12),
              Expanded(
                flex: 4,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      song.title,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                        fontWeight: isCurrent ? FontWeight.w700 : FontWeight.w500,
                        color: isCurrent ? scheme.primary : scheme.onSurface,
                        fontSize: 13.5,
                      ),
                    ),
                    Text(
                      song.artist,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
                    ),
                  ],
                ),
              ),
              Expanded(
                flex: 3,
                child: Text(
                  song.album,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant),
                ),
              ),
              if (song.codec.isNotEmpty)
                Container(
                  margin: const EdgeInsets.only(right: 12),
                  padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 2),
                  decoration: BoxDecoration(
                    color: scheme.surfaceContainerHighest.withValues(alpha: 0.65),
                    borderRadius: BorderRadius.circular(6),
                  ),
                  child: Text(
                    song.codec,
                    style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: scheme.onSurfaceVariant),
                  ),
                ),
              IconButton(
                tooltip: song.isFavorite ? 'Remove favorite' : 'Favorite',
                visualDensity: VisualDensity.compact,
                onPressed: () => widget.appState.toggleFavorite(song),
                icon: Icon(
                  song.isFavorite ? Icons.favorite_rounded : Icons.favorite_border_rounded,
                  size: 17,
                  color: song.isFavorite
                      ? scheme.primary
                      : (_hovered ? scheme.onSurfaceVariant : Colors.transparent),
                ),
              ),
              SizedBox(
                width: 48,
                child: Text(
                  formatDuration(song.duration),
                  textAlign: TextAlign.end,
                  style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant),
                ),
              ),
              if (widget.trailingAction != null) widget.trailingAction!,
            ],
          ),
        ),
      ),
    );
  }
}
