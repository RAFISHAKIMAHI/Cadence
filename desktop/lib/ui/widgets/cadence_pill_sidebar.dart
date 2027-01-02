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

const _settingsEntry = _NavEntry(
  NavDestination.settings,
  'Settings',
  Icons.settings_outlined,
  Icons.settings_rounded,
);

/// Pill-shaped collapsible navigation sidebar matching Cadence Android's
/// `TabletPillNavigationSidebar.kt` 1:1 (including the single sliding rounded
/// `primaryContainer` active-pill indicator with no left-edge bar).
class CadencePillSidebar extends StatefulWidget {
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

  static const double collapsedWidth = 64;
  static const double expandedWidth = 188;
  static const double itemHeight = 46;
  static const double itemCornerRadius = 22;

  @override
  State<CadencePillSidebar> createState() => _CadencePillSidebarState();
}

class _CadencePillSidebarState extends State<CadencePillSidebar> {
  final GlobalKey _stackKey = GlobalKey();
  final Map<NavDestination, GlobalKey> _itemKeys = {};
  final ScrollController _scrollController = ScrollController();

  double? _indicatorY;
  double _indicatorHeight = CadencePillSidebar.itemHeight;
  bool _hamburgerHovered = false;

  GlobalKey _keyFor(NavDestination dest) =>
      _itemKeys.putIfAbsent(dest, () => GlobalKey());

  NavDestination get _activeDestination =>
      widget.currentDestination == NavDestination.licenses
          ? NavDestination.settings
          : widget.currentDestination;

  @override
  void initState() {
    super.initState();
    _scrollController.addListener(_measureActiveItem);
    WidgetsBinding.instance.addPostFrameCallback((_) => _measureActiveItem());
  }

  @override
  void didUpdateWidget(covariant CadencePillSidebar oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.currentDestination != widget.currentDestination ||
        oldWidget.expanded != widget.expanded) {
      WidgetsBinding.instance.addPostFrameCallback((_) => _measureActiveItem());
    }
  }

  @override
  void dispose() {
    _scrollController.removeListener(_measureActiveItem);
    _scrollController.dispose();
    super.dispose();
  }

  void _measureActiveItem() {
    if (!mounted) return;
    final stackBox = _stackKey.currentContext?.findRenderObject() as RenderBox?;
    final itemBox =
        _itemKeys[_activeDestination]?.currentContext?.findRenderObject() as RenderBox?;
    if (stackBox == null || itemBox == null || !stackBox.hasSize || !itemBox.hasSize) {
      if (_indicatorY != null) {
        setState(() => _indicatorY = null);
      }
      return;
    }
    final topLeft = itemBox.localToGlobal(Offset.zero, ancestor: stackBox);
    final nextY = topLeft.dy.clamp(0.0, (stackBox.size.height - itemBox.size.height).clamp(0.0, double.infinity));
    final nextH = itemBox.size.height;
    if (_indicatorY == null ||
        (_indicatorY! - nextY).abs() > 0.5 ||
        (_indicatorHeight - nextH).abs() > 0.5) {
      setState(() {
        _indicatorY = nextY;
        _indicatorHeight = nextH;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final targetWidth =
        widget.expanded ? CadencePillSidebar.expandedWidth : CadencePillSidebar.collapsedWidth;

    // Mirror TabletPillNavigationSidebar.kt tonal blend with no outline border
    final sidebarColor = Color.lerp(
      scheme.surfaceContainerHigh,
      scheme.secondaryContainer,
      0.30,
    )!;

    return AnimatedContainer(
      duration: const Duration(milliseconds: 240),
      curve: Curves.easeOutCubic,
      width: targetWidth,
      decoration: BoxDecoration(
        color: sidebarColor,
        borderRadius: BorderRadius.circular(30),
        boxShadow: widget.isOverlay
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
            final showExpanded = widget.expanded && constraints.maxWidth >= 130;
            final activeDest = _activeDestination;

            return Padding(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 12),
              child: Stack(
                key: _stackKey,
                children: [
                  // Single sliding full-item active pill background (no left-edge indicator)
                  if (_indicatorY != null)
                    AnimatedPositioned(
                      duration: const Duration(milliseconds: 280),
                      curve: Curves.easeOutCubic,
                      left: 0,
                      right: 0,
                      top: _indicatorY!,
                      height: _indicatorHeight,
                      child: DecoratedBox(
                        decoration: BoxDecoration(
                          color: scheme.primaryContainer,
                          borderRadius:
                              BorderRadius.circular(CadencePillSidebar.itemCornerRadius),
                        ),
                      ),
                    ),
                  Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      // Top hamburger trigger — sole expansion/collapse trigger
                      SizedBox(
                        height: 44,
                        child: Row(
                          mainAxisAlignment: showExpanded
                              ? MainAxisAlignment.start
                              : MainAxisAlignment.center,
                          children: [
                            Tooltip(
                              message: widget.expanded
                                  ? 'Collapse navigation'
                                  : 'Expand navigation',
                              child: MouseRegion(
                                cursor: SystemMouseCursors.click,
                                onEnter: (_) => setState(() => _hamburgerHovered = true),
                                onExit: (_) => setState(() => _hamburgerHovered = false),
                                child: AnimatedScale(
                                  scale: _hamburgerHovered ? 1.04 : 1.0,
                                  duration: const Duration(milliseconds: 160),
                                  curve: Curves.easeOutCubic,
                                  child: IconButton(
                                    onPressed: widget.onToggleExpand,
                                    icon: const Icon(Icons.menu_rounded),
                                    color: scheme.onSurface,
                                    padding: EdgeInsets.zero,
                                    style: IconButton.styleFrom(
                                      backgroundColor: _hamburgerHovered
                                          ? scheme.onSurface.withValues(alpha: 0.10)
                                          : (widget.expanded
                                              ? scheme.onSurface.withValues(alpha: 0.06)
                                              : Colors.transparent),
                                      minimumSize: const Size(40, 40),
                                      fixedSize: const Size(40, 40),
                                      tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                                      shape: RoundedRectangleBorder(
                                        borderRadius: BorderRadius.circular(18),
                                      ),
                                    ),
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
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 10),
                        child: Divider(
                          height: 1,
                          color: scheme.outlineVariant.withValues(alpha: 0.30),
                        ),
                      ),
                      Expanded(
                        child: SingleChildScrollView(
                          controller: _scrollController,
                          child: Column(
                            children: [
                              for (var i = 0; i < _primaryItems.length; i++) ...[
                                _SidebarNavButton(
                                  key: _keyFor(_primaryItems[i].destination),
                                  entry: _primaryItems[i],
                                  selected: activeDest == _primaryItems[i].destination,
                                  expanded: showExpanded,
                                  onTap: () => widget.onSelect(_primaryItems[i].destination),
                                ),
                                if (i != _primaryItems.length - 1) const SizedBox(height: 4),
                              ],
                              Padding(
                                padding:
                                    const EdgeInsets.symmetric(horizontal: 10, vertical: 10),
                                child: Divider(
                                  height: 1,
                                  color: scheme.outlineVariant.withValues(alpha: 0.26),
                                ),
                              ),
                              for (var i = 0; i < _secondaryItems.length; i++) ...[
                                _SidebarNavButton(
                                  key: _keyFor(_secondaryItems[i].destination),
                                  entry: _secondaryItems[i],
                                  selected: activeDest == _secondaryItems[i].destination,
                                  expanded: showExpanded,
                                  onTap: () =>
                                      widget.onSelect(_secondaryItems[i].destination),
                                ),
                                if (i != _secondaryItems.length - 1)
                                  const SizedBox(height: 4),
                              ],
                            ],
                          ),
                        ),
                      ),
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 10),
                        child: Divider(
                          height: 1,
                          color: scheme.outlineVariant.withValues(alpha: 0.30),
                        ),
                      ),
                      _SidebarNavButton(
                        key: _keyFor(_settingsEntry.destination),
                        entry: _settingsEntry,
                        selected: activeDest == NavDestination.settings,
                        expanded: showExpanded,
                        onTap: () => widget.onSelect(NavDestination.settings),
                      ),
                      if (showExpanded) ...[
                        const SizedBox(height: 6),
                        Center(
                          child: Container(
                            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
                            decoration: BoxDecoration(
                              color: scheme.secondaryContainer.withValues(alpha: 0.65),
                              borderRadius: BorderRadius.circular(99),
                            ),
                            child: Text(
                              'v7.0.0',
                              style: TextStyle(
                                fontSize: 10.5,
                                fontWeight: FontWeight.w600,
                                color: scheme.onSecondaryContainer,
                              ),
                            ),
                          ),
                        ),
                      ],
                    ],
                  ),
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
    super.key,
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
    final hoverBg = !widget.selected && _hovered
        ? scheme.onSurface.withValues(alpha: 0.08)
        : Colors.transparent;
    final fg = widget.selected ? scheme.onPrimaryContainer : scheme.onSurfaceVariant;

    final pill = MouseRegion(
      cursor: SystemMouseCursors.click,
      onEnter: (_) => setState(() => _hovered = true),
      onExit: (_) => setState(() => _hovered = false),
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: widget.onTap,
        child: AnimatedScale(
          scale: _hovered ? 1.02 : 1.0,
          duration: const Duration(milliseconds: 140),
          curve: Curves.easeOutCubic,
          child: AnimatedContainer(
            duration: const Duration(milliseconds: 180),
            curve: Curves.easeOutCubic,
            height: CadencePillSidebar.itemHeight,
            decoration: BoxDecoration(
              color: hoverBg,
              borderRadius: BorderRadius.circular(CadencePillSidebar.itemCornerRadius),
            ),
            padding: EdgeInsets.symmetric(horizontal: widget.expanded ? 12 : 0),
            child: Row(
              mainAxisAlignment:
                  widget.expanded ? MainAxisAlignment.start : MainAxisAlignment.center,
              children: [
                Icon(
                  widget.selected ? widget.entry.selectedIcon : widget.entry.icon,
                  size: 22,
                  color: fg,
                ),
                if (widget.expanded) ...[
                  const SizedBox(width: 12),
                  Expanded(
                    child: AnimatedSlide(
                      offset: widget.expanded ? Offset.zero : const Offset(-0.15, 0),
                      duration: const Duration(milliseconds: 220),
                      curve: Curves.easeOutCubic,
                      child: Text(
                        widget.entry.label,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          fontSize: 14,
                          fontWeight: widget.selected ? FontWeight.w600 : FontWeight.w500,
                          color: fg,
                        ),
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
