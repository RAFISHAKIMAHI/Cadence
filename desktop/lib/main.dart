import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/material.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

import 'app/app_state.dart';
import 'services/audio/audio_controller.dart';
import 'services/audio/media_kit_playback_engine.dart';
import 'services/audio/playback_engine.dart';
import 'services/backend/rust_backend_service.dart';
import 'services/windows/windows_platform_channels.dart';
import 'services/windows/windows_smtc_service.dart';
import 'ui/shell/desktop_shell.dart';
import 'ui/theme/cadence_theme.dart';

Future<void> main(List<String> args) async {
  WidgetsFlutterBinding.ensureInitialized();

  final startupArgs = args.isNotEmpty
      ? args
      : await WindowsPlatformChannels.getStartupArgs();

  // Headless smoke-test mode used by CI to verify the extracted standalone
  // Windows bundle (Rust DLL, SQLite, scanner, libmpv DLL, audio decode, EQ, clean shutdown).
  final smokeArg = startupArgs.cast<String?>().firstWhere(
        (a) => a != null && a.startsWith('--smoke-test'),
        orElse: () => null,
      );
  if (smokeArg != null) {
    final code = await _runSmokeTest(smokeArg);
    exit(code);
  }

  final supportDir = await getApplicationSupportDirectory();
  final dataDir = p.join(supportDir.path, 'Cadence');
  final backend = await RustBackendService.open(dataDir: dataDir);

  final engine = MediaKitPlaybackEngine();
  late final WindowsSmtcService smtc;
  late final CadenceAppState appState;

  final audio = AudioController(
    engine: engine,
    backend: backend,
    onTrackChanged: (song) {
      appState.onTrackChanged(song);
      unawaited(smtc.updateMetadata(song));
    },
    onPlaybackStateChanged: (isPlaying, hasTrack) {
      unawaited(smtc.updateState(isPlaying: isPlaying, hasTrack: hasTrack));
      unawaited(
        WindowsPlatformChannels.updateTaskbar(
          visible: hasTrack,
          playing: isPlaying,
          canPrevious: true,
          canNext: true,
        ),
      );
    },
    onPositionChanged: (pos, dur) {
      unawaited(smtc.updateTimeline(pos, dur));
      final frac = dur.inMilliseconds > 0
          ? (pos.inMilliseconds / dur.inMilliseconds).clamp(0.0, 1.0)
          : -1.0;
      unawaited(
        WindowsPlatformChannels.updateTaskbar(
          visible: true,
          playing: appState.audio.isPlaying,
          canPrevious: appState.audio.canSkipPrevious,
          canNext: appState.audio.canSkipNext,
          progress: frac,
        ),
      );
    },
  );

  smtc = WindowsSmtcService(
    onPlay: () => unawaited(audio.play()),
    onPause: () => unawaited(audio.pause()),
    onNext: () => unawaited(audio.skipNext()),
    onPrevious: () => unawaited(audio.skipPrevious()),
    onStop: () => unawaited(audio.stop()),
  );

  appState = CadenceAppState(backend: backend, audio: audio);

  WindowsPlatformChannels.attachTaskbarHandler(
    onPlay: () => unawaited(audio.play()),
    onPause: () => unawaited(audio.pause()),
    onPrevious: () => unawaited(audio.skipPrevious()),
    onNext: () => unawaited(audio.skipNext()),
  );

  await smtc.initialize();
  await appState.initialize();

  // If launched with audio file paths ("Open with Cadence"), import & play immediately.
  final fileArgs = startupArgs.where((a) => !a.startsWith('--') && File(a).existsSync()).toList();
  if (fileArgs.isNotEmpty) {
    unawaited(appState.handleDroppedPaths(fileArgs));
  }

  runApp(CadenceDesktopApp(appState: appState, smtc: smtc));
}

Future<int> _runSmokeTest(String smokeArg) async {
  final report = <String, dynamic>{
    'app': 'Cadence 6.8.1 Beta',
    'platform': Platform.operatingSystem,
    'ok': false,
  };
  final wavPath = smokeArg.contains('=') ? smokeArg.split('=').skip(1).join('=') : '';
  Directory? tmpDir;
  RustBackendService? backend;
  MediaKitPlaybackEngine? engine;
  try {
    tmpDir = await Directory.systemTemp.createTemp('cadence_smoke_');
    backend = await RustBackendService.open(
      dataDir: tmpDir.path,
      enableWatcher: false,
    );
    if (!backend.isAvailable) {
      throw StateError('Rust backend unavailable: ${backend.unavailableReason}');
    }
    final ping = await backend.ping();
    report['rust_ping'] = ping;

    if (wavPath.isNotEmpty && File(wavPath).existsSync()) {
      final parent = p.dirname(wavPath);
      await backend.addFolder(parent, scan: false);
      await backend.startScan(sync: true);
      final songs = await backend.getSongs();
      report['indexed_songs'] = songs.length;
    }

    engine = MediaKitPlaybackEngine(headlessNullAudio: true);
    await engine.initialize();
    final devices = await engine.listOutputDevices();
    report['audio_devices'] = devices.map((d) => d.name).toList();

    if (wavPath.isNotEmpty && File(wavPath).existsSync()) {
      await engine.open(wavPath, autoPlay: false);
      await engine.setEqualizer(
        EqualizerSettings(
          enabled: true,
          presetName: 'rock',
          bandGainsDb: EqualizerPreset.rock.bandLevels,
        ),
      );
      await Future<void>.delayed(const Duration(milliseconds: 250));
      report['eq_applied'] = true;
      await engine.stop();
    }

    report['ok'] = true;
    await _writeSmokeReport(report, wavPath);
    return 0;
  } catch (e, st) {
    report['error'] = e.toString();
    report['stack'] = st.toString();
    await _writeSmokeReport(report, wavPath);
    return 1;
  } finally {
    await engine?.dispose();
    backend?.dispose();
    try {
      await tmpDir?.delete(recursive: true);
    } catch (_) {}
  }
}

Future<void> _writeSmokeReport(Map<String, dynamic> report, String wavPath) async {
  final text = const JsonEncoder.withIndent('  ').convert(report);
  stdout.writeln(text);
  if (wavPath.isNotEmpty) {
    final reportFile = File(p.join(p.dirname(wavPath), 'smoke_report.json'));
    await reportFile.writeAsString(text);
  }
}

class CadenceDesktopApp extends StatefulWidget {
  const CadenceDesktopApp({
    super.key,
    required this.appState,
    this.smtc,
  });

  final CadenceAppState appState;
  final WindowsSmtcService? smtc;

  @override
  State<CadenceDesktopApp> createState() => _CadenceDesktopAppState();
}

class _CadenceDesktopAppState extends State<CadenceDesktopApp> {
  @override
  void initState() {
    super.initState();
    widget.appState.addListener(_onStateChanged);
    widget.appState.audio.addListener(_onStateChanged);
  }

  void _onStateChanged() {
    if (mounted) setState(() {});
  }

  @override
  void dispose() {
    widget.appState.removeListener(_onStateChanged);
    widget.appState.audio.removeListener(_onStateChanged);
    unawaited(widget.smtc?.dispose());
    widget.appState.audio.dispose();
    widget.appState.backend.dispose();
    widget.appState.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final app = widget.appState;
    final seed = app.artworkSeedColor;
    final isAmoled = app.themeMode == CadenceThemeMode.amoled;
    final lightTheme = CadenceTheme.buildThemeData(CadenceTheme.buildLightScheme(seed: seed));
    final darkTheme = CadenceTheme.buildThemeData(
      CadenceTheme.buildDarkScheme(seed: seed, amoled: isAmoled),
    );
    final mode = switch (app.themeMode) {
      CadenceThemeMode.system => ThemeMode.system,
      CadenceThemeMode.light => ThemeMode.light,
      CadenceThemeMode.dark || CadenceThemeMode.amoled => ThemeMode.dark,
    };
    final effectiveDark = mode == ThemeMode.dark ||
        (mode == ThemeMode.system &&
            WidgetsBinding.instance.platformDispatcher.platformBrightness == Brightness.dark);
    unawaited(WindowsPlatformChannels.setDarkTitleBar(effectiveDark));

    return MaterialApp(
      title: 'Cadence 6.8.1 Beta',
      debugShowCheckedModeBanner: false,
      theme: lightTheme,
      darkTheme: darkTheme,
      themeMode: mode,
      home: DesktopShell(appState: app),
    );
  }
}
