# Cadence Windows Desktop Port — Technical Audit & Architecture

**Version:** Cadence `6.8.1 Beta` (Windows x64)  
**Companion Release:** Cadence `6.8.1` (Android Stable — unchanged)  
**Stack:** Flutter (Dart) UI · Rust (`cadence_backend.dll`) native library/DB/watcher backend · `media_kit` / LGPL `libmpv-2.dll` audio engine (adapted from Mornye) · Win32 / WinRT desktop integrations

---

## Phase 1 — Technical Audit of the Existing Cadence Repository

### 1. What Already Exists
- **Android Application (`app/`, `baselineprofile/`):**
  - Kotlin + Jetpack Compose + Material 3 Expressive (`MotionScheme.expressive()`).
  - Package `com.lostf1sh.pixelplayeross`, version `6.8.1` (`APP_VERSION_NAME=6.8.1`, `APP_VERSION_CODE=6080100`).
  - Published GitHub release `v6.8.1` with universal signed APK `Cadence-6.8.1.apk` (`sha256:0092aca5788ec11e6d569d2031cce8dcf1799ba1bdab4fbb022b98fd55150faa`).
- **UI & Visual Identity:**
  - `ui/theme/Color.kt` & `Theme.kt`: Deep purple dark theme (`#1E1234` background, `#2A1F40` surface, `#AB47BC` primary, `#F06292` secondary, `#FF8A65` tertiary), soft violet light theme (`#F7F2FF` background, `#6C4FF5` primary), AMOLED pure black option, dynamic artwork palette tinting.
  - `res/font/gflex_variable.ttf`: Google Sans Flex variable font (OFL-1.1).
  - `res/drawable/ic_launcher_background.xml` & `ic_launcher_foreground.xml`: `#28D466` → `#1EB453` emerald gradient with `#121E15` stylized musical-note "C" mark.
  - Tablet split layout (`TabletPillNavigationSidebar.kt`, `TabletResponsivePlayerHost.kt`): pill-shaped collapsible navigation sidebar (`30dp` radius, collapsed icon-only ↔ content-aware expanded), floating bottom-center mini-player capsule, right-side pushed expanded player panel with draggable resize gutter, and 3-segment full-screen player (top-left artwork, bottom-left controls, right-side Lyrics / Queue).
  - Home (`MornyeHomeCards.kt`, `OtoHomeComponents.kt`) & Playlists (`OtoPlaylistsTab.kt`): Time-of-Day / Rediscover / Your Mix, Mornye-style notched stage carousel with circle → rotating 9-petal flowery cookie play button, Recently Played/Added, Top Albums/Tracks, Favorites, Artists, and muted M3 accent playlist play buttons.
- **Navigation Destinations (`presentation/navigation/Screen.kt`, `AppTabId.kt`):**
  - Primary tabs: `HOME`, `SONGS`, `PLAYLISTS`, `FOLDERS`, `ALBUMS`, `ARTISTS`, `GENRES`, `QUEUE`.
  - Secondary views: `Search`, `Stats`, `Equalizer`, `Settings`, `About`, `Licenses`, `AlbumDetail`, `ArtistDetail`, `PlaylistDetail`, `GenreDetail`, `DailyMix`/`RediscoverMix`/`YourMix`.
- **Playback, Equalizer & Audio Modes:**
  - Android playback uses Media3 / ExoPlayer (`data/service/player/`).
  - `EqualizerPreset.kt`: 10-band graphic EQ (`31Hz`, `62Hz`, `125Hz`, `250Hz`, `500Hz`, `1kHz`, `2kHz`, `4kHz`, `8kHz`, `16kHz`) with 10 built-in presets (`FLAT`, `ROCK`, `POP`, `HIP HOP`, `JAZZ`, `CLASSICAL`, `ELECTRONIC`, `BASS BOOST`, `TREBLE BOOST`, `VOCAL`) plus `CUSTOM`.
  - `AudioOutputMode.kt`: System Default, Direct, PCM Float, Bit-Perfect USB (Android 14+ USB DAC concept).
- **Database Schema (`data/database/PixelPlayerDatabase.kt`):**
  - Room / SQLite entities: `songs`, `albums`, `artists`, `playlists`, `playlist_songs`, `favorites`, `song_engagements`, `lyrics`, `songs_fts`, settings/preferences via DataStore.
- **CI/CD (`.github/workflows/`):**
  - `pr-build.yml`: Runs `:app:testDebugUnitTest` and builds ephemeral-signed PR universal APK on `ubuntu-latest`.
  - `release.yml`: Triggers on pushes to `main` (skipping docs/CI/now `desktop/**`), skips if tag `v$APP_VERSION_NAME` already exists, builds & publishes signed Android APK.

### 2. What Can Be Reused Directly
- **Brand Assets & Fonts:** `gflex_variable.ttf` (copied as `desktop/assets/fonts/GoogleSansFlex.ttf`), launcher icon vector geometry & gradient colors (rasterized to `cadence_logo.png` and multi-resolution `app_icon.ico`).
- **Color Palette & Typography Scale:** Exact hex values and type hierarchy from `Color.kt`, `Theme.kt`, and `Type.kt`.
- **Domain Model Semantics & Equalizer Presets:** All 10 EQ band frequencies and 10 preset gain curves, `AppTabId` / `HomeSectionId` organization, ReplayGain semantics, engagement tracking (`play_count`, `total_play_duration_ms`, `last_played_timestamp`), and SQLite relational concepts.
- **Design Language & Tablet Architecture:** Pill sidebar geometry, floating mini-player capsule, pushed right-side player panel with resize handle, 3-segment full-screen player (art + controls + Lyrics/Queue), Mornye stage card notched shape + circle-to-rotating-cookie play button, and muted M3 accent playlist play buttons.
- **License Texts:** Root `LICENSE` (GPL-3.0) and existing font/third-party notices.

### 3. What Needs Adaptation for Windows
- **Playback Engine:** Android Media3 / ExoPlayer cannot run on Windows. Replaced behind a clean `PlaybackEngine` abstraction with `media_kit` + LGPL `libmpv-2.dll` adapted from Mornye (`mornyeapp/Mornye`).
- **Audio Output & Exclusive Mode:** Android `AudioTrack` / USB DAC bit-perfect modes map to Windows WASAPI shared & exclusive output (`audio-exclusive=yes/no` + `ao-reload`), output device enumeration/switching (`audio-device-list`), and an honest Bit-Perfect Path Inspector.
- **Equalizer DSP:** Android `EqualizerAudioSink` maps to libmpv `lavfi` filter graphs (`volume`, `equalizer`, `stereotools`, `alimiter`) adapted from Mornye's `media_kit_audio_filters.dart`.
- **Storage & Filesystem:** Android `MediaStore` / SAF permissions map to standard Windows filesystem APIs in Rust (`walkdir`, `notify`, `lofty`) with user-selected watched folders and incremental rescans.
- **Media Session & Taskbar:** Android `MediaSessionService` & notifications map to Windows SMTC (`smtc_windows` + loopback HTTP artwork server) and Win32 `ITaskbarList3` thumbnail toolbar buttons + taskbar progress bar.
- **Desktop UX:** Tablet touch interactions adapted with keyboard shortcuts (`Space`, `Ctrl+K`, `F11`, `Esc`, `Ctrl+Arrow`, etc.), mouse hover states, right-click context menus, drag-and-drop files/folders (`desktop_drop`), native folder picker (`file_picker`), minimum window sizing (`900x640`), default `1280x800` (16:10), dark titlebar (`DwmSetWindowAttribute`), and portable/installer packaging.

### 4. What Is Implemented Separately on Windows
- `desktop/rust/cadence_backend`: Native Rust cdylib/rlib implementing SQLite + FTS5 library database, `lofty` metadata/ReplayGain/artwork/lyrics extractor, incremental background folder scanner, `notify` live folder watcher, listening stats/mixes queries, playback session persistence, and panic-safe C-ABI.
- `desktop/windows/runner/`: Win32 host with AUMID (`com.lostf1sh.cadence`), dark titlebar, `ITaskbarList3` thumbnail toolbar, borderless fullscreen toggle (`F11`), min window size, command-line audio file open support, and `--smoke-test` headless verification mode.
- `desktop/windows/installer/cadence.iss`: Inno Setup per-user Windows installer with optional Start Menu/Desktop shortcuts and "Open with Cadence" file associations (never overriding user defaults).
- `.github/workflows/windows-desktop.yml`: Dedicated `windows-2022` CI pipeline for MSVC Rust build/test, Flutter Windows release build, standalone ZIP extraction + `cadence.exe --smoke-test`, and Inno Setup EXE compilation.

### 5. Android Components Left Untouched
- Everything under `app/` and `baselineprofile/`.
- `gradle.properties` (`APP_VERSION_NAME=6.8.1`, `APP_VERSION_CODE=6080100`).
- `settings.gradle.kts`, `build.gradle.kts`, `gradlew`, `gradlew.bat`.
- Existing Android `Cadence-6.8.1.apk` asset on GitHub Release `v6.8.1` (preserved byte-for-byte with original SHA-256).
- Android version display remains `Cadence 6.8.1` (stable — NOT labeled Beta).

### 6. Architectural & Compatibility Decisions
- **Flutter + Rust Coexistence:** Just like Mornye demonstrates, Kotlin/Jetpack Compose (Android) and Flutter/Rust (Windows) coexist cleanly in the same repository without sharing an inappropriate lowest-common-denominator audio stack.
- **`dart:ffi` C-ABI vs `flutter_rust_bridge`:** We evaluated `flutter_rust_bridge` as requested. However, `smtc_windows 1.1.0` strictly depends on and performs a startup ABI check against **`flutter_rust_bridge = 2.11.1`**, and mixing a second `flutter_rust_bridge` codegen runtime into the same app introduces version-pin conflicts and build fragility. Therefore, following Mornye's proven Windows architecture:
  - `flutter_rust_bridge` is pinned to `2.11.1` strictly via `dependency_overrides` for `smtc_windows`.
  - Cadence's own Rust backend (`cadence_backend.dll`) exposes a tiny, panic-safe, zero-conflict **C-ABI over `dart:ffi`** (`cadence_init`, `cadence_call_sync`, `cadence_poll_events`, `cadence_shutdown`, `cadence_free_string`), passing UTF-8 JSON requests/responses.
- **Bit-Perfect & WASAPI Exclusive Honesty:** `libmpv` requests `wasapi-exclusive-buffer=default` and `audio-exclusive=yes`. On endpoints that refuse exclusive access or stall for >3s, the engine automatically falls back to shared mode and remembers the refused device. True bit-perfect output requires *all* of: WASAPI exclusive active, volume at 100%, EQ disabled, ReplayGain disabled, speed `1.0x`, and source sample rate matching output sample rate — and must still be physically verified against a target DAC/OS audio stack (Windows headless CI runners lack physical audio hardware).

---

## Architecture Diagram

```text
┌─────────────────────────────────────────────────────────────────────────┐
│                    Flutter Desktop UI (Dart / M3E)                      │
│  Pill Sidebar · Home/Mornye Stage · Library Grids · Side Player · Full  │
│  Screen (Art + Controls + Lyrics/Queue) · EQ · Settings · Licenses      │
└───────────────────┬─────────────────────────────────┬───────────────────┘
                    │                                 │
          ChangeNotifier State                        │ Platform Integrations
                    │                                 │
┌───────────────────▼───────────────────┐   ┌─────────▼───────────────────┐
│     AudioController & Lyrics/Queue    │   │  WindowsSmtcService         │
│  (Shuffle, Repeat, Gapless, RG, EQ)   │   │  (smtc_windows + shelf HTTP │
└───────────────────┬───────────────────┘   │   loopback artwork server)  │
                    │                       ├─────────────────────────────┤
        PlaybackEngine Interface            │  Win32 MethodChannels       │
                    │                       │  (ITaskbarList3, DWM dark   │
┌───────────────────▼───────────────────┐   │   titlebar, F11 fullscreen) │
│    MediaKitPlaybackEngine (libmpv)    │   └─────────────────────────────┘
│  (Adapted from Mornye LGPL-3.0-only)  │
│  • media_kit + LGPL libmpv-2.dll      │   ┌─────────────────────────────┐
│  • WASAPI Shared / Exclusive fallback │   │     RustBackendService      │
│  • Gapless weak-drain hook            │   │     (dart:ffi C-ABI)        │
│  • lavfi 10-band EQ + limiter + tempo │   └──────────────┬──────────────┘
└───────────────────────────────────────┘                  │ UTF-8 JSON
                                            ┌──────────────▼──────────────┐
                                            │   cadence_backend.dll       │
                                            │   (Pure Rust, safe modules) │
                                            │  • SQLite + FTS5 (rusqlite) │
                                            │  • Metadata/RG/Art (lofty)  │
                                            │  • Scanner (walkdir)        │
                                            │  • Watcher (notify)         │
                                            │  • Art cache/resize (image) │
                                            └─────────────────────────────┘
```

---

## Dart ↔ Rust C-ABI Protocol

Library name: `cadence_backend.dll` (Windows), `libcadence_backend.so` (Linux tests).  
All exported functions catch panics via `std::panic::catch_unwind` and never unwind across the FFI boundary. Only `src/ffi.rs` permits `unsafe`; all other modules use `#![forbid(unsafe_code)]`.

| Function | Signature | Purpose |
|---|---|---|
| `cadence_init` | `int32 cadence_init(const char* config_json)` | Initializes SQLite DB, artwork cache dir, and background folder watcher. Returns `0` on success. |
| `cadence_call_sync` | `char* cadence_call_sync(const char* method, const char* args_json)` | Dispatches JSON RPC call, returns heap-allocated `{"ok":true,"data":...}` or `{"ok":false,"error":"..."}` string. |
| `cadence_poll_events` | `char* cadence_poll_events()` | Drains queued backend events (`scan_progress`, `library_changed`) as a JSON array. |
| `cadence_shutdown` | `void cadence_shutdown()` | Stops watcher/scanner threads and closes SQLite cleanly. |
| `cadence_free_string` | `void cadence_free_string(char* ptr)` | Frees any string returned by `cadence_call_sync` or `cadence_poll_events`. |

---

## Licensing & Attribution Matrix

| Component | License | Integration | Notes |
|---|---|---|---|
| Cadence | GPL-3.0-or-later | App source | Preserves upstream PixelPlayerOSS / PixelPlayer notices |
| Mornye adapted files | LGPL-3.0-only | Adapted audio deck, filters, SMTC, taskbar, media_kit wrapper | Copyright 2026 zarzet; compatible with GPL-3.0 under LGPLv3 §3 |
| `libmpv-2.dll` (`media-kit/libmpv-win32-audio-cmake` `20251213`) | LGPL-3.0 / LGPL-2.1+ | Dynamically linked DLL | Audio-only baseline x86_64 LGPL build (mpv `v0.35.1`, `--disable-gpl --disable-nonfree --enable-version3 --disable-vulkan`); no Vulkan/GPU runtime dependency; SHA-256 verified |
| `media_kit` / `media_kit_libs_windows_audio` | MIT | Dart package + CMake wrapper | Copyright Hitesh Kumar Saini & contributors |
| `smtc_windows` (`1.1.0`) | MIT | Dart/WinRT plugin | Requires `flutter_rust_bridge = 2.11.1` |
| Google Sans Flex (`GoogleSansFlex.ttf`) | SIL OFL 1.1 | Bundled font | Copyright 2015 Google LLC |
| Rust crates (`rusqlite`, `lofty`, `walkdir`, `notify`, `image`, `serde`, `sha2`, `hex`, `thiserror`) | MIT / Apache-2.0 / BSD | Linked into `cadence_backend.dll` | Full notice in `desktop/assets/licenses/THIRD_PARTY_NOTICES.md` |
| Flutter / Dart SDK | BSD-3-Clause | Framework runtime | Standard Flutter engine runtime |
