import 'package:desktop_drop/desktop_drop.dart';
import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../../app/app_state.dart';
import '../pages/albums_page.dart';
import '../pages/artists_page.dart';
import '../pages/equalizer_page.dart';
import '../pages/home_page.dart';
import '../pages/library_extra_pages.dart';
import '../pages/licenses_page.dart';
import '../pages/playlists_page.dart';
import '../pages/settings_page.dart';
import '../pages/songs_page.dart';
import '../widgets/cadence_pill_sidebar.dart';
import '../widgets/cadence_player_widgets.dart';

class DesktopShell extends StatefulWidget {
  const DesktopShell({super.key, required this.appState});
  final CadenceAppState appState;

  @override
  State<DesktopShell> createState() => _DesktopShellState();
}

class _DesktopShellState extends State<DesktopShell> {
  bool _isDraggingFiles = false;
  bool _hoveringResizeGutter = false;

  Future<void> _pickMusicFolder() async {
    final path = await FilePicker.getDirectoryPath(dialogTitle: 'Add Music Folder');
    if (path != null && path.isNotEmpty) {
      await widget.appState.addMusicFolder(path);
    }
  }

  Widget _buildActivePage() {
    final app = widget.appState;
    final detail = app.detail;
    if (detail != null) {
      if (detail.album != null) return AlbumDetailPage(appState: app, album: detail.album!);
      if (detail.artistName != null) {
        return ArtistDetailPage(appState: app, artistName: detail.artistName!);
      }
      if (detail.playlist != null) {
        return PlaylistDetailPage(appState: app, playlist: detail.playlist!);
      }
      if (detail.genre != null) return GenreDetailPage(appState: app, genre: detail.genre!);
      if (detail.folderPath != null) {
        return FolderDetailPage(appState: app, folderPath: detail.folderPath!);
      }
    }

    return switch (app.destination) {
      NavDestination.home => HomePage(appState: app),
      NavDestination.songs => SongsPage(appState: app),
      NavDestination.playlists => PlaylistsPage(appState: app),
      NavDestination.folders => FoldersPage(appState: app),
      NavDestination.albums => AlbumsPage(appState: app),
      NavDestination.artists => ArtistsPage(appState: app),
      NavDestination.genres => GenresPage(appState: app),
      NavDestination.queue => QueuePage(appState: app),
      NavDestination.stats => StatsPage(appState: app),
      NavDestination.equalizer => EqualizerPage(appState: app),
      NavDestination.search => SearchPage(appState: app),
      NavDestination.settings => SettingsPage(appState: app),
      NavDestination.licenses => LicensesPage(appState: app),
    };
  }

  Map<ShortcutActivator, VoidCallback> _buildShortcuts() {
    final app = widget.appState;
    final audio = app.audio;

    bool isTyping() {
      final ctx = FocusManager.instance.primaryFocus?.context;
      if (ctx == null) return false;
      return ctx.widget is EditableText;
    }

    return {
      const SingleActivator(LogicalKeyboardKey.space): () {
        if (!isTyping()) audio.togglePlayPause();
      },
      const SingleActivator(LogicalKeyboardKey.arrowRight, control: true): audio.skipNext,
      const SingleActivator(LogicalKeyboardKey.arrowLeft, control: true): audio.skipPrevious,
      const SingleActivator(LogicalKeyboardKey.arrowRight): () {
        if (!isTyping()) audio.seek(audio.position + const Duration(seconds: 5));
      },
      const SingleActivator(LogicalKeyboardKey.arrowLeft): () {
        if (!isTyping()) audio.seek(audio.position - const Duration(seconds: 5));
      },
      const SingleActivator(LogicalKeyboardKey.arrowUp, control: true): () =>
          audio.setVolume(audio.unmutedVolume + 0.05),
      const SingleActivator(LogicalKeyboardKey.arrowDown, control: true): () =>
          audio.setVolume(audio.unmutedVolume - 0.05),
      const SingleActivator(LogicalKeyboardKey.keyM): () {
        if (!isTyping()) audio.toggleMute();
      },
      const SingleActivator(LogicalKeyboardKey.keyS): () {
        if (!isTyping()) audio.toggleShuffle();
      },
      const SingleActivator(LogicalKeyboardKey.keyR): () {
        if (!isTyping()) audio.cycleRepeatMode();
      },
      const SingleActivator(LogicalKeyboardKey.keyK, control: true): () =>
          app.navigate(NavDestination.search),
      const SingleActivator(LogicalKeyboardKey.keyL, control: true): app.openLyricsPane,
      const SingleActivator(LogicalKeyboardKey.keyQ, control: true, shift: true):
          app.openQueuePane,
      const SingleActivator(LogicalKeyboardKey.keyO, control: true): _pickMusicFolder,
      const SingleActivator(LogicalKeyboardKey.f11): app.toggleFullScreenPlayer,
      const SingleActivator(LogicalKeyboardKey.escape): () {
        if (app.sidebarOverlayOpen) {
          app.closeSidebarOverlay();
        } else if (app.playerPresentation == PlayerPresentation.fullScreen) {
          app.setPlayerPresentation(PlayerPresentation.sidePanel);
        } else if (app.detail != null) {
          app.closeDetail();
        }
      },
      const SingleActivator(LogicalKeyboardKey.digit1, control: true): () =>
          app.navigate(NavDestination.home),
      const SingleActivator(LogicalKeyboardKey.digit2, control: true): () =>
          app.navigate(NavDestination.songs),
      const SingleActivator(LogicalKeyboardKey.digit3, control: true): () =>
          app.navigate(NavDestination.playlists),
      const SingleActivator(LogicalKeyboardKey.digit4, control: true): () =>
          app.navigate(NavDestination.folders),
      const SingleActivator(LogicalKeyboardKey.digit5, control: true): () =>
          app.navigate(NavDestination.albums),
      const SingleActivator(LogicalKeyboardKey.digit6, control: true): () =>
          app.navigate(NavDestination.artists),
      const SingleActivator(LogicalKeyboardKey.digit7, control: true): () =>
          app.navigate(NavDestination.genres),
    };
  }

  @override
  Widget build(BuildContext context) {
    final app = widget.appState;
    final audio = app.audio;
    final scheme = Theme.of(context).colorScheme;

    return CallbackShortcuts(
      bindings: _buildShortcuts(),
      child: Focus(
        autofocus: true,
        child: DropTarget(
          onDragEntered: (_) => setState(() => _isDraggingFiles = true),
          onDragExited: (_) => setState(() => _isDraggingFiles = false),
          onDragDone: (details) async {
            setState(() => _isDraggingFiles = false);
            final paths = details.files.map((f) => f.path).where((p) => p.isNotEmpty).toList();
            await app.handleDroppedPaths(paths);
          },
          child: Scaffold(
            backgroundColor: scheme.surfaceContainerLowest,
            body: LayoutBuilder(
              builder: (context, constraints) {
                final isCompactWindow = constraints.maxWidth < 1000;
                final showSidePanel =
                    app.playerPresentation == PlayerPresentation.sidePanel &&
                        audio.hasTrack &&
                        constraints.maxWidth >= 820;
                final showMiniPlayer = audio.hasTrack &&
                    app.playerPresentation == PlayerPresentation.mini;

                return Stack(
                  children: [
                    // Primary desktop split layout
                    Padding(
                      padding: const EdgeInsets.all(12),
                      child: Row(
                        children: [
                          // Left: Fixed pill sidebar (collapsed icon-only when narrow)
                          CadencePillSidebar(
                            currentDestination: app.destination,
                            expanded: isCompactWindow ? false : app.sidebarExpanded,
                            onToggleExpand: () =>
                                app.toggleSidebar(isOverlay: isCompactWindow),
                            onSelect: app.navigate,
                          ),
                          const SizedBox(width: 12),
                          // Center: Main browsing area (pushes cleanly when side panel opens!)
                          Expanded(
                            child: Stack(
                              children: [
                                Container(
                                  decoration: BoxDecoration(
                                    color: scheme.surfaceContainerLow,
                                    borderRadius: BorderRadius.circular(28),
                                    border: Border.all(
                                      color: scheme.outlineVariant.withValues(alpha: 0.2),
                                    ),
                                  ),
                                  child: ClipRRect(
                                    borderRadius: BorderRadius.circular(28),
                                    child: Column(
                                      children: [
                                        // Top desktop utility header bar
                                        _TopBar(appState: app),
                                        if (app.scanProgress.scanning)
                                          _ScanProgressBanner(progress: app.scanProgress),
                                        if (audio.lastError != null)
                                          _BannerNotice(
                                            message: audio.lastError!,
                                            icon: Icons.warning_amber_rounded,
                                            color: scheme.errorContainer,
                                            textColor: scheme.onErrorContainer,
                                            onDismiss: audio.clearError,
                                          )
                                        else if (app.statusMessage != null)
                                          _BannerNotice(
                                            message: app.statusMessage!,
                                            icon: Icons.info_outline_rounded,
                                            color: scheme.secondaryContainer,
                                            textColor: scheme.onSecondaryContainer,
                                            onDismiss: app.clearStatusMessage,
                                          ),
                                        Expanded(child: _buildActivePage()),
                                      ],
                                    ),
                                  ),
                                ),
                                // Floating bottom-center mini-player capsule
                                if (showMiniPlayer)
                                  Positioned(
                                    left: 16,
                                    right: 16,
                                    bottom: 18,
                                    child: Center(
                                      child: CadenceFloatingMiniPlayer(
                                        audio: audio,
                                        onExpand: () => app.setPlayerPresentation(
                                          PlayerPresentation.sidePanel,
                                        ),
                                      ),
                                    ),
                                  ),
                              ],
                            ),
                          ),
                          // Right: Draggable gutter + pushed expanded player panel
                          if (showSidePanel) ...[
                            MouseRegion(
                              cursor: SystemMouseCursors.resizeColumn,
                              onEnter: (_) => setState(() => _hoveringResizeGutter = true),
                              onExit: (_) => setState(() => _hoveringResizeGutter = false),
                              child: GestureDetector(
                                behavior: HitTestBehavior.translucent,
                                onHorizontalDragUpdate: (d) {
                                  app.setSidePanelWidth(app.sidePanelWidth - d.delta.dx);
                                },
                                onHorizontalDragEnd: (_) {
                                  app.setSidePanelWidth(app.sidePanelWidth, persist: true);
                                },
                                child: SizedBox(
                                  width: 14,
                                  child: Center(
                                    child: AnimatedContainer(
                                      duration: const Duration(milliseconds: 160),
                                      width: _hoveringResizeGutter ? 4 : 2,
                                      height: _hoveringResizeGutter ? 56 : 34,
                                      decoration: BoxDecoration(
                                        color: _hoveringResizeGutter
                                            ? scheme.primary.withValues(alpha: 0.75)
                                            : scheme.outlineVariant.withValues(alpha: 0.45),
                                        borderRadius: BorderRadius.circular(4),
                                      ),
                                    ),
                                  ),
                                ),
                              ),
                            ),
                            SizedBox(
                              width: app.sidePanelWidth.clamp(
                                300.0,
                                (constraints.maxWidth * 0.46).clamp(300.0, 500.0),
                              ),
                              child: CadenceSidePlayerPanel(
                                appState: app,
                                audio: audio,
                              ),
                            ),
                          ],
                        ],
                      ),
                    ),

                    // Narrow-window overlay pill sidebar
                    if (isCompactWindow && app.sidebarOverlayOpen) ...[
                      Positioned.fill(
                        child: GestureDetector(
                          onTap: app.closeSidebarOverlay,
                          child: Container(
                            color: scheme.scrim.withValues(alpha: 0.42),
                          ),
                        ),
                      ),
                      Positioned(
                        left: 12,
                        top: 12,
                        bottom: 12,
                        child: CadencePillSidebar(
                          currentDestination: app.destination,
                          expanded: true,
                          isOverlay: true,
                          onToggleExpand: app.closeSidebarOverlay,
                          onSelect: app.navigate,
                        ),
                      ),
                    ],

                    // Full-screen 3-segment player overlay
                    if (app.playerPresentation == PlayerPresentation.fullScreen &&
                        audio.hasTrack)
                      Positioned.fill(
                        child: CadenceFullScreenPlayer(
                          appState: app,
                          audio: audio,
                        ),
                      ),

                    // Drag-and-drop overlay indicator
                    if (_isDraggingFiles)
                      Positioned.fill(
                        child: Container(
                          color: scheme.primaryContainer.withValues(alpha: 0.85),
                          alignment: Alignment.center,
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(Icons.library_add_rounded, size: 64, color: scheme.onPrimaryContainer),
                              const SizedBox(height: 12),
                              Text(
                                'Drop music files or folders to add & play',
                                style: TextStyle(
                                  fontSize: 22,
                                  fontWeight: FontWeight.w700,
                                  color: scheme.onPrimaryContainer,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                  ],
                );
              },
            ),
          ),
        ),
      ),
    );
  }
}

class _TopBar extends StatelessWidget {
  const _TopBar({required this.appState});
  final CadenceAppState appState;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Padding(
      padding: const EdgeInsets.fromLTRB(20, 14, 16, 4),
      child: Row(
        children: [
          InkWell(
            borderRadius: BorderRadius.circular(22),
            onTap: () => appState.navigate(NavDestination.search),
            child: Container(
              width: 300,
              height: 40,
              padding: const EdgeInsets.symmetric(horizontal: 14),
              decoration: BoxDecoration(
                color: scheme.surfaceContainer,
                borderRadius: BorderRadius.circular(22),
                border: Border.all(color: scheme.outlineVariant.withValues(alpha: 0.28)),
              ),
              child: Row(
                children: [
                  Icon(Icons.search_rounded, size: 18, color: scheme.onSurfaceVariant),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      'Search library…',
                      style: TextStyle(color: scheme.onSurfaceVariant, fontSize: 13.5),
                    ),
                  ),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                    decoration: BoxDecoration(
                      color: scheme.surfaceContainerHighest,
                      borderRadius: BorderRadius.circular(6),
                    ),
                    child: Text(
                      'Ctrl+K',
                      style: TextStyle(fontSize: 10.5, fontWeight: FontWeight.w600, color: scheme.onSurfaceVariant),
                    ),
                  ),
                ],
              ),
            ),
          ),
          const Spacer(),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
            decoration: BoxDecoration(
              color: scheme.secondaryContainer.withValues(alpha: 0.7),
              borderRadius: BorderRadius.circular(99),
            ),
            child: Text(
              'Windows 6.8.1 Beta',
              style: TextStyle(
                fontSize: 11,
                fontWeight: FontWeight.w700,
                color: scheme.onSecondaryContainer,
              ),
            ),
          ),
          const SizedBox(width: 6),
          IconButton(
            tooltip: 'Toggle window fullscreen',
            onPressed: appState.toggleWindowFullscreen,
            icon: Icon(
              appState.isWindowFullscreen
                  ? Icons.fullscreen_exit_rounded
                  : Icons.fullscreen_rounded,
              size: 20,
            ),
          ),
        ],
      ),
    );
  }
}

class _ScanProgressBanner extends StatelessWidget {
  const _ScanProgressBanner({required this.progress});
  final dynamic progress;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Container(
      margin: const EdgeInsets.fromLTRB(20, 8, 20, 0),
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
      decoration: BoxDecoration(
        color: scheme.primaryContainer.withValues(alpha: 0.55),
        borderRadius: BorderRadius.circular(14),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const SizedBox(width: 14, height: 14, child: CircularProgressIndicator(strokeWidth: 2)),
              const SizedBox(width: 10),
              Text(
                'Scanning library: ${progress.scannedFiles} / ${progress.totalFiles}',
                style: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600, color: scheme.onPrimaryContainer),
              ),
            ],
          ),
          const SizedBox(height: 6),
          LinearProgressIndicator(value: progress.fraction),
        ],
      ),
    );
  }
}

class _BannerNotice extends StatelessWidget {
  const _BannerNotice({
    required this.message,
    required this.icon,
    required this.color,
    required this.textColor,
    required this.onDismiss,
  });
  final String message;
  final IconData icon;
  final Color color;
  final Color textColor;
  final VoidCallback onDismiss;

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.fromLTRB(20, 8, 20, 0),
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
      decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(14)),
      child: Row(
        children: [
          Icon(icon, size: 17, color: textColor),
          const SizedBox(width: 8),
          Expanded(
            child: Text(
              message,
              maxLines: 2,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(fontSize: 12.5, color: textColor),
            ),
          ),
          IconButton(
            visualDensity: VisualDensity.compact,
            onPressed: onDismiss,
            icon: Icon(Icons.close_rounded, size: 16, color: textColor),
          ),
        ],
      ),
    );
  }
}
