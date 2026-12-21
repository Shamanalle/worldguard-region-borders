# Contributing to WorldGuard: Region Borders

For bug reports, include the Minecraft, Fabric Loader and Fabric API versions. If the problem concerns settings, include the Mod Menu version and whether it happens with `/wgb settings` too.

For WorldGuard translations, include a **redacted** example with the heading, separators, type, page footer and coordinate format intact. Replace server addresses, names and coordinates with fictional values. Never include full logs or private server data.

## Local checks

Use a JDK 25 installation. Run `./gradlew build` and repeat with `-Pmc=26.3`, `-Pmc=26.4` and `-Pmc=26.4.1`. The client test needs a display and a compatible graphics driver.

- `./gradlew -Pmc=26.2 runClientGameTest` verifies Mod Menu integration, controls and in-world borders.
- `./gradlew -Pmc=26.4 -PwithoutMenu runClientGameTest` exercises the standalone settings command.
- Screenshots are saved under `build/run/clientGameTest/screenshots`. The next client test replaces that test directory.

Keep the mod client-only. Use accessible WorldGuard entries and respect command cooldowns. Include tests for new list formats and avoid saving server details. Update both language files, the English and Russian READMEs and the changelog.

## Artwork

The icon, cover and gallery are original HTML artwork. Install `playwright-core` locally and set `CHROME_BIN` to a Chromium browser executable. Run `node docs/gallery/render.cjs` to export the images using the game screenshots in `docs/images`. The Inter font in the gallery uses the SIL Open Font License in [OFL.txt](docs/gallery/fonts/OFL.txt).
