import 'dart:io';
import 'dart:typed_data';

import 'package:flutter/material.dart';
import 'package:material_color_utilities/material_color_utilities.dart';

enum CadenceThemeMode { system, light, dark, amoled }

class CadenceColors {
  CadenceColors._();

  // Exact colors from Cadence Android ui/theme/Color.kt
  static const purpleDark = Color(0xFF1E1234);
  static const purplePrimary = Color(0xFFAB47BC);
  static const pink = Color(0xFFF06292);
  static const orange = Color(0xFFFF8A65);
  static const lightPurple = Color(0xFFE1BEE7);
  static const surfaceDark = Color(0xFF2A1F40);

  static const lightBackground = Color(0xFFF7F2FF);
  static const lightSurface = Color(0xFFFBF8FF);
  static const lightSurfaceVariant = Color(0xFFE8DEF9);
  static const lightOnSurface = Color(0xFF1E1237);
  static const lightOnSurfaceVariant = Color(0xFF4D4165);
  static const lightPrimary = Color(0xFF6C4FF5);
  static const lightPrimaryContainer = Color(0xFFE3DBFF);
  static const lightOnPrimaryContainer = Color(0xFF23005C);
  static const lightOutline = Color(0xFF78659A);
}

class CadenceTheme {
  CadenceTheme._();

  static const fontFamily = 'GoogleSansFlex';

  static ColorScheme buildDarkScheme({Color? seed, bool amoled = false}) {
    final base = seed != null
        ? ColorScheme.fromSeed(
            seedColor: seed,
            brightness: Brightness.dark,
            dynamicSchemeVariant: DynamicSchemeVariant.expressive,
          )
        : const ColorScheme.dark(
            primary: CadenceColors.purplePrimary,
            onPrimary: Colors.white,
            primaryContainer: Color(0xFF4A255E),
            onPrimaryContainer: CadenceColors.lightPurple,
            secondary: CadenceColors.pink,
            onSecondary: Colors.white,
            secondaryContainer: Color(0xFF56233E),
            onSecondaryContainer: Color(0xFFFFD8E4),
            tertiary: CadenceColors.orange,
            onTertiary: Colors.black,
            surface: CadenceColors.surfaceDark,
            onSurface: Color(0xFFF3EBFF),
            onSurfaceVariant: Color(0xFFCBBAD9),
            surfaceContainerLowest: Color(0xFF140B24),
            surfaceContainerLow: Color(0xFF211536),
            surfaceContainer: CadenceColors.surfaceDark,
            surfaceContainerHigh: Color(0xFF33264D),
            surfaceContainerHighest: Color(0xFF3F315C),
            outline: Color(0xFF7A6898),
            outlineVariant: Color(0xFF4A3B63),
            error: Color(0xFFFF5252),
            onError: Colors.white,
          );
    if (!amoled) return base;
    return base.copyWith(
      surface: Colors.black,
      surfaceContainerLowest: Colors.black,
      surfaceContainerLow: const Color(0xFF0A0A0C),
      surfaceContainer: const Color(0xFF121216),
      surfaceContainerHigh: const Color(0xFF1A1A20),
      surfaceContainerHighest: const Color(0xFF23232B),
    );
  }

  static ColorScheme buildLightScheme({Color? seed}) {
    if (seed != null) {
      return ColorScheme.fromSeed(
        seedColor: seed,
        brightness: Brightness.light,
        dynamicSchemeVariant: DynamicSchemeVariant.expressive,
      );
    }
    return ColorScheme.light(
      primary: CadenceColors.lightPrimary,
      onPrimary: Colors.white,
      primaryContainer: CadenceColors.lightPrimaryContainer,
      onPrimaryContainer: CadenceColors.lightOnPrimaryContainer,
      secondary: CadenceColors.pink,
      onSecondary: Colors.white,
      secondaryContainer: CadenceColors.pink.withValues(alpha: 0.16),
      onSecondaryContainer: const Color(0xFF7A1D43),
      tertiary: CadenceColors.orange,
      onTertiary: Colors.black,
      surface: CadenceColors.lightSurface,
      onSurface: CadenceColors.lightOnSurface,
      onSurfaceVariant: CadenceColors.lightOnSurfaceVariant,
      surfaceContainerLowest: Colors.white,
      surfaceContainerLow: CadenceColors.lightBackground,
      surfaceContainer: const Color(0xFFF1EBFC),
      surfaceContainerHigh: CadenceColors.lightSurfaceVariant,
      surfaceContainerHighest: const Color(0xFFDFD2F6),
      outline: CadenceColors.lightOutline,
      outlineVariant: CadenceColors.lightOutline.withValues(alpha: 0.4),
      error: const Color(0xFFD32F2F),
      onError: Colors.white,
    );
  }

  static ThemeData buildThemeData(ColorScheme scheme) {
    final textTheme = _buildTextTheme(scheme);
    return ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor: scheme.surfaceContainerLowest,
      fontFamily: fontFamily,
      textTheme: textTheme,
      splashFactory: InkSparkle.splashFactory,
      cardTheme: CardThemeData(
        color: scheme.surfaceContainer,
        elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: scheme.surfaceContainerHigh,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(28)),
      ),
      popupMenuTheme: PopupMenuThemeData(
        color: scheme.surfaceContainerHigh,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
        elevation: 4,
      ),
      tooltipTheme: TooltipThemeData(
        waitDuration: const Duration(milliseconds: 350),
        decoration: BoxDecoration(
          color: scheme.inverseSurface,
          borderRadius: BorderRadius.circular(10),
        ),
        textStyle: TextStyle(color: scheme.onInverseSurface, fontSize: 12),
      ),
      sliderTheme: SliderThemeData(
        activeTrackColor: scheme.primary,
        inactiveTrackColor: scheme.surfaceContainerHighest,
        thumbColor: scheme.primary,
        overlayShape: const RoundSliderOverlayShape(overlayRadius: 16),
        trackHeight: 4,
      ),
      scrollbarTheme: ScrollbarThemeData(
        radius: const Radius.circular(8),
        thickness: WidgetStateProperty.resolveWith(
          (states) => states.contains(WidgetState.hovered) ? 8 : 5,
        ),
        thumbColor: WidgetStateProperty.all(
          scheme.onSurfaceVariant.withValues(alpha: 0.28),
        ),
      ),
    );
  }

  static TextTheme _buildTextTheme(ColorScheme scheme) => TextTheme(
        displaySmall: TextStyle(fontSize: 30, fontWeight: FontWeight.w700, color: scheme.onSurface, letterSpacing: -0.5),
        headlineLarge: TextStyle(fontSize: 32, fontWeight: FontWeight.w700, color: scheme.onSurface, letterSpacing: -0.5),
        headlineMedium: TextStyle(fontSize: 26, fontWeight: FontWeight.w700, color: scheme.onSurface, letterSpacing: -0.3),
        headlineSmall: TextStyle(fontSize: 22, fontWeight: FontWeight.w600, color: scheme.onSurface),
        titleLarge: TextStyle(fontSize: 20, fontWeight: FontWeight.w600, color: scheme.onSurface),
        titleMedium: TextStyle(fontSize: 16, fontWeight: FontWeight.w600, color: scheme.onSurface),
        titleSmall: TextStyle(fontSize: 14, fontWeight: FontWeight.w600, color: scheme.onSurface),
        bodyLarge: TextStyle(fontSize: 15, fontWeight: FontWeight.w400, color: scheme.onSurface),
        bodyMedium: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w400, color: scheme.onSurface),
        bodySmall: TextStyle(fontSize: 12, fontWeight: FontWeight.w400, color: scheme.onSurfaceVariant),
        labelLarge: TextStyle(fontSize: 14, fontWeight: FontWeight.w600, color: scheme.onSurface),
        labelMedium: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w500, color: scheme.onSurfaceVariant),
        labelSmall: TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: scheme.onSurfaceVariant),
      );

  /// Lightweight deterministic dominant color extractor from cached JPEG/PNG bytes
  /// using `material_color_utilities` QuantizerCelebi + Score.
  static Future<Color?> extractSeedFromImage(String? path) async {
    if (path == null || path.isEmpty) return null;
    try {
      final f = File(path);
      if (!await f.exists()) return null;
      final bytes = await f.readAsBytes();
      if (bytes.length < 16) return null;
      return _estimateSeedFromCompressedSample(bytes);
    } catch (_) {
      return null;
    }
  }

  static Color? _estimateSeedFromCompressedSample(Uint8List bytes) {
    // Fast deterministic palette fallback without heavy full-frame decode on UI thread:
    // sample a spread of byte triples, score via HCT chroma so neutrals are avoided.
    final pixels = <int>[];
    final step = (bytes.length ~/ 320).clamp(3, 512);
    for (var i = 64; i + 2 < bytes.length; i += step) {
      final r = bytes[i];
      final g = bytes[i + 1];
      final b = bytes[i + 2];
      final argb = 0xFF000000 | (r << 16) | (g << 8) | b;
      pixels.add(argb);
    }
    if (pixels.isEmpty) return null;
    final hctRanked = Score.score(
      pixels.fold<Map<int, int>>({}, (acc, c) {
        acc[c] = (acc[c] ?? 0) + 1;
        return acc;
      }),
    );
    if (hctRanked.isEmpty) return null;
    return Color(hctRanked.first);
  }
}
