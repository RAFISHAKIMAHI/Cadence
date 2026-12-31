import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../models/library_models.dart';
import '../widgets/artwork_widget.dart';
import '../widgets/song_row.dart';

class PlaylistsPage extends StatelessWidget {
  const PlaylistsPage({super.key, required this.appState});
  final CadenceAppState appState;

  Future<void> _showCreateDialog(BuildContext context) async {
    final controller = TextEditingController();
    final name = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('New Playlist'),
        content: TextField(
          controller: controller,
          autofocus: true,
          decoration: const InputDecoration(hintText: 'Playlist name'),
          onSubmitted: (v) => Navigator.pop(ctx, v.trim()),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
          FilledButton(
            onPressed: () => Navigator.pop(ctx, controller.text.trim()),
            child: const Text('Create'),
          ),
        ],
      ),
    );
    if (name != null && name.isNotEmpty) {
      await appState.createPlaylist(name);
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    // Muted Material 3 accent play button matching Cadence Android v6.8.1
    final playBg = Color.lerp(
      scheme.primaryContainer,
      scheme.surfaceContainerHigh,
      0.28,
    )!
        .withValues(alpha: 0.92);

    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Row(
          children: [
            Text('Playlists', style: Theme.of(context).textTheme.headlineMedium),
            const Spacer(),
            FilledButton.icon(
              onPressed: () => _showCreateDialog(context),
              icon: const Icon(Icons.add_rounded, size: 18),
              label: const Text('New Playlist'),
            ),
          ],
        ),
        const SizedBox(height: 18),
        // Favorites & History hero cards
        Row(
          children: [
            Expanded(
              child: _HeroPlaylistTile(
                title: 'Favorites',
                subtitle: '${appState.favorites.length} tracks',
                icon: Icons.favorite_rounded,
                gradient: [scheme.primaryContainer, scheme.secondaryContainer],
                fgColor: scheme.onPrimaryContainer,
                onTap: () {
                  if (appState.favorites.isNotEmpty) {
                    appState.audio.playQueue(appState.favorites);
                  }
                },
              ),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: _HeroPlaylistTile(
                title: 'History',
                subtitle: '${appState.stats.recentlyPlayed.length} recently played',
                icon: Icons.history_rounded,
                gradient: [scheme.tertiaryContainer, scheme.surfaceContainerHighest],
                fgColor: scheme.onTertiaryContainer,
                onTap: () {
                  if (appState.stats.recentlyPlayed.isNotEmpty) {
                    appState.audio.playQueue(appState.stats.recentlyPlayed);
                  }
                },
              ),
            ),
          ],
        ),
        const SizedBox(height: 24),
        if (appState.playlists.isEmpty)
          Center(
            child: Padding(
              padding: const EdgeInsets.all(32),
              child: Text(
                'Create your first playlist to organize your favorite tracks.',
                style: TextStyle(color: scheme.onSurfaceVariant),
              ),
            ),
          )
        else
          GridView.builder(
            shrinkWrap: true,
            physics: const NeverScrollableScrollPhysics(),
            gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
              maxCrossAxisExtent: 220,
              mainAxisSpacing: 18,
              crossAxisSpacing: 18,
              childAspectRatio: 0.8,
            ),
            itemCount: appState.playlists.length,
            itemBuilder: (context, i) {
              final pl = appState.playlists[i];
              return InkWell(
                borderRadius: BorderRadius.circular(20),
                onTap: () => appState.openDetail(DetailRoute.playlist(pl)),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Expanded(
                      child: Stack(
                        fit: StackFit.expand,
                        children: [
                          PlaylistCoverWidget(
                            artPaths: pl.coverArtPaths,
                            borderRadius: 20,
                            tintColor: pl.coverColorArgb != null
                                ? Color(pl.coverColorArgb!)
                                : null,
                          ),
                          Positioned(
                            left: 10,
                            bottom: 10,
                            child: Material(
                              color: playBg,
                              shape: const CircleBorder(),
                              child: InkWell(
                                customBorder: const CircleBorder(),
                                onTap: () async {
                                  final tracks =
                                      await appState.backend.getPlaylistSongs(pl.id);
                                  await appState.audio.playQueue(tracks);
                                },
                                child: Padding(
                                  padding: const EdgeInsets.all(8),
                                  child: Icon(
                                    Icons.play_arrow_rounded,
                                    size: 20,
                                    color: scheme.onPrimaryContainer,
                                  ),
                                ),
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 8),
                    Text(
                      pl.name,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14),
                    ),
                    Text(
                      '${pl.songCount} tracks • ${formatDuration(Duration(milliseconds: pl.totalDurationMs))}',
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
                    ),
                  ],
                ),
              );
            },
          ),
      ],
    );
  }
}

class _HeroPlaylistTile extends StatelessWidget {
  const _HeroPlaylistTile({
    required this.title,
    required this.subtitle,
    required this.icon,
    required this.gradient,
    required this.fgColor,
    required this.onTap,
  });
  final String title;
  final String subtitle;
  final IconData icon;
  final List<Color> gradient;
  final Color fgColor;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      borderRadius: BorderRadius.circular(24),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Ink(
          height: 112,
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: gradient,
            ),
          ),
          padding: const EdgeInsets.all(20),
          child: Row(
            children: [
              Icon(icon, size: 34, color: fgColor),
              const SizedBox(width: 14),
              Expanded(
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(title, style: TextStyle(fontSize: 19, fontWeight: FontWeight.w700, color: fgColor)),
                    Text(subtitle, style: TextStyle(fontSize: 12.5, color: fgColor.withValues(alpha: 0.78))),
                  ],
                ),
              ),
              Icon(Icons.play_circle_fill_rounded, size: 36, color: fgColor.withValues(alpha: 0.85)),
            ],
          ),
        ),
      ),
    );
  }
}

class PlaylistDetailPage extends StatefulWidget {
  const PlaylistDetailPage({super.key, required this.appState, required this.playlist});
  final CadenceAppState appState;
  final PlaylistSummary playlist;

  @override
  State<PlaylistDetailPage> createState() => _PlaylistDetailPageState();
}

class _PlaylistDetailPageState extends State<PlaylistDetailPage> {
  List<Song> _tracks = const [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void didUpdateWidget(covariant PlaylistDetailPage oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.playlist.id != widget.playlist.id) _load();
  }

  Future<void> _load() async {
    final res = await widget.appState.backend.getPlaylistSongs(widget.playlist.id);
    if (!mounted) return;
    setState(() => _tracks = res);
  }

  Future<void> _rename() async {
    final c = TextEditingController(text: widget.playlist.name);
    final name = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Rename Playlist'),
        content: TextField(controller: c, autofocus: true),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
          FilledButton(onPressed: () => Navigator.pop(ctx, c.text.trim()), child: const Text('Save')),
        ],
      ),
    );
    if (name != null && name.isNotEmpty) {
      await widget.appState.renamePlaylist(widget.playlist.id, name);
    }
  }

  @override
  Widget build(BuildContext context) {
    final pl = widget.appState.playlists
        .firstWhere((p) => p.id == widget.playlist.id, orElse: () => widget.playlist);
    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Align(
          alignment: Alignment.centerLeft,
          child: TextButton.icon(
            onPressed: widget.appState.closeDetail,
            icon: const Icon(Icons.arrow_back_rounded, size: 18),
            label: const Text('Back'),
          ),
        ),
        const SizedBox(height: 12),
        Row(
          children: [
            PlaylistCoverWidget(artPaths: pl.coverArtPaths, size: 164, borderRadius: 22),
            const SizedBox(width: 24),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(pl.name, style: Theme.of(context).textTheme.displaySmall),
                  const SizedBox(height: 6),
                  Text('${_tracks.length} tracks', style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant)),
                  const SizedBox(height: 16),
                  Wrap(
                    spacing: 10,
                    children: [
                      FilledButton.icon(
                        onPressed: _tracks.isEmpty ? null : () => widget.appState.audio.playQueue(_tracks),
                        icon: const Icon(Icons.play_arrow_rounded),
                        label: const Text('Play'),
                      ),
                      FilledButton.tonalIcon(
                        onPressed: _rename,
                        icon: const Icon(Icons.edit_rounded, size: 18),
                        label: const Text('Rename'),
                      ),
                      OutlinedButton.icon(
                        onPressed: () => widget.appState.deletePlaylist(pl.id),
                        icon: const Icon(Icons.delete_outline_rounded, size: 18),
                        label: const Text('Delete'),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
        const SizedBox(height: 24),
        for (var i = 0; i < _tracks.length; i++)
          SongRow(
            song: _tracks[i],
            appState: widget.appState,
            trackNumber: i + 1,
            onPlay: () => widget.appState.audio.playQueue(_tracks, startIndex: i),
            trailingAction: IconButton(
              tooltip: 'Remove from playlist',
              icon: const Icon(Icons.remove_circle_outline_rounded, size: 18),
              onPressed: () async {
                await widget.appState.removeSongFromPlaylist(pl.id, _tracks[i].id);
                await _load();
              },
            ),
          ),
      ],
    );
  }
}
