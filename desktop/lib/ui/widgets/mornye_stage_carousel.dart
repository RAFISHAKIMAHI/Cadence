import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../../models/library_models.dart';
import 'artwork_widget.dart';

/// Custom Clipper reproducing Cadence's Mornye-inspired notched bottom-right card shape.
class MornyeNotchedCardClipper extends CustomClipper<Path> {
  const MornyeNotchedCardClipper({
    this.cornerRadius = 28,
    this.buttonRadius = 32,
    this.notchGap = 7,
  });

  final double cornerRadius;
  final double buttonRadius;
  final double notchGap;

  @override
  Path getClip(Size size) {
    final w = size.width;
    final h = size.height;
    final r = cornerRadius.clamp(0.0, math.min(w, h) * 0.45);
    final cx = w - buttonRadius + 2;
    final cy = h - buttonRadius + 4;
    final nr = buttonRadius + notchGap;

    final cardPath = Path()
      ..addRRect(RRect.fromRectAndRadius(Offset.zero & size, Radius.circular(r)));
    final notchCircle = Path()
      ..addOval(Rect.fromCircle(center: Offset(cx, cy), radius: nr));
    return Path.combine(PathOperation.difference, cardPath, notchCircle);
  }

  @override
  bool shouldReclip(covariant MornyeNotchedCardClipper oldClipper) =>
      oldClipper.cornerRadius != cornerRadius ||
      oldClipper.buttonRadius != buttonRadius ||
      oldClipper.notchGap != notchGap;
}

/// Custom Clipper rendering a smooth 9-petal flowery cookie morphing continuously
/// from a pure circle (`morph = 0`) to a 9-lobe flower (`morph = 1`).
class MornyeCookieBorder extends ShapeBorder {
  const MornyeCookieBorder({required this.morph, this.lobes = 9});

  final double morph;
  final int lobes;

  @override
  EdgeInsetsGeometry get dimensions => EdgeInsets.zero;

  @override
  Path getInnerPath(Rect rect, {TextDirection? textDirection}) =>
      getOuterPath(rect, textDirection: textDirection);

  @override
  Path getOuterPath(Rect rect, {TextDirection? textDirection}) {
    final cx = rect.center.dx;
    final cy = rect.center.dy;
    final amp = 0.085 * morph.clamp(0.0, 1.0);
    final baseR = (math.min(rect.width, rect.height) / 2.0) / (1.0 + amp);
    const steps = 128;
    final path = Path();
    for (var i = 0; i <= steps; i++) {
      final theta = (2.0 * math.pi * i) / steps;
      final r = baseR * (1.0 + amp * math.cos(lobes * theta));
      final x = cx + r * math.cos(theta);
      final y = cy + r * math.sin(theta);
      if (i == 0) {
        path.moveTo(x, y);
      } else {
        path.lineTo(x, y);
      }
    }
    path.close();
    return path;
  }

  @override
  void paint(Canvas canvas, Rect rect, {TextDirection? textDirection}) {}

  @override
  ShapeBorder scale(double t) => MornyeCookieBorder(morph: morph, lobes: lobes);
}

/// Cadence's signature Mornye play button: smooth circle when idle/paused,
/// smoothly morphing into a rotating 9-petal flowery cookie while playing
/// with NO static outer clipping.
class MornyeMorphPlayButton extends StatefulWidget {
  const MornyeMorphPlayButton({
    super.key,
    required this.isActive,
    required this.isPlaying,
    required this.onPressed,
    this.size = 62,
    this.tooltip,
  });

  final bool isActive;
  final bool isPlaying;
  final VoidCallback onPressed;
  final double size;
  final String? tooltip;

  @override
  State<MornyeMorphPlayButton> createState() => _MornyeMorphPlayButtonState();
}

class _MornyeMorphPlayButtonState extends State<MornyeMorphPlayButton>
    with SingleTickerProviderStateMixin {
  late final AnimationController _spinController;
  bool _hovered = false;

  @override
  void initState() {
    super.initState();
    _spinController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 18),
    );
    if (widget.isActive && widget.isPlaying) {
      _spinController.repeat();
    }
  }

  @override
  void didUpdateWidget(covariant MornyeMorphPlayButton oldWidget) {
    super.didUpdateWidget(oldWidget);
    final spinning = widget.isActive && widget.isPlaying;
    if (spinning && !_spinController.isAnimating) {
      _spinController.repeat();
    } else if (!spinning && _spinController.isAnimating) {
      _spinController.stop();
    }
  }

  @override
  void dispose() {
    _spinController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final spinning = widget.isActive && widget.isPlaying;
    final bg = widget.isActive ? scheme.primary : scheme.primaryContainer;
    final fg = widget.isActive ? scheme.onPrimary : scheme.onPrimaryContainer;

    final button = MouseRegion(
      cursor: SystemMouseCursors.click,
      onEnter: (_) => setState(() => _hovered = true),
      onExit: (_) => setState(() => _hovered = false),
      child: GestureDetector(
        onTap: widget.onPressed,
        child: TweenAnimationBuilder<double>(
          tween: Tween<double>(end: spinning ? 1.0 : 0.0),
          duration: const Duration(milliseconds: 360),
          curve: Curves.easeOutBack,
          builder: (context, morph, _) {
            return AnimatedScale(
              scale: _hovered ? 1.06 : 1.0,
              duration: const Duration(milliseconds: 160),
              curve: Curves.easeOutCubic,
              child: SizedBox(
                width: widget.size,
                height: widget.size,
                child: Stack(
                  alignment: Alignment.center,
                  children: [
                    AnimatedBuilder(
                      animation: _spinController,
                      builder: (context, _) {
                        return Transform.rotate(
                          angle: morph > 0.01 ? _spinController.value * 2 * math.pi : 0.0,
                          child: Material(
                            color: bg,
                            elevation: 3,
                            shape: MornyeCookieBorder(morph: morph),
                            child: SizedBox(width: widget.size, height: widget.size),
                          ),
                        );
                      },
                    ),
                    Icon(
                      spinning ? Icons.pause_rounded : Icons.play_arrow_rounded,
                      size: widget.size * 0.48,
                      color: fg,
                    ),
                  ],
                ),
              ),
            );
          },
        ),
      ),
    );

    return widget.tooltip != null
        ? Tooltip(message: widget.tooltip!, child: button)
        : button;
  }
}

class MornyeAlbumStageCard extends StatelessWidget {
  const MornyeAlbumStageCard({
    super.key,
    required this.album,
    required this.isActiveAlbum,
    required this.isPlaying,
    required this.onOpen,
    required this.onPlay,
    this.width = 300,
    this.height = 206,
  });

  final AlbumSummary album;
  final bool isActiveAlbum;
  final bool isPlaying;
  final VoidCallback onOpen;
  final VoidCallback onPlay;
  final double width;
  final double height;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: width,
      height: height + 8,
      child: Stack(
        clipBehavior: Clip.none,
        children: [
          Positioned(
            left: 0,
            top: 0,
            right: 0,
            bottom: 8,
            child: ClipPath(
              clipper: const MornyeNotchedCardClipper(
                cornerRadius: 28,
                buttonRadius: 31,
                notchGap: 7,
              ),
              child: MouseRegion(
                cursor: SystemMouseCursors.click,
                child: GestureDetector(
                  onTap: onOpen,
                  child: Stack(
                    fit: StackFit.expand,
                    children: [
                      ArtworkWidget(
                        path: album.artworkPath,
                        borderRadius: 0,
                        fallbackIcon: Icons.album_rounded,
                      ),
                      const DecoratedBox(
                        decoration: BoxDecoration(
                          gradient: LinearGradient(
                            begin: Alignment.topCenter,
                            end: Alignment.bottomCenter,
                            stops: [0.35, 0.78, 1.0],
                            colors: [
                              Colors.transparent,
                              Color(0xB8000000),
                              Color(0xEB000000),
                            ],
                          ),
                        ),
                      ),
                      Positioned(
                        left: 18,
                        right: 84,
                        bottom: 16,
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Text(
                              album.name,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                color: Colors.white,
                                fontSize: 18,
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                            const SizedBox(height: 2),
                            Text(
                              '${album.artist}${album.year != null && album.year! > 0 ? ' • ${album.year}' : ''}',
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: TextStyle(
                                color: Colors.white.withValues(alpha: 0.82),
                                fontSize: 12.5,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
          Positioned(
            right: 0,
            bottom: 4,
            child: MornyeMorphPlayButton(
              isActive: isActiveAlbum,
              isPlaying: isPlaying,
              onPressed: onPlay,
              size: 62,
              tooltip: isActiveAlbum && isPlaying ? 'Pause ${album.name}' : 'Play ${album.name}',
            ),
          ),
        ],
      ),
    );
  }
}
