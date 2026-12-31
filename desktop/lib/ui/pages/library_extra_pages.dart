import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../models/library_models.dart';
import '../widgets/artwork_widget.dart';
import '../widgets/song_row.dart';

class FoldersPage extends StatelessWidget {
  const FoldersPage({super.key, required this.appState});
  final CadenceAppState appState;

  Future<void> _addFolder() async {
    final path = await FilePicker.getDirectoryPath(dialogTitle: 'Add Music Folder');
    if (path != null && path.isNotEmpty) {
      await appState.addMusicFolder(path);
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Row(
          children: [
            Text('Folders', style: Theme.of(context).textTheme.headlineMedium),
            const Spacer(),
            FilledButton.tonalIcon(
              onPressed: appState.rescanLibrary,
              icon: const Icon(Icons.refresh_rounded, size: 18),
              label: const Text('Rescan'),
            ),
            const SizedBox(width: 8),
            FilledButton.icon(
              onPressed: _addFolder,
              icon: const Icon(Icons.create_new_folder_rounded, size: 18),
              label: const Text('Add Folder'),
            ),
          ],
        ),
        const SizedBox(height: 18),
        if (appState.watchedFolders.isNotEmpty) ...[
          Text('Watched Music Folders', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 10),
          for (final wf in appState.watchedFolders)
            Card(
              margin: const EdgeInsets.only(bottom: 8),
              child: ListTile(
                leading: Icon(
                  wf.exists ? Icons.folder_copy_rounded : Icons.folder_off_rounded,
                  color: wf.exists ? scheme.primary : scheme.error,
                ),
                title: Text(wf.path, maxLines: 1, overflow: TextOverflow.ellipsis),
                subtitle: Text('${wf.songCount} indexed tracks${wf.exists ? '' : ' • Folder missing'}'),
                trailing: IconButton(
                  tooltip: 'Remove folder from library',
                  icon: const Icon(Icons.delete_outline_rounded),
                  onPressed: () => appState.removeMusicFolder(wf.path),
                ),
              ),
            ),
          const SizedBox(height: 20),
        ],
        Text('Albums & Subfolders', style: Theme.of(context).textTheme.titleMedium),
        const SizedBox(height: 10),
        if (appState.folders.isEmpty)
          Text('No indexed subfolders yet.', style: TextStyle(color: scheme.onSurfaceVariant))
        else
          for (final f in appState.folders)
            Card(
              margin: const EdgeInsets.only(bottom: 8),
              child: ListTile(
                leading: ArtworkWidget(
                  path: f.artworkPath,
                  size: 44,
                  borderRadius: 10,
                  fallbackIcon: Icons.folder_rounded,
                ),
                title: Text(f.name, maxLines: 1, overflow: TextOverflow.ellipsis),
                subtitle: Text(f.path, maxLines: 1, overflow: TextOverflow.ellipsis),
                trailing: Text('${f.songCount} tracks', style: TextStyle(color: scheme.onSurfaceVariant)),
                onTap: () => appState.openDetail(DetailRoute.folder(f.path)),
              ),
            ),
      ],
    );
  }
}

class FolderDetailPage extends StatefulWidget {
  const FolderDetailPage({super.key, required this.appState, required this.folderPath});
  final CadenceAppState appState;
  final String folderPath;

  @override
  State<FolderDetailPage> createState() => _FolderDetailPageState();
}

class _FolderDetailPageState extends State<FolderDetailPage> {
  List<Song> _tracks = const [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await widget.appState.backend.getFolderSongs(widget.folderPath);
    if (mounted) setState(() => _tracks = res);
  }

  @override
  Widget build(BuildContext context) {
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
        const SizedBox(height: 8),
        Text(widget.folderPath, style: Theme.of(context).textTheme.titleLarge),
        const SizedBox(height: 12),
        for (var i = 0; i < _tracks.length; i++)
          SongRow(
            song: _tracks[i],
            appState: widget.appState,
            onPlay: () => widget.appState.audio.playQueue(_tracks, startIndex: i),
          ),
      ],
    );
  }
}

class GenresPage extends StatelessWidget {
  const GenresPage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(24, 16, 24, 12),
          child: Text('Genres', style: Theme.of(context).textTheme.headlineMedium),
        ),
        Expanded(
          child: appState.genres.isEmpty
              ? Center(
                  child: Text('No genre tags indexed yet.', style: TextStyle(color: scheme.onSurfaceVariant)),
                )
              : GridView.builder(
                  padding: const EdgeInsets.fromLTRB(24, 4, 24, 110),
                  gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
                    maxCrossAxisExtent: 240,
                    mainAxisSpacing: 14,
                    crossAxisSpacing: 14,
                    childAspectRatio: 1.85,
                  ),
                  itemCount: appState.genres.length,
                  itemBuilder: (context, i) {
                    final g = appState.genres[i];
                    return Card(
                      clipBehavior: Clip.antiAlias,
                      child: InkWell(
                        onTap: () => appState.openDetail(DetailRoute.genre(g.name)),
                        child: Padding(
                          padding: const EdgeInsets.all(18),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            mainAxisAlignment: MainAxisAlignment.end,
                            children: [
                              Text(g.name, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700)),
                              Text('${g.songCount} tracks', style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant)),
                            ],
                          ),
                        ),
                      ),
                    );
                  },
                ),
        ),
      ],
    );
  }
}

class GenreDetailPage extends StatefulWidget {
  const GenreDetailPage({super.key, required this.appState, required this.genre});
  final CadenceAppState appState;
  final String genre;

  @override
  State<GenreDetailPage> createState() => _GenreDetailPageState();
}

class _GenreDetailPageState extends State<GenreDetailPage> {
  List<Song> _tracks = const [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await widget.appState.backend.getGenreSongs(widget.genre);
    if (mounted) setState(() => _tracks = res);
  }

  @override
  Widget build(BuildContext context) {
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
        const SizedBox(height: 8),
        Row(
          children: [
            Text(widget.genre, style: Theme.of(context).textTheme.headlineMedium),
            const Spacer(),
            FilledButton.icon(
              onPressed: _tracks.isEmpty ? null : () => widget.appState.audio.playQueue(_tracks),
              icon: const Icon(Icons.play_arrow_rounded),
              label: const Text('Play All'),
            ),
          ],
        ),
        const SizedBox(height: 12),
        for (var i = 0; i < _tracks.length; i++)
          SongRow(
            song: _tracks[i],
            appState: widget.appState,
            onPlay: () => widget.appState.audio.playQueue(_tracks, startIndex: i),
          ),
      ],
    );
  }
}

class QueuePage extends StatelessWidget {
  const QueuePage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final audio = appState.audio;
    final queue = audio.queue;
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(24, 16, 24, 12),
          child: Row(
            children: [
              Text('Queue', style: Theme.of(context).textTheme.headlineMedium),
              const SizedBox(width: 10),
              Text('${queue.length}', style: TextStyle(color: scheme.onSurfaceVariant)),
              const Spacer(),
              OutlinedButton.icon(
                onPressed: queue.isEmpty ? null : audio.clearQueue,
                icon: const Icon(Icons.clear_all_rounded, size: 18),
                label: const Text('Clear'),
              ),
            ],
          ),
        ),
        Expanded(
          child: queue.isEmpty
              ? Center(
                  child: Text('Your playback queue is empty.', style: TextStyle(color: scheme.onSurfaceVariant)),
                )
              : ReorderableListView.builder(
                  padding: const EdgeInsets.fromLTRB(16, 0, 16, 110),
                  buildDefaultDragHandles: false,
                  itemCount: queue.length,
                  onReorder: audio.reorderQueue,
                  itemBuilder: (context, i) {
                    final s = queue[i];
                    final isCurrent = i == audio.currentIndex;
                    return ListTile(
                      key: ValueKey('qp_${s.id}_$i'),
                      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                      tileColor: isCurrent ? scheme.primaryContainer.withValues(alpha: 0.36) : null,
                      leading: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          ReorderableDragStartListener(
                            index: i,
                            child: Icon(Icons.drag_handle_rounded, color: scheme.onSurfaceVariant),
                          ),
                          const SizedBox(width: 8),
                          ArtworkWidget(path: s.artworkPath, size: 42, borderRadius: 10),
                        ],
                      ),
                      title: Text(s.title, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontWeight: isCurrent ? FontWeight.w700 : FontWeight.w500)),
                      subtitle: Text('${s.artist} • ${s.album}', maxLines: 1, overflow: TextOverflow.ellipsis),
                      trailing: IconButton(
                        tooltip: 'Remove',
                        icon: const Icon(Icons.close_rounded, size: 18),
                        onPressed: () => audio.removeFromQueue(i),
                      ),
                      onTap: () => audio.jumpToQueueIndex(i),
                    );
                  },
                ),
        ),
      ],
    );
  }
}

class SearchPage extends StatefulWidget {
  const SearchPage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  State<SearchPage> createState() => _SearchPageState();
}

class _SearchPageState extends State<SearchPage> {
  final _controller = TextEditingController();
  SearchResults _results = const SearchResults();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  Future<void> _runSearch(String query) async {
    if (!widget.appState.backend.isAvailable) return;
    final res = await widget.appState.backend.search(query);
    if (mounted) setState(() => _results = res);
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Text('Search', style: Theme.of(context).textTheme.headlineMedium),
        const SizedBox(height: 14),
        TextField(
          controller: _controller,
          autofocus: true,
          onChanged: _runSearch,
          decoration: InputDecoration(
            hintText: 'Search tracks, albums, artists, or playlists…',
            prefixIcon: const Icon(Icons.search_rounded),
            filled: true,
            fillColor: scheme.surfaceContainer,
            border: OutlineInputBorder(
              borderRadius: BorderRadius.circular(24),
              borderSide: BorderSide.none,
            ),
          ),
        ),
        const SizedBox(height: 20),
        if (_results.songs.isNotEmpty) ...[
          Text('Songs', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          for (var i = 0; i < _results.songs.length; i++)
            SongRow(
              song: _results.songs[i],
              appState: widget.appState,
              onPlay: () => widget.appState.audio.playQueue(_results.songs, startIndex: i),
            ),
        ],
        if (_results.albums.isNotEmpty) ...[
          const SizedBox(height: 18),
          Text('Albums', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          Wrap(
            spacing: 12,
            runSpacing: 12,
            children: [
              for (final a in _results.albums)
                ActionChip(
                  label: Text('${a.name} — ${a.artist}'),
                  onPressed: () => widget.appState.openDetail(DetailRoute.album(a)),
                ),
            ],
          ),
        ],
        if (_results.artists.isNotEmpty) ...[
          const SizedBox(height: 18),
          Text('Artists', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          Wrap(
            spacing: 12,
            runSpacing: 12,
            children: [
              for (final ar in _results.artists)
                ActionChip(
                  label: Text(ar.name),
                  onPressed: () => widget.appState.openDetail(DetailRoute.artist(ar.name)),
                ),
            ],
          ),
        ],
        if (_controller.text.isNotEmpty && _results.isEmpty)
          Padding(
            padding: const EdgeInsets.only(top: 32),
            child: Center(
              child: Text('No results for "${_controller.text}".', style: TextStyle(color: scheme.onSurfaceVariant)),
            ),
          ),
      ],
    );
  }
}

class StatsPage extends StatelessWidget {
  const StatsPage({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  Widget build(BuildContext context) {
    final s = appState.stats;
    final listenHours = (s.totalListenMs / 3600000.0).toStringAsFixed(1);
    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Text('Listening Stats', style: Theme.of(context).textTheme.headlineMedium),
        const SizedBox(height: 18),
        Wrap(
          spacing: 14,
          runSpacing: 14,
          children: [
            _StatCard(label: 'Total Plays', value: '${s.totalPlays}', icon: Icons.play_circle_outline_rounded),
            _StatCard(label: 'Listening Time', value: '$listenHours hrs', icon: Icons.schedule_rounded),
            _StatCard(label: 'Tracks Played', value: '${s.uniqueSongsPlayed}', icon: Icons.music_note_rounded),
            _StatCard(label: 'Library Size', value: '${s.library.songCount} tracks', icon: Icons.library_music_rounded),
          ],
        ),
        if (s.topSongs.isNotEmpty) ...[
          const SizedBox(height: 26),
          Text('Top Tracks', style: Theme.of(context).textTheme.titleLarge),
          const SizedBox(height: 8),
          for (var i = 0; i < s.topSongs.length; i++)
            SongRow(
              song: s.topSongs[i],
              appState: appState,
              trackNumber: i + 1,
              onPlay: () => appState.audio.playQueue(s.topSongs, startIndex: i),
            ),
        ],
      ],
    );
  }
}

class _StatCard extends StatelessWidget {
  const _StatCard({required this.label, required this.value, required this.icon});
  final String label;
  final String value;
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      width: 200,
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        color: scheme.surfaceContainer,
        borderRadius: BorderRadius.circular(22),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, color: scheme.primary, size: 24),
          const SizedBox(height: 10),
          Text(value, style: const TextStyle(fontSize: 24, fontWeight: FontWeight.w700)),
          Text(label, style: TextStyle(fontSize: 12.5, color: scheme.onSurfaceVariant)),
        ],
      ),
    );
  }
}
