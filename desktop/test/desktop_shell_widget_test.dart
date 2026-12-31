import 'package:cadence_desktop/app/app_state.dart';
import 'package:cadence_desktop/main.dart';
import 'package:cadence_desktop/models/library_models.dart';
import 'package:cadence_desktop/services/audio/audio_controller.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'audio_controller_test.dart';

void main() {
  testWidgets('DesktopShell renders 1280x800, navigates, expands sidebar, and shows 6.8.1 Beta', (tester) async {
    tester.view.physicalSize = const Size(1280, 800);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(() => tester.view.resetPhysicalSize());

    final songs = [
      const Song(
        id: 's1',
        title: 'Midnight Echo',
        artist: 'Luna Waves',
        albumArtist: 'Luna Waves',
        album: 'Starlight',
        genre: 'Electronic',
        durationMs: 215000,
        filePath: 'C:/Music/midnight.flac',
        parentDir: 'C:/Music',
        codec: 'FLAC',
        sampleRateHz: 96000,
        bitDepth: 24,
      ),
    ];
    final engine = FakePlaybackEngine();
    final backend = FakeBackend(songs: songs);
    final audio = AudioController(engine: engine, backend: backend);
    final appState = CadenceAppState(backend: backend, audio: audio);
    await appState.initialize();

    await tester.pumpWidget(CadenceDesktopApp(appState: appState));
    await tester.pumpAndSettle();

    // Verify Windows Beta badge appears
    expect(find.text('Windows 6.8.1 Beta'), findsOneWidget);
    expect(find.text('Top Albums'), findsOneWidget);

    // Expand pill sidebar via hamburger icon
    await tester.tap(find.byIcon(Icons.menu_rounded));
    await tester.pumpAndSettle();
    expect(find.text('Cadence'), findsOneWidget);
    expect(find.text('6.8.1 Beta'), findsOneWidget);

    // Navigate to Settings and verify About section identifies Beta clearly
    await tester.tap(find.text('Settings'));
    await tester.pumpAndSettle();
    await tester.scrollUntilVisible(
      find.text('Cadence 6.8.1 Beta'),
      300,
      scrollable: find.byType(Scrollable).last,
    );
    expect(find.text('Cadence 6.8.1 Beta'), findsOneWidget);

    // Start playback and test mini-player -> side panel -> full-screen
    await audio.playQueue(songs);
    await tester.pumpAndSettle();
    expect(find.text('Midnight Echo'), findsWidgets);

    appState.setPlayerPresentation(PlayerPresentation.sidePanel);
    await tester.pumpAndSettle();
    expect(find.text('Now Playing'), findsOneWidget);

    appState.setPlayerPresentation(PlayerPresentation.fullScreen);
    await tester.pumpAndSettle();
    final seg = find.byType(SegmentedButton<FullScreenRightPane>);
    expect(find.descendant(of: seg, matching: find.text('Lyrics')), findsOneWidget);
    expect(find.descendant(of: seg, matching: find.text('Queue')), findsOneWidget);

    // Verify compact minimum window size renders without overflow
    tester.view.physicalSize = const Size(900, 640);
    await tester.pumpAndSettle();
    appState.setPlayerPresentation(PlayerPresentation.mini);
    await tester.pumpAndSettle();

    await tester.pumpWidget(const SizedBox.shrink());
    await tester.pumpAndSettle();
  });
}
