import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../widgets/song_row.dart';

class SongsPage extends StatefulWidget {
  const SongsPage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  State<SongsPage> createState() => _SongsPageState();
}

class _SongsPageState extends State<SongsPage> {
  String _filter = '';

  @override
  Widget build(BuildContext context) {
    final app = widget.appState;
    final scheme = Theme.of(context).colorScheme;
    final q = _filter.trim().toLowerCase();
    final list = q.isEmpty
        ? app.songs
        : app.songs
            .where((s) =>
                s.title.toLowerCase().contains(q) ||
                s.artist.toLowerCase().contains(q) ||
                s.album.toLowerCase().contains(q))
            .toList();

    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(24, 16, 24, 12),
          child: Row(
            children: [
              Text('Songs', style: Theme.of(context).textTheme.headlineMedium),
              const SizedBox(width: 10),
              Text('${list.length}', style: TextStyle(color: scheme.onSurfaceVariant)),
              const Spacer(),
              SizedBox(
                width: 220,
                child: TextField(
                  onChanged: (v) => setState(() => _filter = v),
                  decoration: InputDecoration(
                    hintText: 'Filter songs…',
                    prefixIcon: const Icon(Icons.filter_list_rounded, size: 18),
                    isDense: true,
                    filled: true,
                    fillColor: scheme.surfaceContainer,
                    border: OutlineInputBorder(
                      borderRadius: BorderRadius.circular(20),
                      borderSide: BorderSide.none,
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              DropdownButton<String>(
                value: app.songsSort,
                underline: const SizedBox.shrink(),
                borderRadius: BorderRadius.circular(14),
                onChanged: (v) {
                  if (v != null) app.setSongsSort(v);
                },
                items: const [
                  DropdownMenuItem(value: 'title', child: Text('Title')),
                  DropdownMenuItem(value: 'artist', child: Text('Artist')),
                  DropdownMenuItem(value: 'album', child: Text('Album')),
                  DropdownMenuItem(value: 'date_added', child: Text('Recently Added')),
                  DropdownMenuItem(value: 'most_played', child: Text('Most Played')),
                  DropdownMenuItem(value: 'duration', child: Text('Duration')),
                ],
              ),
              const SizedBox(width: 8),
              FilledButton.tonalIcon(
                onPressed: list.isEmpty
                    ? null
                    : () => app.audio.playQueue(list, startIndex: 0, shuffle: true),
                icon: const Icon(Icons.shuffle_rounded, size: 18),
                label: const Text('Shuffle'),
              ),
            ],
          ),
        ),
        Expanded(
          child: list.isEmpty
              ? Center(
                  child: Text(
                    'No songs match your filter.',
                    style: TextStyle(color: scheme.onSurfaceVariant),
                  ),
                )
              : ListView.builder(
                  padding: const EdgeInsets.fromLTRB(16, 0, 16, 110),
                  itemCount: list.length,
                  itemBuilder: (context, i) => SongRow(
                    song: list[i],
                    appState: app,
                    onPlay: () => app.audio.playQueue(list, startIndex: i),
                  ),
                ),
        ),
      ],
    );
  }
}
