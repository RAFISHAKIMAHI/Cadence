import 'dart:math' as math;

import 'package:flutter/material.dart';

/// Expressive Material 3 wavy progress/seek bar mirroring Cadence Android's
/// `WavySliderExpressive.kt` 1:1:
/// - Smoothly animated sine wave along the played track while [isPlaying] is true.
/// - Smoothly flattens into a straight rounded bar when paused.
/// - Vertical pill thumb that grows taller while hovered or dragged.
/// - Supports both click-to-seek and horizontal drag-to-seek.
class WavySliderExpressive extends StatefulWidget {
  const WavySliderExpressive({
    super.key,
    required this.value,
    required this.isPlaying,
    required this.onChanged,
    this.onChangeEnd,
    this.activeColor,
    this.inactiveColor,
    this.thumbColor,
    this.strokeWidth = 4.5,
    this.wavelength = 32.0,
    this.waveAmplitude = 3.8,
    this.height = 32.0,
  });

  final double value; // 0.0 .. 1.0
  final bool isPlaying;
  final ValueChanged<double> onChanged;
  final ValueChanged<double>? onChangeEnd;
  final Color? activeColor;
  final Color? inactiveColor;
  final Color? thumbColor;
  final double strokeWidth;
  final double wavelength;
  final double waveAmplitude;
  final double height;

  @override
  State<WavySliderExpressive> createState() => _WavySliderExpressiveState();
}

class _WavySliderExpressiveState extends State<WavySliderExpressive>
    with TickerProviderStateMixin {
  late final AnimationController _phaseController;
  late final AnimationController _amplitudeController;
  bool _dragging = false;
  bool _hovering = false;
  double? _dragValue;

  @override
  void initState() {
    super.initState();
    _phaseController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1800),
    );
    _amplitudeController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 420),
      value: widget.isPlaying ? 1.0 : 0.0,
    );
    if (widget.isPlaying) {
      _phaseController.repeat();
    }
  }

  @override
  void didUpdateWidget(covariant WavySliderExpressive oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.isPlaying != widget.isPlaying) {
      if (widget.isPlaying) {
        _phaseController.repeat();
        _amplitudeController.animateTo(1.0, curve: Curves.easeOutCubic);
      } else {
        _phaseController.stop();
        _amplitudeController.animateTo(0.0, curve: Curves.easeOutCubic);
      }
    }
  }

  @override
  void dispose() {
    _phaseController.dispose();
    _amplitudeController.dispose();
    super.dispose();
  }

  double _valueFromDx(double dx, double width) {
    const edgePad = 8.0;
    final trackWidth = math.max(1.0, width - edgePad * 2);
    return ((dx - edgePad) / trackWidth).clamp(0.0, 1.0);
  }

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    final activeColor = widget.activeColor ?? scheme.primary;
    final inactiveColor =
        widget.inactiveColor ?? scheme.onSurfaceVariant.withValues(alpha: 0.24);
    final thumbColor = widget.thumbColor ?? scheme.primary;
    final displayValue = (_dragValue ?? widget.value).clamp(0.0, 1.0);

    return LayoutBuilder(
      builder: (context, constraints) {
        final width = constraints.maxWidth.isFinite ? constraints.maxWidth : 280.0;
        return MouseRegion(
          cursor: SystemMouseCursors.click,
          onEnter: (_) => setState(() => _hovering = true),
          onExit: (_) => setState(() => _hovering = false),
          child: GestureDetector(
            behavior: HitTestBehavior.opaque,
            onTapDown: (d) {
              final next = _valueFromDx(d.localPosition.dx, width);
              setState(() {
                _dragging = true;
                _dragValue = next;
              });
              widget.onChanged(next);
            },
            onTapUp: (d) {
              final next = _valueFromDx(d.localPosition.dx, width);
              setState(() {
                _dragging = false;
                _dragValue = null;
              });
              widget.onChangeEnd?.call(next);
            },
            onTapCancel: () {
              setState(() {
                _dragging = false;
                _dragValue = null;
              });
            },
            onHorizontalDragStart: (d) {
              final next = _valueFromDx(d.localPosition.dx, width);
              setState(() {
                _dragging = true;
                _dragValue = next;
              });
              widget.onChanged(next);
            },
            onHorizontalDragUpdate: (d) {
              final next = _valueFromDx(d.localPosition.dx, width);
              setState(() => _dragValue = next);
              widget.onChanged(next);
            },
            onHorizontalDragEnd: (_) {
              final finalVal = _dragValue ?? widget.value;
              setState(() {
                _dragging = false;
                _dragValue = null;
              });
              widget.onChangeEnd?.call(finalVal.clamp(0.0, 1.0));
            },
            child: SizedBox(
              width: width,
              height: widget.height,
              child: AnimatedBuilder(
                animation: Listenable.merge([_phaseController, _amplitudeController]),
                builder: (context, _) {
                  return CustomPaint(
                    painter: _WavySliderPainter(
                      value: displayValue,
                      phase: _phaseController.value * 2.0 * math.pi,
                      amplitude: widget.waveAmplitude * _amplitudeController.value,
                      wavelength: widget.wavelength,
                      strokeWidth: widget.strokeWidth,
                      activeColor: activeColor,
                      inactiveColor: inactiveColor,
                      thumbColor: thumbColor,
                      interacting: _dragging || _hovering,
                    ),
                  );
                },
              ),
            ),
          ),
        );
      },
    );
  }
}

class _WavySliderPainter extends CustomPainter {
  _WavySliderPainter({
    required this.value,
    required this.phase,
    required this.amplitude,
    required this.wavelength,
    required this.strokeWidth,
    required this.activeColor,
    required this.inactiveColor,
    required this.thumbColor,
    required this.interacting,
  });

  final double value;
  final double phase;
  final double amplitude;
  final double wavelength;
  final double strokeWidth;
  final Color activeColor;
  final Color inactiveColor;
  final Color thumbColor;
  final bool interacting;

  @override
  void paint(Canvas canvas, Size size) {
    const edgePad = 8.0;
    final startX = edgePad;
    final endX = math.max(startX + 1.0, size.width - edgePad);
    final trackWidth = endX - startX;
    final centerY = size.height / 2.0;
    final thumbX = startX + trackWidth * value.clamp(0.0, 1.0);
    final thumbWidth = interacting ? 5.5 : 4.5;
    final thumbHeight = interacting ? 24.0 : 18.0;
    const gap = 7.0;

    // Inactive straight track (right of thumb)
    final inactiveStart = thumbX + gap;
    if (inactiveStart < endX) {
      final inactivePaint = Paint()
        ..color = inactiveColor
        ..strokeWidth = strokeWidth
        ..strokeCap = StrokeCap.round
        ..style = PaintingStyle.stroke;
      canvas.drawLine(
        Offset(inactiveStart, centerY),
        Offset(endX, centerY),
        inactivePaint,
      );
    }

    // Active wavy track (left of thumb)
    final activeEnd = thumbX - gap;
    if (activeEnd > startX) {
      final activePaint = Paint()
        ..color = activeColor
        ..strokeWidth = strokeWidth
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round
        ..style = PaintingStyle.stroke;

      if (amplitude <= 0.15) {
        canvas.drawLine(
          Offset(startX, centerY),
          Offset(activeEnd, centerY),
          activePaint,
        );
      } else {
        final path = Path();
        const step = 2.0;
        final safeWavelength = math.max(8.0, wavelength);
        var x = startX;
        var first = true;
        while (x <= activeEnd) {
          final distFromEnd = activeEnd - x;
          final distFromStart = x - startX;
          // Smoothly taper wave amplitude at both track ends so caps meet cleanly
          final taper = math.min(
            1.0,
            math.min(distFromStart / 8.0, distFromEnd / 10.0),
          );
          final y = centerY +
              math.sin((x / safeWavelength) * 2.0 * math.pi - phase) *
                  amplitude *
                  taper;
          if (first) {
            path.moveTo(x, y);
            first = false;
          } else {
            path.lineTo(x, y);
          }
          x += step;
        }
        path.lineTo(activeEnd, centerY);
        canvas.drawPath(path, activePaint);
      }
    }

    // Expressive vertical pill thumb
    final thumbRect = RRect.fromRectAndRadius(
      Rect.fromCenter(
        center: Offset(thumbX, centerY),
        width: thumbWidth,
        height: thumbHeight,
      ),
      Radius.circular(thumbWidth),
    );
    canvas.drawRRect(thumbRect, Paint()..color = thumbColor);
  }

  @override
  bool shouldRepaint(covariant _WavySliderPainter oldDelegate) =>
      oldDelegate.value != value ||
      oldDelegate.phase != phase ||
      oldDelegate.amplitude != amplitude ||
      oldDelegate.wavelength != wavelength ||
      oldDelegate.strokeWidth != strokeWidth ||
      oldDelegate.activeColor != activeColor ||
      oldDelegate.inactiveColor != inactiveColor ||
      oldDelegate.thumbColor != thumbColor ||
      oldDelegate.interacting != interacting;
}
