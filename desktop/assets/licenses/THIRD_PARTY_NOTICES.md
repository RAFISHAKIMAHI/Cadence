# Cadence Desktop (Windows x64) — Third-Party Notices

This build is **Cadence 6.8.1 Beta** for Windows (`cadence.exe`).  
Application source code is licensed under **GPL-3.0-or-later** (`GPL-3.0.txt`).

## Upstream Cadence / PixelPlayerOSS / PixelPlayer
- **PixelPlayerOSS** (GPL-3.0-or-later) — Duhan (`@lostf1sh`) and contributors.
- **PixelPlayer** (MIT for pre-2026-05-12 portions) — Theo Vilardo (`@theovilardo`) and contributors.

## Mornye Adapted Components
- **Copyright:** 2026 zarzet
- **Repository:** https://github.com/mornyeapp/Mornye
- **License:** LGPL-3.0-only (`LGPL-3.0.txt`, see `MORNYE_NOTICE.txt` for adapted file list).

## Native Audio Engine (Dynamically Linked)
- **libmpv (`libmpv-2.dll`)** — LGPL-3.0 / LGPL-2.1-or-later (`LGPL-3.0.txt`, `LGPL-2.1.txt`).  
  Baseline x86_64 audio-only LGPL build from `media-kit/libmpv-win32-audio-cmake` release `20251213` (`mpv-player/mpv` `v0.35.1` / `140ec21`, built with `-Dgpl=false -Dvulkan=disabled -Dlibplacebo=disabled -Dgl=disabled`). No Vulkan/GPU runtime required. See `LIBMPV_SOURCE.txt`.
- **FFmpeg libraries (inside libmpv LGPL build)** — LGPL-3.0 / LGPL-2.1-or-later (`--disable-gpl --disable-nonfree --enable-version3 --disable-vulkan`).

## Fonts
- **Google Sans Flex (`GoogleSansFlex.ttf`)** — Copyright 2015 Google LLC, SIL Open Font License 1.1 (`GOOGLE_SANS_FLEX_OFL.txt`).

## Key Flutter / Dart Packages
- **Flutter & Dart SDK** — BSD-3-Clause (`BSD-3-Clause.txt`).
- **media_kit** & **media_kit_libs_windows_audio** — MIT (`MEDIA_KIT_LICENSE.txt`).
- **smtc_windows** — MIT.
- **flutter_rust_bridge (2.11.1 runtime pin for smtc_windows)** — MIT.
- **shelf**, **shelf_static**, **path**, **path_provider**, **url_launcher**, **intl**, **ffi** — BSD-3-Clause.
- **file_picker** — MIT.
- **desktop_drop** — Apache-2.0 (`Apache-2.0.txt`).
- **material_color_utilities** — Apache-2.0.

## Key Rust Backend Crates (`cadence_backend.dll`)
- **rusqlite** (bundled SQLite — Public Domain) — MIT.
- **lofty** — MIT OR Apache-2.0.
- **walkdir** — Unlicense OR MIT.
- **notify** — CC0-1.0.
- **image** — MIT OR Apache-2.0.
- **serde** / **serde_json** — MIT OR Apache-2.0.
- **sha2** / **hex** — MIT OR Apache-2.0.
- **thiserror** — MIT OR Apache-2.0.
