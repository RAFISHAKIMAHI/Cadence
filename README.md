# Cadence

Cadence is an offline-first Android music player for Android 8.0+ (API 26+) built with Kotlin, Jetpack Compose, Material 3, and Media3. It plays local audio libraries directly from device storage and includes optional support for self-hosted Navidrome/Subsonic, Jellyfin, and ListenBrainz servers.

## Features

- **Local Library & Metadata**: Scans on-device audio via MediaStore with support for albums, artists, genres, folders, playlists, M3U import/export/sync, and embedded tag editing (TagLib, JAudioTagger, Vorbis Java).
- **Playback & Audio**: Media3 ExoPlayer playback with FFmpeg and MIDI decoders, gapless/crossfade transitions, ReplayGain, multi-band equalizer, sleep timer, and audio output selection.
- **Lyrics**: Embedded, local `.lrc`/`.ttml`, and online LRCLIB lyric lookup with synchronized playback display.
- **Adaptive Layouts**: Supports phone portrait, phone landscape, tablet portrait, and tablet landscape orientations with a side navigation rail in landscape and a bottom dock in portrait.
- **Self-Hosted & Scrobbling**: Optional Navidrome/Subsonic and Jellyfin library browsing/offline caching, plus ListenBrainz scrobbling.
- **Backup, Widgets & Tiles**: Local backup/restore, Glance home screen widgets, and Quick Settings tiles.

## Installation

Signed universal release APKs are published on the [GitHub Releases](https://github.com/RAFISHAKIMAHI/Cadence/releases) page.

- **Package ID:** `com.cadence.music`
- **Minimum Android version:** Android 8.0 (API 26)

## Building from Source

### Requirements
- JDK 21
- Android SDK (API 37 compile/target SDK configured in `app/build.gradle.kts`)

### Commands

```bash
git clone https://github.com/RAFISHAKIMAHI/Cadence.git
cd Cadence

# Debug APK
./gradlew :app:assembleDebug

# Unit tests
./gradlew :app:testDebugUnitTest

# Universal release APK (unsigned if keystore.properties is absent)
./gradlew :app:assembleRelease -Pcadence.enableAbiSplits=false
```

For signed release builds, provide a `keystore.properties` file at the repository root (ignored by Git) containing `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`.

## Technical Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Media:** AndroidX Media3 (ExoPlayer, MediaSession, FFmpeg & MIDI extensions)
- **Persistence & DI:** Room, DataStore Preferences, Dagger Hilt
- **Networking & Images:** OkHttp, Retrofit, Ktor (CIO), Coil
- **Metadata & Search:** TagLib, JAudioTagger, Vorbis Java, Kuromoji IPADIC, pinyin4j

## Contributing

Bug reports and pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines and test commands. Report bugs or feature requests on [GitHub Issues](https://github.com/RAFISHAKIMAHI/Cadence/issues).

## License & Attribution

Cadence is free software released under the [GNU General Public License v3.0](LICENSE) and is provided **without warranty of any kind**.

Cadence is a modified derivative of **PixelPlayerOSS** (`https://github.com/PixelPlayerHQ/PixelPlayerOSS`, maintained by Duhan / `@lostf1sh`) and **PixelPlayer / PixelPlay** (`https://github.com/PixelPlayerHQ/PixelPlayer`, created by Theo Vilardo / `@theovilardo`). Modifications for Cadence have been made by RAFI SHAKI MAHI (`@RAFISHAKIMAHI`) from November 2026 to the present.

Portions originally contributed to PixelPlayer prior to 2026-05-12 remain licensed under the MIT License; their copyright notice and contributor list are preserved in [`app/src/main/assets/licenses/PIXELPLAYER_CONTRIBUTORS.txt`](app/src/main/assets/licenses/PIXELPLAYER_CONTRIBUTORS.txt).

See [CREDITS.md](CREDITS.md) for full project lineage and contributor attribution, and [`app/src/main/assets/licenses/THIRD_PARTY_NOTICES.md`](app/src/main/assets/licenses/THIRD_PARTY_NOTICES.md) for bundled third-party library, font, and data asset notices.
