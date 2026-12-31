import 'dart:io';

import 'package:flutter/material.dart';

class ArtworkWidget extends StatelessWidget {
  const ArtworkWidget({
    super.key,
    required this.path,
    this.size,
    this.width,
    this.height,
    this.borderRadius = 16,
    this.circular = false,
    this.fallbackIcon = Icons.music_note_rounded,
    this.fit = BoxFit.cover,
  });

  final String? path;
  final double? size;
  final double? width;
  final double? height;
  final double borderRadius;
  final bool circular;
  final IconData fallbackIcon;
  final BoxFit fit;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final w = width ?? size;
    final h = height ?? size;
    final radius = circular ? BorderRadius.circular(9999) : BorderRadius.circular(borderRadius);

    Widget fallback = Container(
      width: w,
      height: h,
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [
            scheme.primaryContainer.withValues(alpha: 0.9),
            scheme.secondaryContainer.withValues(alpha: 0.75),
          ],
        ),
      ),
      alignment: Alignment.center,
      child: Icon(
        fallbackIcon,
        size: ((w ?? h ?? 48) * 0.42).clamp(16, 64),
        color: scheme.onPrimaryContainer.withValues(alpha: 0.7),
      ),
    );

    final p = path;
    Widget content = fallback;
    if (p != null && p.isNotEmpty) {
      content = Image.file(
        File(p),
        width: w,
        height: h,
        fit: fit,
        gaplessPlayback: true,
        errorBuilder: (_, _, _) => fallback,
      );
    }

    return ClipRRect(
      borderRadius: radius,
      child: SizedBox(width: w, height: h, child: content),
    );
  }
}

/// 4-tile collage artwork for playlists matching Cadence's aesthetic.
class PlaylistCoverWidget extends StatelessWidget {
  const PlaylistCoverWidget({
    super.key,
    required this.artPaths,
    this.size,
    this.borderRadius = 18,
    this.tintColor,
  });

  final List<String> artPaths;
  final double? size;
  final double borderRadius;
  final Color? tintColor;

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    if (artPaths.isEmpty) {
      return Container(
        width: size,
        height: size,
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(borderRadius),
          gradient: LinearGradient(
            begin: Alignment.topLeft,
            end: Alignment.bottomRight,
            colors: [
              (tintColor ?? scheme.primaryContainer),
              scheme.surfaceContainerHighest,
            ],
          ),
        ),
        alignment: Alignment.center,
        child: Icon(
          Icons.queue_music_rounded,
          size: (size ?? 120) * 0.4,
          color: scheme.onPrimaryContainer.withValues(alpha: 0.75),
        ),
      );
    }
    if (artPaths.length < 4) {
      return ArtworkWidget(
        path: artPaths.first,
        size: size,
        borderRadius: borderRadius,
        fallbackIcon: Icons.queue_music_rounded,
      );
    }
    return ClipRRect(
      borderRadius: BorderRadius.circular(borderRadius),
      child: SizedBox(
        width: size,
        height: size,
        child: Column(
          children: [
            Expanded(
              child: Row(
                children: [
                  Expanded(child: ArtworkWidget(path: artPaths[0], borderRadius: 0)),
                  Expanded(child: ArtworkWidget(path: artPaths[1], borderRadius: 0)),
                ],
              ),
            ),
            Expanded(
              child: Row(
                children: [
                  Expanded(child: ArtworkWidget(path: artPaths[2], borderRadius: 0)),
                  Expanded(child: ArtworkWidget(path: artPaths[3], borderRadius: 0)),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
