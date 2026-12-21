# Contributing to WorldGuard: Region Borders

For bug reports, include the Minecraft version, loader (Fabric, Quilt, NeoForge, or Forge), and loader/API versions. If the problem concerns settings, include the Mod Menu version (on Fabric) and whether it happens with `/wgb settings` too.

For WorldGuard translations, include a **redacted** example with the heading, separators, type, page footer and coordinate format intact. Replace server addresses, names and coordinates with fictional values. Never include full logs or private server data.

## Project layout

- `common/` — Pure-Java core (WorldGuard chat parser, survey scheduler, bounding math, geometry emitter, display config, assets, unit tests).
- `common-j8/` — Java 8 bytecode repackaging of `common/` via Jabel for MC 1.16.5 and 1.17.1.
- `shared/` — Version-layered Minecraft client UI, 3D border renderers, Gizmos emitter, and loader adapters (`mc-*`, `fabric-*`, `forge-*`, `neoforge*`).
- `fabric-*`, `forge-*`, `neoforge-*` — Per-version Gradle 9 modules covering MC 1.16.5 through 26.4.1.
- `legacy/` — Standalone Gradle 8 builds for `forge-1.16.5` (Architectury Loom), `forge-1.20.4` (ForgeGradle 6), `neoforge-1.20.2`, and `neoforge-1.20.4` (NeoGradle 7).

## Local checks

Use JDK 25 for the root Gradle 9 build, with JDK 17 (and optionally JDK 21) installed for Jabel and `legacy/` builds.

- `./gradlew :common:test` runs the pure-Java unit test suite.
- `./gradlew build` runs tests and collects all 37 release JARs into `build/libs/`.
- `./gradlew :fabric-26:runClientGameTest` verifies Mod Menu integration, controls and in-world borders (needs a display and compatible GPU driver).
- `./gradlew :fabric-26:runClientGameTest -PwithoutMenu` exercises the standalone settings command. Add `-PtestLanguage=ru_ru` to capture the Russian screen. The test checks both saved switches and counts strong edges before and after the change.
- Screenshots are saved under `fabric-26/build/run/clientGameTest/screenshots`.

Keep the mod client-only. Use accessible WorldGuard entries and respect command cooldowns. Include tests in `common/src/test` for new list formats and avoid saving server details. Update both language files, the English and Russian READMEs and the changelog.

## Artwork

The icon, cover and gallery are original HTML artwork. Install `playwright-core` locally and set `CHROME_BIN` to a Chromium browser executable. Run `node docs/gallery/render.cjs` to export the images using the game screenshots in `docs/images`. The Inter font in the gallery uses the SIL Open Font License in [OFL.txt](docs/gallery/fonts/OFL.txt).
