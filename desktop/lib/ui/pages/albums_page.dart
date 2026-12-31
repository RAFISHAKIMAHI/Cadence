import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../models/library_models.dart';
import '../widgets/artwork_widget.dart';
import '../widgets/song_row.dart';

class AlbumsPage extends StatelessWidget {
  const AlbumsPage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(24, 16, 24, 12),
          child: Row(
            children: [
              Text('Albums', style: Theme.of(context).textTheme.headlineMedium),
              const SizedBox(width: 10),
              Text('${appState.albums.length}', style: TextStyle(color: scheme.onSurfaceVariant)),
              const Spacer(),
              DropdownButton<String>(
                value: appState.albumsSort,
                underline: const SizedBox.shrink(),
                borderRadius: BorderRadius.circular(14),
                onChanged: (v) {
                  if (v != null) appState.setAlbumsSort(v);
                },
                items: const [
                  DropdownMenuItem(value: 'title', child: Text('Title')),
                  DropdownMenuItem(value: 'artist', child: Text('Artist')),
                  DropdownMenuItem(value: 'year', child: Text('Year')),
                  DropdownMenuItem(value: 'date_added', child: Text('Recently Added')),
                  DropdownMenuItem(value: 'most_played', child: Text('Most Played')),
                ],
              ),
            ],
          ),
        ),
        Expanded(
          child: appState.albums.isEmpty
              ? Center(
                  child: Text('No albums yet.', style: TextStyle(color: scheme.onSurfaceVariant)),
                )
              : GridView.builder(
                  padding: const EdgeInsets.fromLTRB(24, 4, 24, 110),
                  gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
                    maxCrossAxisExtent: 210,
                    mainAxisSpacing: 18,
                    crossAxisSpacing: 18,
                    childAspectRatio: 0.78,
                  ),
                  itemCount: appState.albums.length,
                  itemBuilder: (context, i) {
                    final album = appState.albums[i];
                    return InkWell(
                      borderRadius: BorderRadius.circular(20),
                      onTap: () => appState.openDetail(DetailRoute.album(album)),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Expanded(
                            child: AspectRatio(
                              aspectRatio: 1,
                              child: ArtworkWidget(
                                path: album.artworkPath,
                                borderRadius: 20,
                                fallbackIcon: Icons.album_rounded,
                              ),
                            ),
                          ),
                          const SizedBox(height: 8),
                          Text(
                            album.name,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5),
                          ),
                          Text(
                            '${album.artist}${album.year != null && album.year! > 0 ? ' • ${album.year}' : ''}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
                          ),
                        ],
                      ),
                    );
                  },
                ),
        ),
      ],
    );
  }
}

class AlbumDetailPage extends StatefulWidget {
  const AlbumDetailPage({super.key, required this.appState, required this.album});
  final CadenceAppState appState;
  final AlbumSummary album;

  @override
  State<AlbumDetailPage> createState() => _AlbumDetailPageState();
}

class _AlbumDetailPageState extends State<AlbumDetailPage> {
  List<Song> _tracks = const [];
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void didUpdateWidget(covariant AlbumDetailPage oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.album.name != widget.album.name ||
        oldWidget.album.artist != widget.album.artist) {
      _load();
    }
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    final res = await widget.appState.backend
        .getAlbumSongs(widget.album.name, artist: widget.album.artist);
    if (!mounted) return;
    setState(() {
      _tracks = res;
      _loading = false;
    });
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final album = widget.album;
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
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            ArtworkWidget(
              path: album.artworkPath,
              size: 186,
              borderRadius: 24,
              fallbackIcon: Icons.album_rounded,
            ),
            const SizedBox(width: 24),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('ALBUM', style: TextStyle(fontSize: 11.5, letterSpacing: 1.0, fontWeight: FontWeight.w700, color: scheme.primary)),
                  const SizedBox(height: 6),
                  Text(album.name, style: Theme.of(context).textTheme.displaySmall),
                  const SizedBox(height: 4),
                  Text(
                    '${album.artist}${album.year != null && album.year! > 0 ? ' • ${album.year}' : ''} • ${album.songCount} tracks • ${formatDuration(Duration(milliseconds: album.totalDurationMs))}',
                    style: TextStyle(color: scheme.onSurfaceVariant, fontSize: 13.5),
                  ),
                  const SizedBox(height: 18),
                  Wrap(
                    spacing: 10,
                    children: [
                      FilledButton.icon(
                        onPressed: _tracks.isEmpty ? null : () => widget.appState.audio.playQueue(_tracks),
                        icon: const Icon(Icons.play_arrow_rounded),
                        label: const Text('Play'),
                      ),
                      FilledButton.tonalIcon(
                        onPressed: _tracks.isEmpty
                            ? null
                            : () => widget.appState.audio.playQueue(_tracks, shuffle: true),
                        icon: const Icon(Icons.shuffle_rounded),
                        label: const Text('Shuffle'),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
        const SizedBox(height: 24),
        if (_loading)
          const Center(child: Padding(padding: EdgeInsets.all(24), child: CircularProgressIndicator()))
        else
          for (var i = 0; i < _tracks.length; i++)
            SongRow(
              song: _tracks[i],
              appState: widget.appState,
              trackNumber: _tracks[i].trackNumber ?? (i + 1),
              onPlay: () => widget.appState.audio.playQueue(_tracks, startIndex: i),
            ),
      ],
    );
  }
}
