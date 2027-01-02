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
                        : 'Add a local music folder to start listening on Cadence 7.0.0.',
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
        else
          for (final section in appState.visibleHomeSections)
            ..._buildSection(context, section),
      ],
    );
  }

  List<Widget> _buildSection(BuildContext context, HomeSectionId section) {
    final scheme = Theme.of(context).colorScheme;
    switch (section) {
      case HomeSectionId.quickActions:
        return [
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
                label: 'Stats',
                onTap: () => appState.navigate(NavDestination.stats),
              ),
            ],
          ),
          const SizedBox(height: 26),
        ];

      case HomeSectionId.featuredMixes:
        if (appState.mixes.timeOfDaySongs.isEmpty) return const [];
        return [
          const _SectionHeader(title: 'Featured Mixes'),
          const SizedBox(height: 12),
          SizedBox(
            height: 152,
            child: ListView(
              scrollDirection: Axis.horizontal,
              children: [
                _MixBannerCard(
                  title: 'For This Hour',
                  subtitle: '${appState.mixes.timeOfDaySongs.length} tracks picked for now',
                  colors: const [Color(0xFF5D3C36), Color(0xFF261716)],
                  icon: Icons.schedule_rounded,
                  useMornyeStyle: appState.mornyeFeaturedMixes,
                  onTap: () => appState.audio
                      .playQueue(appState.mixes.timeOfDaySongs, shuffle: true),
                ),
                const SizedBox(width: 14),
                _MixBannerCard(
                  title: 'Rediscover',
                  subtitle: '${appState.mixes.rediscoverSongs.length} tracks to revisit',
                  colors: const [Color(0xFF493B5B), Color(0xFF1C1626)],
                  icon: Icons.history_rounded,
                  useMornyeStyle: appState.mornyeFeaturedMixes,
                  onTap: () => appState.audio
                      .playQueue(appState.mixes.rediscoverSongs, shuffle: true),
                ),
                const SizedBox(width: 14),
                _MixBannerCard(
                  title: 'Your Mix',
                  subtitle: '${appState.mixes.yourMixSongs.length} favorites & top picks',
                  colors: const [Color(0xFF25484E), Color(0xFF112126)],
                  icon: Icons.auto_awesome_rounded,
                  useMornyeStyle: appState.mornyeFeaturedMixes,
                  onTap: () => appState.audio
                      .playQueue(appState.mixes.yourMixSongs, shuffle: true),
                ),
              ],
            ),
          ),
          const SizedBox(height: 26),
        ];

      case HomeSectionId.recentlyPlayed:
        final recent = appState.mixes.rediscoverSongs.take(14).toList();
        if (recent.isEmpty) return const [];
        return [
          _SectionHeader(
            title: 'Recently Played',
            onSeeAll: () => appState.navigate(NavDestination.songs),
          ),
          const SizedBox(height: 12),
          SizedBox(
            height: 212,
            child: ListView.separated(
              scrollDirection: Axis.horizontal,
              itemCount: recent.length,
              separatorBuilder: (_, _) => const SizedBox(width: 14),
              itemBuilder: (context, i) => _SquareSongCard(
                song: recent[i],
                onTap: () => appState.audio.playQueue(recent, startIndex: i),
              ),
            ),
          ),
          const SizedBox(height: 26),
        ];

      case HomeSectionId.topAlbums:
        if (appState.albums.isEmpty) return const [];
        return [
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
                if (appState.mornyeTopAlbums) {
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
          const SizedBox(height: 26),
        ];

      case HomeSectionId.artists:
        if (appState.artists.isEmpty) return const [];
        return [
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
          const SizedBox(height: 26),
        ];

      case HomeSectionId.recentlyAdded:
        return [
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
          const SizedBox(height: 26),
        ];

      case HomeSectionId.topTracks:
        final top = appState.mixes.yourMixSongs.take(12).toList();
        if (top.isEmpty) return const [];
        return [
          _SectionHeader(
            title: 'Top Tracks',
            onSeeAll: () => appState.navigate(NavDestination.stats),
          ),
          const SizedBox(height: 12),
          SizedBox(
            height: 212,
            child: ListView.separated(
              scrollDirection: Axis.horizontal,
              itemCount: top.length,
              separatorBuilder: (_, _) => const SizedBox(width: 14),
              itemBuilder: (context, i) => _SquareSongCard(
                song: top[i],
                onTap: () => appState.audio.playQueue(top, startIndex: i),
              ),
            ),
          ),
          const SizedBox(height: 26),
        ];

      case HomeSectionId.favorites:
        if (appState.favorites.isEmpty) return const [];
        return [
          _SectionHeader(
            title: 'Favorites',
            onSeeAll: () => appState.audio.playQueue(appState.favorites, startIndex: 0),
          ),
          const SizedBox(height: 12),
          SizedBox(
            height: 214,
            child: ListView.separated(
              scrollDirection: Axis.horizontal,
              itemCount: appState.favorites.take(14).length,
              separatorBuilder: (_, _) => const SizedBox(width: 14),
              itemBuilder: (context, i) {
                final song = appState.favorites[i];
                if (appState.mornyeFavorites) {
                  return MornyeAlbumStageCard(
                    album: AlbumSummary(
                      name: song.title,
                      artist: song.artist,
                      songCount: 1,
                      totalDurationMs: song.durationMs,
                      artworkPath: song.artworkPath,
                    ),
                    isActiveAlbum: appState.audio.currentSong?.id == song.id,
                    isPlaying: appState.audio.isPlaying,
                    onOpen: () =>
                        appState.audio.playQueue(appState.favorites, startIndex: i),
                    onPlay: () {
                      if (appState.audio.currentSong?.id == song.id) {
                        appState.audio.togglePlayPause();
                      } else {
                        appState.audio.playQueue(appState.favorites, startIndex: i);
                      }
                    },
                  );
                }
                return _SquareSongCard(
                  song: song,
                  onTap: () => appState.audio.playQueue(appState.favorites, startIndex: i),
                );
              },
            ),
          ),
          const SizedBox(height: 26),
        ];

      case HomeSectionId.listeningStats:
        return [
          _SectionHeader(
            title: 'Listening Stats',
            onSeeAll: () => appState.navigate(NavDestination.stats),
          ),
          const SizedBox(height: 10),
          Container(
            padding: const EdgeInsets.all(18),
            decoration: BoxDecoration(
              color: scheme.surfaceContainer,
              borderRadius: BorderRadius.circular(24),
            ),
            child: Wrap(
              spacing: 28,
              runSpacing: 12,
              children: [
                _MiniStat('Tracks', '${appState.summary.songCount}'),
                _MiniStat('Albums', '${appState.summary.albumCount}'),
                _MiniStat('Artists', '${appState.summary.artistCount}'),
                _MiniStat('Total Plays', '${appState.stats.totalPlays}'),
              ],
            ),
          ),
          const SizedBox(height: 26),
        ];

      case HomeSectionId.playlists:
        if (appState.playlists.isEmpty) return const [];
        return [
          _SectionHeader(
            title: 'Playlists',
            onSeeAll: () => appState.navigate(NavDestination.playlists),
          ),
          const SizedBox(height: 12),
          SizedBox(
            height: 164,
            child: ListView.separated(
              scrollDirection: Axis.horizontal,
              itemCount: appState.playlists.take(12).length,
              separatorBuilder: (_, _) => const SizedBox(width: 14),
              itemBuilder: (context, i) {
                final pl = appState.playlists[i];
                return InkWell(
                  borderRadius: BorderRadius.circular(20),
                  onTap: () => appState.openDetail(DetailRoute.playlist(pl)),
                  child: Container(
                    width: 184,
                    padding: const EdgeInsets.all(16),
                    decoration: BoxDecoration(
                      color: scheme.surfaceContainer,
                      borderRadius: BorderRadius.circular(22),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Icon(Icons.queue_music_rounded, color: scheme.primary, size: 28),
                        const Spacer(),
                        Text(
                          pl.name,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15),
                        ),
                        Text(
                          '${pl.songCount} tracks',
                          style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
                        ),
                      ],
                    ),
                  ),
                );
              },
            ),
          ),
          const SizedBox(height: 26),
        ];
    }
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
    this.useMornyeStyle = false,
  });
  final String title;
  final String subtitle;
  final List<Color> colors;
  final IconData icon;
  final VoidCallback onTap;
  final bool useMornyeStyle;

  @override
  Widget build(BuildContext context) {
    final content = Ink(
      width: 260,
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: colors,
        ),
      ),
      padding: EdgeInsets.fromLTRB(16, 16, useMornyeStyle ? 68 : 16, 16),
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
    );

    if (!useMornyeStyle) {
      return Material(
        borderRadius: BorderRadius.circular(24),
        clipBehavior: Clip.antiAlias,
        child: InkWell(onTap: onTap, child: content),
      );
    }

    return SizedBox(
      width: 260,
      child: Stack(
        clipBehavior: Clip.none,
        children: [
          Positioned.fill(
            child: ClipPath(
              clipper: const MornyeNotchedCardClipper(
                cornerRadius: 26,
                buttonRadius: 28,
                notchGap: 6,
              ),
              child: Material(
                color: Colors.transparent,
                child: InkWell(onTap: onTap, child: content),
              ),
            ),
          ),
          Positioned(
            right: -1,
            bottom: -1,
            child: MornyeMorphPlayButton(
              isActive: false,
              isPlaying: false,
              size: 54,
              tooltip: 'Play $title',
              onPressed: onTap,
            ),
          ),
        ],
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
            'Welcome to Cadence 7.0.0',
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

class _MiniStat extends StatelessWidget {
  const _MiniStat(this.label, this.value);
  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          value,
          style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w700),
        ),
        Text(
          label,
          style: TextStyle(fontSize: 12, color: scheme.onSurfaceVariant),
        ),
      ],
    );
  }
}
