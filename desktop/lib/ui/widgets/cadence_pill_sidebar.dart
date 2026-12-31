import 'package:flutter/material.dart';

import '../../app/app_state.dart';

class _NavEntry {
  const _NavEntry(this.destination, this.label, this.icon, this.selectedIcon);
  final NavDestination destination;
  final String label;
  final IconData icon;
  final IconData selectedIcon;
}

const _primaryItems = [
  _NavEntry(NavDestination.home, 'Home', Icons.home_outlined, Icons.home_rounded),
  _NavEntry(NavDestination.songs, 'Songs', Icons.music_note_outlined, Icons.music_note_rounded),
  _NavEntry(NavDestination.playlists, 'Playlists', Icons.queue_music_outlined, Icons.queue_music_rounded),
  _NavEntry(NavDestination.folders, 'Folders', Icons.folder_outlined, Icons.folder_rounded),
  _NavEntry(NavDestination.albums, 'Albums', Icons.album_outlined, Icons.album_rounded),
  _NavEntry(NavDestination.artists, 'Artists', Icons.person_outline_rounded, Icons.person_rounded),
  _NavEntry(NavDestination.genres, 'Genres', Icons.category_outlined, Icons.category_rounded),
];

const _secondaryItems = [
  _NavEntry(NavDestination.queue, 'Queue', Icons.playlist_play_rounded, Icons.playlist_play_rounded),
  _NavEntry(NavDestination.stats, 'Stats', Icons.bar_chart_outlined, Icons.bar_chart_rounded),
  _NavEntry(NavDestination.equalizer, 'Equalizer', Icons.equalizer_rounded, Icons.equalizer_rounded),
];

/// Pill-shaped collapsible navigation sidebar faithfully adapting Cadence's
/// `TabletPillNavigationSidebar.kt` for Windows desktop interaction.
class CadencePillSidebar extends StatelessWidget {
  const CadencePillSidebar({
    super.key,
    required this.currentDestination,
    required this.expanded,
    required this.onToggleExpand,
    required this.onSelect,
    this.isOverlay = false,
  });

  final NavDestination currentDestination;
  final bool expanded;
  final VoidCallback onToggleExpand;
  final ValueChanged<NavDestination> onSelect;
  final bool isOverlay;

  static const double collapsedWidth = 66;
  static const double expandedWidth = 198;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final targetWidth = expanded ? expandedWidth : collapsedWidth;

    return AnimatedContainer(
      duration: const Duration(milliseconds: 240),
      curve: Curves.easeOutCubic,
      width: targetWidth,
      decoration: BoxDecoration(
        color: scheme.surfaceContainer,
        borderRadius: BorderRadius.circular(30),
        border: Border.all(
          color: scheme.outlineVariant.withValues(alpha: isOverlay ? 0.45 : 0.25),
        ),
        boxShadow: isOverlay
            ? [
                BoxShadow(
                  color: Colors.black.withValues(alpha: 0.32),
                  blurRadius: 28,
                  offset: const Offset(0, 12),
                ),
              ]
            : null,
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(30),
        child: LayoutBuilder(
          builder: (context, constraints) {
            final showExpanded = expanded && constraints.maxWidth >= 130;
            return Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 12),
              child: Column(
                children: [
                  // Top hamburger trigger + brand mark
                  SizedBox(
                    height: 44,
                    child: Row(
                      mainAxisAlignment: showExpanded
                          ? MainAxisAlignment.start
                          : MainAxisAlignment.center,
                      children: [
                        Tooltip(
                          message: expanded ? 'Collapse navigation' : 'Expand navigation',
                          child: IconButton(
                            onPressed: onToggleExpand,
                            icon: const Icon(Icons.menu_rounded),
                            color: scheme.onSurface,
                            padding: EdgeInsets.zero,
                            style: IconButton.styleFrom(
                              minimumSize: const Size(40, 40),
                              fixedSize: const Size(40, 40),
                              tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(18),
                              ),
                            ),
                          ),
                        ),
                        if (showExpanded) ...[
                          const SizedBox(width: 6),
                          Expanded(
                            child: Row(
                              children: [
                                ClipRRect(
                                  borderRadius: BorderRadius.circular(6),
                                  child: Image.asset(
                                    'assets/images/cadence_logo.png',
                                    width: 22,
                                    height: 22,
                                  ),
                                ),
                                const SizedBox(width: 8),
                                const Flexible(
                                  child: Text(
                                    'Cadence',
                                    overflow: TextOverflow.ellipsis,
                                    style: TextStyle(
                                      fontWeight: FontWeight.w700,
                                      fontSize: 15,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ],
                      ],
                    ),
                  ),
                  const SizedBox(height: 8),
                  Expanded(
                    child: SingleChildScrollView(
                      child: Column(
                        children: [
                          // Primary nav items
                          for (final item in _primaryItems)
                            _SidebarNavButton(
                              entry: item,
                              selected: currentDestination == item.destination,
                              expanded: showExpanded,
                              onTap: () => onSelect(item.destination),
                            ),
                          Padding(
                            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                            child: Divider(
                              height: 1,
                              color: scheme.outlineVariant.withValues(alpha: 0.4),
                            ),
                          ),
                          // Secondary nav items
                          for (final item in _secondaryItems)
                            _SidebarNavButton(
                              entry: item,
                              selected: currentDestination == item.destination,
                              expanded: showExpanded,
                              onTap: () => onSelect(item.destination),
                            ),
                        ],
                      ),
                    ),
                  ),
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                    child: Divider(
                      height: 1,
                      color: scheme.outlineVariant.withValues(alpha: 0.4),
                    ),
                  ),
                  _SidebarNavButton(
                    entry: const _NavEntry(
                      NavDestination.settings,
                      'Settings',
                      Icons.settings_outlined,
                      Icons.settings_rounded,
                    ),
                    selected: currentDestination == NavDestination.settings ||
                        currentDestination == NavDestination.licenses,
                    expanded: showExpanded,
                    onTap: () => onSelect(NavDestination.settings),
                  ),
                  if (showExpanded) ...[
                    const SizedBox(height: 6),
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
                      decoration: BoxDecoration(
                        color: scheme.secondaryContainer.withValues(alpha: 0.65),
                        borderRadius: BorderRadius.circular(99),
                      ),
                      child: Text(
                        '6.8.1 Beta',
                        style: TextStyle(
                          fontSize: 10.5,
                          fontWeight: FontWeight.w600,
                          color: scheme.onSecondaryContainer,
                        ),
                      ),
                    ),
                  ],
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}

class _SidebarNavButton extends StatefulWidget {
  const _SidebarNavButton({
    required this.entry,
    required this.selected,
    required this.expanded,
    required this.onTap,
  });

  final _NavEntry entry;
  final bool selected;
  final bool expanded;
  final VoidCallback onTap;

  @override
  State<_SidebarNavButton> createState() => _SidebarNavButtonState();
}

class _SidebarNavButtonState extends State<_SidebarNavButton> {
  bool _hovered = false;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final bg = widget.selected
        ? scheme.primaryContainer
        : (_hovered ? scheme.surfaceContainerHigh : Colors.transparent);
    final fg = widget.selected ? scheme.onPrimaryContainer : scheme.onSurfaceVariant;

    final pill = Padding(
      padding: const EdgeInsets.symmetric(vertical: 2),
      child: MouseRegion(
        cursor: SystemMouseCursors.click,
        onEnter: (_) => setState(() => _hovered = true),
        onExit: (_) => setState(() => _hovered = false),
        child: GestureDetector(
          onTap: widget.onTap,
          child: AnimatedContainer(
            duration: const Duration(milliseconds: 200),
            curve: Curves.easeOutCubic,
            height: 44,
            decoration: BoxDecoration(
              color: bg,
              borderRadius: BorderRadius.circular(22),
            ),
            padding: EdgeInsets.symmetric(horizontal: widget.expanded ? 12 : 0),
            child: Row(
              mainAxisAlignment:
                  widget.expanded ? MainAxisAlignment.start : MainAxisAlignment.center,
              children: [
                Icon(
                  widget.selected ? widget.entry.selectedIcon : widget.entry.icon,
                  size: 21,
                  color: fg,
                ),
                if (widget.expanded) ...[
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      widget.entry.label,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                        fontSize: 13.5,
                        fontWeight: widget.selected ? FontWeight.w700 : FontWeight.w500,
                        color: fg,
                      ),
                    ),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );

    return widget.expanded
        ? pill
        : Tooltip(
            message: widget.entry.label,
            preferBelow: false,
            waitDuration: const Duration(milliseconds: 250),
            child: pill,
          );
  }
}
