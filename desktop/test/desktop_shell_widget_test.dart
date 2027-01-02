import 'package:cadence_desktop/app/app_state.dart';
import 'package:cadence_desktop/main.dart';
import 'package:cadence_desktop/models/library_models.dart';
import 'package:cadence_desktop/services/audio/audio_controller.dart';
import 'package:cadence_desktop/ui/widgets/wavy_slider_expressive.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'audio_controller_test.dart';

void main() {
  testWidgets(
      'DesktopShell renders 1280x800, morphs mini->side->fullscreen, uses WavySlider, swipes art, and shows 7.0.0',
      (tester) async {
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
      const Song(
        id: 's2',
        title: 'Aurora Drift',
        artist: 'Luna Waves',
        albumArtist: 'Luna Waves',
        album: 'Starlight',
        genre: 'Electronic',
        durationMs: 198000,
        filePath: 'C:/Music/aurora.flac',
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

    // Verify Home default order swaps Recently Added ahead of Recently Played
    expect(
      HomeSectionId.defaultOrder.indexOf(HomeSectionId.recentlyAdded),
      lessThan(HomeSectionId.defaultOrder.indexOf(HomeSectionId.recentlyPlayed)),
    );

    // Verify Windows 7.0.0 badge and Home screen sections appear
    expect(find.text('Windows 7.0.0'), findsOneWidget);
    expect(find.text('Top Albums'), findsOneWidget);

    // Expand pill sidebar via hamburger icon
    await tester.tap(find.byIcon(Icons.menu_rounded));
    await tester.pumpAndSettle();
    expect(find.text('Cadence'), findsOneWidget);
    expect(find.text('v7.0.0'), findsOneWidget);

    // Navigate to Playlists and verify M3 Expressive Favorites & History hero cards render cleanly
    await tester.tap(find.text('Playlists'));
    await tester.pumpAndSettle();
    expect(find.text('Favorites'), findsOneWidget);
    expect(find.text('History'), findsOneWidget);

    // Navigate to Settings and verify About section + Home Customization
    await tester.tap(find.text('Settings'));
    await tester.pumpAndSettle();
    await tester.scrollUntilVisible(
      find.text('Home Screen Customization'),
      300,
      scrollable: find.byType(Scrollable).last,
    );
    expect(find.text('Home Screen Customization'), findsOneWidget);

    await tester.scrollUntilVisible(
      find.text('Cadence 7.0.0'),
      300,
      scrollable: find.byType(Scrollable).last,
    );
    expect(find.text('Cadence 7.0.0'), findsOneWidget);

    // Start playback and test continuous morph: mini -> sidePanel -> fullScreen
    await audio.playQueue(songs);
    await tester.pump(const Duration(milliseconds: 400));
    expect(find.text('Midnight Echo'), findsWidgets);

    // Morph to right-side panel and verify WavySliderExpressive is rendered
    appState.setPlayerPresentation(PlayerPresentation.sidePanel);
    await tester.pump(const Duration(milliseconds: 420));
    await tester.pump(const Duration(milliseconds: 420));
    expect(find.text('Now Playing'), findsOneWidget);
    expect(find.byType(WavySliderExpressive), findsOneWidget);

    // Verify swipe left on album art switches to next track
    await tester.drag(find.byType(AspectRatio).first, const Offset(-140, 0));
    await tester.pump(const Duration(milliseconds: 400));
    expect(audio.currentSong?.id, 's2');

    // Morph to 3-segment full-screen player
    appState.setPlayerPresentation(PlayerPresentation.fullScreen);
    await tester.pump(const Duration(milliseconds: 420));
    await tester.pump(const Duration(milliseconds: 420));
    final seg = find.byType(SegmentedButton<FullScreenRightPane>);
    expect(find.descendant(of: seg, matching: find.text('Lyrics')), findsOneWidget);
    expect(find.descendant(of: seg, matching: find.text('Queue')), findsOneWidget);
    expect(find.byType(WavySliderExpressive), findsOneWidget);

    // Verify compact minimum window size renders without overflow
    tester.view.physicalSize = const Size(900, 640);
    await tester.pump(const Duration(milliseconds: 400));
    appState.setPlayerPresentation(PlayerPresentation.mini);
    await tester.pump(const Duration(milliseconds: 420));
    await tester.pump(const Duration(milliseconds: 420));

    // Verify Home customization hides a section cleanly
    appState.navigate(NavDestination.home);
    appState.toggleHomeSectionVisible(HomeSectionId.topAlbums, false);
    await tester.pump(const Duration(milliseconds: 400));
    expect(find.text('Top Albums'), findsNothing);

    await tester.pumpWidget(const SizedBox.shrink());
    await tester.pump(const Duration(milliseconds: 200));
  });
}
