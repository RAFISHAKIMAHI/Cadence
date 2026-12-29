# Credits & Attribution

Cadence is a GPL-3.0 licensed Android music player derived from **PixelPlayerOSS** and **PixelPlayer / PixelPlay**. This document records the project's lineage, identifiable contributors, licensing notices, and documented provenance limits.

## Project Lineage

### Cadence (Current Project)
- **Repository:** https://github.com/RAFISHAKIMAHI/Cadence
- **Package ID:** `com.cadence.music`
- **Maintainer:** RAFI SHAKI MAHI (`@RAFISHAKIMAHI`)
- **Modifications:** November 2026 – present
- **License:** GNU General Public License v3.0 (`LICENSE`)

### Direct Upstream: PixelPlayerOSS
- **Repository:** https://github.com/PixelPlayerHQ/PixelPlayerOSS
- **Branched from commit:** `1664e8e` (2026-11-21)
- **Maintainer:** Duhan (`@lostf1sh`) — created and maintained the FOSS edition under `com.lostf1sh.pixelplayeross`
- **License:** GPL-3.0-or-later

#### Contributors Verified from Local Upstream Git History (`..1664e8e`)
The following contributors appear in the preserved local commits from `PixelPlayerHQ/PixelPlayerOSS` (473 commits from the shallow boundary `dbbd478` on 2026-07-12 through `1664e8e` on 2026-11-21):

- **Duhan (`@lostf1sh`)** — FOSS maintainer; core architecture, playback, Jellyfin/Navidrome, offline downloads, Smart Mix NLP, DSP equalizer, licenses UI, releases (418 commits)
- **synb666-pro** — Simplified Chinese (`zh-rCN`) localization and plural resources (17 commits)
- **Ada_Lovelace (`@AdaLovelace2077`)** — Brazilian Portuguese (`pt-rBR`) localization (9 commits)
- **Chiraitori (`@chiraitori`)** — Vietnamese (`vi`) translation and adaptive foldable two-pane UI (7 commits)
- **SpectorXCC** — Direct audio output modes and translations (7 commits)
- **casha-cashu (`@casha-cashu`)** — Lyrics layout/autoscroll, crossfade duration scheduling, library scroll fixes (4 commits)
- **bxkr** — Folder cover images setting and startup/restore cover state fixes (3 commits)
- **Aureal (`@NPSummers`)** — Former PixelPlayerOSS SVG logo design (2 commits; replaced by Cadence's own artwork and no longer bundled)
- **Praneeth Sarode (`@DarkPhoenix42`)** — Queue clear performance and sort songs by date modified (2 commits)
- **Victor Rivero (`@vriv06`)** — Jellyfin offline album cover fallback fix (2 commits)

### Original Upstream: PixelPlay / PixelPlayer
- **Repository:** https://github.com/PixelPlayerHQ/PixelPlayer (originally `theovilardo/PixelPlay`)
- **Creator / Original Author:** Theo Vilardo (`@theovilardo`)
- **License:** Portions originally contributed prior to 2026-05-12 were released under the **MIT License** (`Copyright (c) 2024-2026 Theo Vilardo and PixelPlayer contributors`). Those contributions remain licensed under the MIT License; the full copyright notice, permission text, and 45-contributor list from the upstream notice file are preserved in [`app/src/main/assets/licenses/PIXELPLAYER_CONTRIBUTORS.txt`](app/src/main/assets/licenses/PIXELPLAYER_CONTRIBUTORS.txt).

## Git History & Provenance Note

On GitHub, `RAFISHAKIMAHI/Cadence` is an independent repository (not linked as a GitHub fork), and the `main` branch begins from a standalone transfer commit (`bfa2e20`, December 2026). Consequently, GitHub's commit history and contributor graphs on `main` only reflect Cadence's commits after that transfer and do not show upstream commit history.

That repository layout does **not** alter original authors' copyright ownership, authorship, or GPL-3.0/MIT licensing obligations. Upstream provenance and notices are preserved here, in [`README.md`](README.md), in [`app/src/main/assets/licenses/THIRD_PARTY_NOTICES.md`](app/src/main/assets/licenses/THIRD_PARTY_NOTICES.md), and inside the app's **Settings → About → Licenses & attribution** screen.

## Third-Party Libraries, Fonts & Data Assets

A complete inventory of bundled third-party runtime libraries, fonts, and data assets—along with their copyrights and licenses—is maintained in [`app/src/main/assets/licenses/THIRD_PARTY_NOTICES.md`](app/src/main/assets/licenses/THIRD_PARTY_NOTICES.md), with full license texts under [`app/src/main/assets/licenses/texts/`](app/src/main/assets/licenses/texts/).

Notable copyleft, font, and special-notice components include:

- **Jellyfin FFmpeg decoder (`libffmpegJNI.so`)** — GPL-3.0
- **TagLib (native library)** — LGPL-2.1 (Android bindings by Kyant0, Apache 2.0)
- **JAudioTagger** — LGPL-2.1
- **`desugar_jdk_libs`** — GPL-2.0 with the Classpath Exception
- **Kuromoji IPADIC (`mecab-ipadic-2.7.0`)** — Atilika Inc. (Apache 2.0) with mandatory NAIST & ICOT Free Software "NO WARRANTY" notice
- **Google Sans Flex (`gflex_variable.ttf`)** — Copyright 2015 Google LLC, SIL Open Font License 1.1
- **Roboto Flex (`genre_variable.ttf`)** — Copyright 2017 The Roboto Flex Project Authors, SIL Open Font License 1.1
- **Artist genres (`app/src/main/assets/nlp/artist-genres.txt`)** — Derived from Wikidata, CC0 1.0
- **Smart Mix concepts (`app/src/main/assets/nlp/concepts.txt`)** — GPL-3.0

## Documented Provenance Uncertainties

- **Earlier upstream commits:** The preserved local upstream history starts at a shallow boundary (`dbbd478`, 2026-07-12). Earlier MIT-era contributors are credited from the preserved upstream `PIXELPLAYER_CONTRIBUTORS.txt` file and the public PixelPlayer contributor graph.
- **NLP asset generator scripts:** Comments in `app/src/main/assets/nlp/artist-genres.txt` and `app/src/main/assets/nlp/concepts.txt` reference offline generator scripts (`tools/artist-genres/generate.mjs` and `tools/concept-table/generate.mjs`) that are not present in this repository or in upstream commit `1664e8e`. Both assets remain plain, human-editable text files.
- **Inherited vector illustrations:** `welcome_art.xml` and genre vector illustrations under `app/src/main/res/drawable/` were inherited from upstream PixelPlayer/PixelPlayerOSS without per-file author or license headers; their provenance beyond the upstream repository cannot be independently verified from this checkout.
