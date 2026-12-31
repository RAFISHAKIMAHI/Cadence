import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../models/library_models.dart';
import '../widgets/artwork_widget.dart';
import '../widgets/song_row.dart';

class ArtistsPage extends StatelessWidget {
  const ArtistsPage({super.key, required this.appState});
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
              Text('Artists', style: Theme.of(context).textTheme.headlineMedium),
              const SizedBox(width: 10),
              Text('${appState.artists.length}', style: TextStyle(color: scheme.onSurfaceVariant)),
              const Spacer(),
              DropdownButton<String>(
                value: appState.artistsSort,
                underline: const SizedBox.shrink(),
                borderRadius: BorderRadius.circular(14),
                onChanged: (v) {
                  if (v != null) appState.setArtistsSort(v);
                },
                items: const [
                  DropdownMenuItem(value: 'name', child: Text('Name')),
                  DropdownMenuItem(value: 'song_count', child: Text('Most Tracks')),
                  DropdownMenuItem(value: 'most_played', child: Text('Most Played')),
                ],
              ),
            ],
          ),
        ),
        Expanded(
          child: appState.artists.isEmpty
              ? Center(
                  child: Text('No artists yet.', style: TextStyle(color: scheme.onSurfaceVariant)),
                )
              : GridView.builder(
                  padding: const EdgeInsets.fromLTRB(24, 8, 24, 110),
                  gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
                    maxCrossAxisExtent: 190,
                    mainAxisSpacing: 18,
                    crossAxisSpacing: 18,
                    childAspectRatio: 0.78,
                  ),
                  itemCount: appState.artists.length,
                  itemBuilder: (context, i) {
                    final artist = appState.artists[i];
                    return InkWell(
                      borderRadius: BorderRadius.circular(20),
                      onTap: () => appState.openDetail(DetailRoute.artist(artist.name)),
                      child: Column(
                        children: [
                          Expanded(
                            child: AspectRatio(
                              aspectRatio: 1,
                              child: ArtworkWidget(
                                path: artist.artworkPath,
                                circular: true,
                                fallbackIcon: Icons.person_rounded,
                              ),
                            ),
                          ),
                          const SizedBox(height: 8),
                          Text(
                            artist.name,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            textAlign: TextAlign.center,
                            style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5),
                          ),
                          Text(
                            '${artist.albumCount} albums • ${artist.songCount} tracks',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(fontSize: 11.5, color: scheme.onSurfaceVariant),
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

class ArtistDetailPage extends StatefulWidget {
  const ArtistDetailPage({super.key, required this.appState, required this.artistName});
  final CadenceAppState appState;
  final String artistName;

  @override
  State<ArtistDetailPage> createState() => _ArtistDetailPageState();
}

class _ArtistDetailPageState extends State<ArtistDetailPage> {
  ArtistDetail? _detail;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void didUpdateWidget(covariant ArtistDetailPage oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.artistName != widget.artistName) _load();
  }

  Future<void> _load() async {
    final res = await widget.appState.backend.getArtistDetail(widget.artistName);
    if (!mounted) return;
    setState(() => _detail = res);
  }

  @override
  Widget build(BuildContext context) {
    final d = _detail;
    final scheme = Theme.of(context).colorScheme;
    if (d == null) {
      return const Center(child: CircularProgressIndicator());
    }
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
            ArtworkWidget(
              path: d.artist.artworkPath,
              size: 140,
              circular: true,
              fallbackIcon: Icons.person_rounded,
            ),
            const SizedBox(width: 24),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('ARTIST', style: TextStyle(fontSize: 11.5, letterSpacing: 1.0, fontWeight: FontWeight.w700, color: scheme.primary)),
                  const SizedBox(height: 6),
                  Text(d.artist.name, style: Theme.of(context).textTheme.displaySmall),
                  const SizedBox(height: 4),
                  Text(
                    '${d.albums.length} albums • ${d.songs.length} tracks',
                    style: TextStyle(color: scheme.onSurfaceVariant),
                  ),
                  const SizedBox(height: 14),
                  Wrap(
                    spacing: 10,
                    children: [
                      FilledButton.icon(
                        onPressed: d.songs.isEmpty ? null : () => widget.appState.audio.playQueue(d.songs),
                        icon: const Icon(Icons.play_arrow_rounded),
                        label: const Text('Play All'),
                      ),
                      FilledButton.tonalIcon(
                        onPressed: d.songs.isEmpty
                            ? null
                            : () => widget.appState.audio.playQueue(d.songs, shuffle: true),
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
        if (d.albums.isNotEmpty) ...[
          const SizedBox(height: 28),
          Text('Albums', style: Theme.of(context).textTheme.titleLarge),
          const SizedBox(height: 12),
          SizedBox(
            height: 196,
            child: ListView.separated(
              scrollDirection: Axis.horizontal,
              itemCount: d.albums.length,
              separatorBuilder: (_, _) => const SizedBox(width: 14),
              itemBuilder: (context, i) {
                final a = d.albums[i];
                return InkWell(
                  borderRadius: BorderRadius.circular(18),
                  onTap: () => widget.appState.openDetail(DetailRoute.album(a)),
                  child: SizedBox(
                    width: 148,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        ArtworkWidget(path: a.artworkPath, size: 148, borderRadius: 18, fallbackIcon: Icons.album_rounded),
                        const SizedBox(height: 6),
                        Text(a.name, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w600)),
                        Text(a.year != null && a.year! > 0 ? '${a.year}' : '${a.songCount} tracks', style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant)),
                      ],
                    ),
                  ),
                );
              },
            ),
          ),
        ],
        const SizedBox(height: 24),
        Text('Tracks', style: Theme.of(context).textTheme.titleLarge),
        const SizedBox(height: 8),
        for (var i = 0; i < d.songs.length; i++)
          SongRow(
            song: d.songs[i],
            appState: widget.appState,
            onPlay: () => widget.appState.audio.playQueue(d.songs, startIndex: i),
          ),
      ],
    );
  }
}
