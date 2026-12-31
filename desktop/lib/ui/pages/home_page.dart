import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';

import '../../app/app_state.dart';
import '../../models/library_models.dart';
import '../widgets/artwork_widget.dart';
import '../widgets/mornye_stage_carousel.dart';

class HomePage extends StatelessWidget {
  const HomePage({super.key, required this.appState});
  final CadenceAppState appState;

  String _greeting() {
    final h = DateTime.now().hour;
    if (h < 12) return 'Good morning';
    if (h < 17) return 'Good afternoon';
    return 'Good evening';
  }

  Future<void> _addFolder(BuildContext context) async {
    final path = await FilePicker.getDirectoryPath(dialogTitle: 'Select Music Folder');
    if (path != null && path.isNotEmpty) {
      await appState.addMusicFolder(path);
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final hasLibrary = appState.songs.isNotEmpty;

    return ListView(
      padding: const EdgeInsets.fromLTRB(24, 16, 24, 110),
      children: [
        Row(
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    _greeting(),
                    style: Theme.of(context).textTheme.displaySmall,
                  ),
                  const SizedBox(height: 4),
                  Text(
                    hasLibrary
                        ? '${appState.summary.songCount} tracks • ${appState.summary.albumCount} albums • ${appState.summary.artistCount} artists'
                        : 'Add a local music folder to start listening on Cadence 6.8.1 Beta.',
                    style: TextStyle(color: scheme.onSurfaceVariant, fontSize: 13.5),
                  ),
                ],
              ),
            ),
            FilledButton.tonalIcon(
              onPressed: () => _addFolder(context),
              icon: const Icon(Icons.create_new_folder_outlined, size: 18),
              label: const Text('Add Folder'),
            ),
            const SizedBox(width: 8),
            if (hasLibrary)
              FilledButton.icon(
                onPressed: () =>
                    appState.audio.playQueue(appState.songs, startIndex: 0, shuffle: true),
                icon: const Icon(Icons.shuffle_rounded, size: 18),
                label: const Text('Shuffle All'),
              ),
          ],
        ),
        const SizedBox(height: 22),
        if (!hasLibrary)
          _EmptyHomeCard(
            onAddFolder: () => _addFolder(context),
            onOpenSettings: () => appState.navigate(NavDestination.settings),
          )
        else ...[
          // Quick actions row
          Wrap(
            spacing: 10,
            runSpacing: 10,
            children: [
              _QuickActionChip(
                icon: Icons.favorite_rounded,
                label: 'Favorites (${appState.favorites.length})',
                onTap: () {
                  if (appState.favorites.isNotEmpty) {
                    appState.audio.playQueue(appState.favorites, startIndex: 0);
                  }
                },
              ),
              _QuickActionChip(
                icon: Icons.refresh_rounded,
                label: 'Rescan Library',
                onTap: appState.rescanLibrary,
              ),
              _QuickActionChip(
                icon: Icons.equalizer_rounded,
                label: appState.audio.equalizer.enabled
                    ? 'EQ: ${appState.audio.equalizer.presetName.toUpperCase()}'
                    : 'Equalizer',
                onTap: () => appState.navigate(NavDestination.equalizer),
              ),
              _QuickActionChip(
                icon: Icons.bar_chart_rounded,
                label: 'Listening Stats',
                onTap: () => appState.navigate(NavDestination.stats),
              ),
            ],
          ),
          const SizedBox(height: 28),
          // Featured Mixes row
          if (appState.mixes.timeOfDaySongs.isNotEmpty) ...[
            _SectionHeader(title: 'Featured Mixes'),
            const SizedBox(height: 12),
            SizedBox(
              height: 146,
              child: ListView(
                scrollDirection: Axis.horizontal,
                children: [
                  _MixBannerCard(
                    title: 'For This Hour',
                    subtitle: '${appState.mixes.timeOfDaySongs.length} tracks picked for now',
                    colors: const [Color(0xFF5D3C36), Color(0xFF261716)],
                    icon: Icons.schedule_rounded,
                    onTap: () => appState.audio
                        .playQueue(appState.mixes.timeOfDaySongs, shuffle: true),
                  ),
                  const SizedBox(width: 14),
                  _MixBannerCard(
                    title: 'Rediscover',
                    subtitle: '${appState.mixes.rediscoverSongs.length} tracks to revisit',
                    colors: const [Color(0xFF493B5B), Color(0xFF1C1626)],
                    icon: Icons.history_rounded,
                    onTap: () => appState.audio
                        .playQueue(appState.mixes.rediscoverSongs, shuffle: true),
                  ),
                  const SizedBox(width: 14),
                  _MixBannerCard(
                    title: 'Your Mix',
                    subtitle: '${appState.mixes.yourMixSongs.length} favorites & top picks',
                    colors: const [Color(0xFF25484E), Color(0xFF112126)],
                    icon: Icons.auto_awesome_rounded,
                    onTap: () => appState.audio
                        .playQueue(appState.mixes.yourMixSongs, shuffle: true),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 28),
          ],
          // Top Albums (Mornye-style notched stage carousel with morphing cookie button)
          if (appState.albums.isNotEmpty) ...[
            _SectionHeader(
              title: 'Top Albums',
              onSeeAll: () => appState.navigate(NavDestination.albums),
            ),
            const SizedBox(height: 12),
            SizedBox(
              height: 214,
              child: ListView.separated(
                scrollDirection: Axis.horizontal,
                itemCount: appState.albums.take(12).length,
                separatorBuilder: (_, _) => const SizedBox(width: 14),
                itemBuilder: (context, i) {
                  final album = appState.albums[i];
                  final current = appState.audio.currentSong;
                  final isActiveAlbum = current != null &&
                      current.album == album.name &&
                      current.albumArtist == album.artist;
                  if (appState.mornyeStageCards) {
                    return MornyeAlbumStageCard(
                      album: album,
                      isActiveAlbum: isActiveAlbum,
                      isPlaying: appState.audio.isPlaying,
                      onOpen: () => appState.openDetail(DetailRoute.album(album)),
                      onPlay: () async {
                        if (isActiveAlbum) {
                          await appState.audio.togglePlayPause();
                        } else {
                          final tracks = await appState.backend
                              .getAlbumSongs(album.name, artist: album.artist);
                          await appState.audio.playQueue(tracks);
                        }
                      },
                    );
                  }
                  return _StandardAlbumCard(
                    album: album,
                    onTap: () => appState.openDetail(DetailRoute.album(album)),
                  );
                },
              ),
            ),
            const SizedBox(height: 28),
          ],
          // Recently Added
          _SectionHeader(
            title: 'Recently Added',
            onSeeAll: () => appState.navigate(NavDestination.songs),
          ),
          const SizedBox(height: 12),
          SizedBox(
            height: 212,
            child: ListView.separated(
              scrollDirection: Axis.horizontal,
              itemCount: appState.songs.take(16).length,
              separatorBuilder: (_, _) => const SizedBox(width: 14),
              itemBuilder: (context, i) {
                final song = appState.songs[i];
                return _SquareSongCard(
                  song: song,
                  onTap: () => appState.audio.playQueue(appState.songs, startIndex: i),
                );
              },
            ),
          ),
          if (appState.artists.isNotEmpty) ...[
            const SizedBox(height: 28),
            _SectionHeader(
              title: 'Artists',
              onSeeAll: () => appState.navigate(NavDestination.artists),
            ),
            const SizedBox(height: 12),
            SizedBox(
              height: 170,
              child: ListView.separated(
                scrollDirection: Axis.horizontal,
                itemCount: appState.artists.take(14).length,
                separatorBuilder: (_, _) => const SizedBox(width: 16),
                itemBuilder: (context, i) {
                  final artist = appState.artists[i];
                  return InkWell(
                    borderRadius: BorderRadius.circular(18),
                    onTap: () => appState.openDetail(DetailRoute.artist(artist.name)),
                    child: SizedBox(
                      width: 126,
                      child: Column(
                        children: [
                          ArtworkWidget(
                            path: artist.artworkPath,
                            size: 118,
                            circular: true,
                            fallbackIcon: Icons.person_rounded,
                          ),
                          const SizedBox(height: 8),
                          Text(
                            artist.name,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            textAlign: TextAlign.center,
                            style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
                          ),
                        ],
                      ),
                    ),
                  );
                },
              ),
            ),
          ],
        ],
      ],
    );
  }
}

class _SectionHeader extends StatelessWidget {
  const _SectionHeader({required this.title, this.onSeeAll});
  final String title;
  final VoidCallback? onSeeAll;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Text(title, style: Theme.of(context).textTheme.titleLarge),
        const Spacer(),
        if (onSeeAll != null)
          TextButton(
            onPressed: onSeeAll,
            child: const Text('See all'),
          ),
      ],
    );
  }
}

class _QuickActionChip extends StatelessWidget {
  const _QuickActionChip({required this.icon, required this.label, required this.onTap});
  final IconData icon;
  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return ActionChip(
      avatar: Icon(icon, size: 17),
      label: Text(label),
      onPressed: onTap,
      shape: const StadiumBorder(),
    );
  }
}

class _MixBannerCard extends StatelessWidget {
  const _MixBannerCard({
    required this.title,
    required this.subtitle,
    required this.colors,
    required this.icon,
    required this.onTap,
  });
  final String title;
  final String subtitle;
  final List<Color> colors;
  final IconData icon;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      borderRadius: BorderRadius.circular(24),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Ink(
          width: 260,
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topLeft,
              end: Alignment.bottomRight,
              colors: colors,
            ),
          ),
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Icon(icon, color: Colors.white.withValues(alpha: 0.85), size: 28),
              const Spacer(),
              Text(
                title,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 19,
                  fontWeight: FontWeight.w700,
                ),
              ),
              const SizedBox(height: 2),
              Text(
                subtitle,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: TextStyle(color: Colors.white.withValues(alpha: 0.78), fontSize: 12.5),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _SquareSongCard extends StatelessWidget {
  const _SquareSongCard({required this.song, required this.onTap});
  final Song song;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return InkWell(
      borderRadius: BorderRadius.circular(18),
      onTap: onTap,
      child: SizedBox(
        width: 152,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            ArtworkWidget(path: song.artworkPath, size: 152, borderRadius: 18),
            const SizedBox(height: 8),
            Text(
              song.title,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5),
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
    );
  }
}

class _StandardAlbumCard extends StatelessWidget {
  const _StandardAlbumCard({required this.album, required this.onTap});
  final AlbumSummary album;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return InkWell(
      borderRadius: BorderRadius.circular(20),
      onTap: onTap,
      child: SizedBox(
        width: 170,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            ArtworkWidget(path: album.artworkPath, size: 162, borderRadius: 20, fallbackIcon: Icons.album_rounded),
            const SizedBox(height: 6),
            Text(album.name, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w600)),
            Text(album.artist, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant)),
          ],
        ),
      ),
    );
  }
}

class _EmptyHomeCard extends StatelessWidget {
  const _EmptyHomeCard({required this.onAddFolder, required this.onOpenSettings});
  final VoidCallback onAddFolder;
  final VoidCallback onOpenSettings;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      padding: const EdgeInsets.all(36),
      decoration: BoxDecoration(
        color: scheme.surfaceContainer,
        borderRadius: BorderRadius.circular(28),
        border: Border.all(color: scheme.outlineVariant.withValues(alpha: 0.3)),
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          ClipRRect(
            borderRadius: BorderRadius.circular(18),
            child: Image.asset('assets/images/cadence_logo.png', width: 72, height: 72),
          ),
          const SizedBox(height: 18),
          Text(
            'Welcome to Cadence 6.8.1 Beta',
            style: Theme.of(context).textTheme.headlineSmall,
          ),
          const SizedBox(height: 8),
          ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 460),
            child: Text(
              'Choose a music folder — or drag and drop audio files and folders right onto this window — to index your local library in Rust and play with libmpv.',
              textAlign: TextAlign.center,
              style: TextStyle(color: scheme.onSurfaceVariant, height: 1.45),
            ),
          ),
          const SizedBox(height: 22),
          Wrap(
            spacing: 12,
            children: [
              FilledButton.icon(
                onPressed: onAddFolder,
                icon: const Icon(Icons.create_new_folder_rounded),
                label: const Text('Add Music Folder'),
              ),
              OutlinedButton.icon(
                onPressed: onOpenSettings,
                icon: const Icon(Icons.tune_rounded),
                label: const Text('Audio & Library Settings'),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
