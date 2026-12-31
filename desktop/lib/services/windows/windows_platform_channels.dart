import 'dart:io';

import 'package:flutter/services.dart';

/// Communicates with Cadence's native Win32 runner (`flutter_window.cpp`):
/// - Taskbar thumbnail toolbar buttons (ITaskbarList3) + playback progress bar
/// - Dark/light window titlebar (DwmSetWindowAttribute)
/// - Window title updates & borderless fullscreen toggle (F11)
/// - Startup command-line arguments (audio file opens, `--smoke-test`)
class WindowsPlatformChannels {
  WindowsPlatformChannels._();

  static const _taskbarChannel = MethodChannel('com.lostf1sh.cadence/taskbar');
  static const _windowChannel = MethodChannel('com.lostf1sh.cadence/window');

  static void attachTaskbarHandler({
    required VoidCallback onPlay,
    required VoidCallback onPause,
    required VoidCallback onPrevious,
    required VoidCallback onNext,
  }) {
    if (!Platform.isWindows) return;
    _taskbarChannel.setMethodCallHandler((call) async {
      if (call.method != 'button') return;
      switch (call.arguments) {
        case 'play':
          onPlay();
        case 'pause':
          onPause();
        case 'previous':
          onPrevious();
        case 'next':
          onNext();
      }
    });
  }

  static Future<void> updateTaskbar({
    required bool visible,
    required bool playing,
    required bool canPrevious,
    required bool canNext,
    double progress = -1.0,
  }) async {
    if (!Platform.isWindows) return;
    try {
      await _taskbarChannel.invokeMethod<void>('update', {
        'visible': visible,
        'playing': playing,
        'toggle': visible,
        'previous': canPrevious,
        'next': canNext,
        'progress': progress,
      });
    } catch (_) {}
  }

  static Future<void> setWindowTitle(String title) async {
    if (!Platform.isWindows) return;
    try {
      await _windowChannel.invokeMethod<void>('setTitle', {'title': title});
    } catch (_) {}
  }

  static Future<void> setDarkTitleBar(bool isDark) async {
    if (!Platform.isWindows) return;
    try {
      await _windowChannel.invokeMethod<void>('setDarkTitleBar', {'dark': isDark});
    } catch (_) {}
  }

  static Future<void> setFullscreen(bool enabled) async {
    if (!Platform.isWindows) return;
    try {
      await _windowChannel.invokeMethod<void>('setFullscreen', {'enabled': enabled});
    } catch (_) {}
  }

  static Future<List<String>> getStartupArgs() async {
    if (!Platform.isWindows) return const [];
    try {
      final res = await _windowChannel.invokeMethod<List<dynamic>>('getArgs');
      return res?.map((e) => e.toString()).toList() ?? const [];
    } catch (_) {
      return const [];
    }
  }

  static Future<void> revealInExplorer(String filePath) async {
    if (!Platform.isWindows) return;
    try {
      await Process.run('explorer.exe', ['/select,', filePath.replaceAll('/', r'\')]);
    } catch (_) {}
  }
}
