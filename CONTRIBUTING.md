# Contributing to Cadence

Thank you for your interest in contributing to Cadence.

## Reporting Issues

When opening an issue on [GitHub Issues](https://github.com/RAFISHAKIMAHI/Cadence/issues), please include:

- App version (from **Settings → About**)
- Android version, device model, and orientation/layout (phone/tablet, portrait/landscape)
- Clear steps to reproduce the issue and expected vs. actual behavior
- Relevant logs or screenshots, if available (avoid sharing personal server credentials or private audio files)

## Local Setup & Checks

Requirements: JDK 21 and Android SDK.

```bash
# Compile Kotlin sources
./gradlew :app:compileDebugKotlin

# Run unit tests
./gradlew :app:testDebugUnitTest

# Build a debug APK
./gradlew :app:assembleDebug
```

## Pull Request Guidelines

- Keep changes focused on a single bug fix or feature.
- Preserve upgrade and data compatibility: do not rename `android.namespace`, the Room database name (`pixelplayer_database`), backup formats (`.pxpl`), M3U markers, or launcher component names without an explicit migration path.
- Keep third-party dependency additions and removals mirrored in `app/src/main/assets/licenses/THIRD_PARTY_NOTICES.md` and `app/src/main/assets/licenses/texts/`.
- Keep code comments concise and focused on non-obvious behavior, edge cases, and invariants.
- Do not modify `gradle.properties` version fields unless preparing a release.

## Licensing

Cadence is licensed under the [GNU General Public License v3.0](LICENSE). By submitting a contribution, you agree that it may be distributed under the same license (and compatible upstream terms where applicable). Preserve existing copyright and attribution notices.
