<p align="center"><img src="docs/images/social-preview.png" width="100%" alt="WorldGuard: Region Borders · Fabric"></p>

<p align="center"><b>English</b> · <a href="README.ru.md">Русский</a></p>

<p align="center">
<a href="https://github.com/Shamanalle/worldguard-region-borders/releases/latest"><img alt="GitHub release" src="https://img.shields.io/github/v/release/Shamanalle/worldguard-region-borders?logo=github&color=35b39a"></a>
<a href="https://github.com/Shamanalle/worldguard-region-borders/actions/workflows/build.yml"><img alt="Build" src="https://github.com/Shamanalle/worldguard-region-borders/actions/workflows/build.yml/badge.svg"></a>
<img alt="Minecraft 26.2–26.4.1" src="https://img.shields.io/badge/Minecraft-26.2%20%E2%80%93%2026.4.1-638dec">
<img alt="Fabric" src="https://img.shields.io/badge/Fabric-client-8573d8">
<a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-dca84d" alt="MIT"></a>
</p>

# WorldGuard: Region Borders

Follow the line at your feet to build a fence on the last block of your claim. Compare neighbouring plots, inspect one region by name or mark two corners yourself.

**[Download WorldGuard: Region Borders 1.2.1](https://github.com/Shamanalle/worldguard-region-borders/releases/download/v1.2.1/worldguard-region-borders-fabric-1.2.1%2Bmc26.2-26.4.1.jar)** · [Fabric API](https://modrinth.com/mod/fabric-api/versions) · [Mod Menu](https://modrinth.com/mod/modmenu/versions) · [Changelog](CHANGELOG.md)

| Three plots in view | Shortcuts and display settings |
| --- | --- |
| ![Nearby](docs/images/nearby.png) | ![Settings](docs/images/settings.png) |

## Quick start

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) and Fabric API for your version of **Minecraft Java**. Place the JAR in your profile’s `mods` folder. Remove the previous version first, including any `region-lens-*.jar`. Your controls and display settings carry over. Mod Menu is optional.
2. On a WorldGuard server, stand inside a region and press **U**. For overlapping regions, use `/rg info <name>`.
3. Press **K** to load nearby claims. Press it again to stop the lookup and return to your manually selected plots. **J** hides or restores the overlay.

**Upgrading from 1.1?** Minecraft keeps existing assignments. If **G** opens Quick Actions, open `/wgb settings` and reset the first row to **U**.

## Settings and shortcuts

Open **Mods → WorldGuard: Region Borders → Configure** in Mod Menu, or type `/wgb settings` in a world. The settings shortcut starts unbound. Select a key and press its replacement. Use **×** or **Esc** while listening to clear a binding. Hover over an amber binding to see the conflicting action. Reset restores one row without touching other mods.

Grid and name visibility are saved in `config/regionlens.properties`. Key bindings use Minecraft’s standard control settings. Plot data stays in memory for the current world only.

| Default | Command | What it does |
| --- | --- | --- |
| U | `/wgb` | Request the current plot with `/rg info` |
| K | `/wgb all` | Switch between the accessible list and manual selection |
| J | `/wgb toggle` | Hide or show borders. Hiding stops pending requests |
| Unbound | `/wgb settings` | Edit bindings, grid, fill and names |
| | `/wgb refresh` | Reload the accessible list |
| | `/wgb show <id>` | Request one region by name |
| | `/wgb grid` | Toggle the four-block grid and tint |
| | `/wgb list` | Print up to 20 cached entries and their coordinates |
| | `/wgb remove <id>` · `/wgb clear` | Remove one or all local outlines |
| | `/wgb box -10 64 20 5 80 35` | Mark two inclusive corners, even in singleplayer |

## What the server shares

**K** makes one pass through [WorldGuard’s region list](https://worldguard.enginehub.org/en/latest/regions/commands/#list). The client reads pages of `/rg list` and requests `/rg info` for entries with an **[Info]** action. It waits at least two seconds between commands. Large lists take time. Use this mode only where automated commands are permitted.

Regions appear as replies arrive. Moving around filters cached plots by loaded chunks and effective view distance without sending further movement-based queries. Manual mode keeps the last eight plots. Nearby mode has no eight-plot limit.

- A server can restrict the list to your own plots. Hidden coordinates stay hidden. Missing permissions, a timeout or nonstandard chat formats may stop loading.
- Rectangles are exact for cuboids. An **orange** outline around a polygon is its bounding box. Global regions have no boundary. The outline does not grant building rights.
- English and Russian server replies are supported. If yours differs, [report a redacted sample](https://github.com/Shamanalle/worldguard-region-borders/issues/new) or use the manual box.

![One plot with grid and name](docs/images/single.png)

## Versions and files

| Minecraft Java | Loader | Download |
| --- | --- | --- |
| 26.2, 26.3, 26.4, 26.4.1 | Fabric + Fabric API, Java 25 | [`worldguard-region-borders-fabric-1.2.1+mc26.2-26.4.1.jar`](https://github.com/Shamanalle/worldguard-region-borders/releases/download/v1.2.1/worldguard-region-borders-fabric-1.2.1%2Bmc26.2-26.4.1.jar) |

This independent client mod works with WorldGuard on the server. No additional server plugin is needed. Use the Mod Menu version matching your game.

## Building and tests

Use JDK 25. On Windows, use `.\gradlew.bat` instead of `./gradlew`.

```sh
./gradlew build
./gradlew -Pmc=26.4.1 runClientGameTest
./gradlew -Pmc=26.4 -PwithoutMenu runClientGameTest
```

The client test creates an isolated world, simulates WorldGuard messages, checks requests and key rebinding, and captures screenshots. No public server is contacted. See [Contributing](CONTRIBUTING.md) and [MIT license](LICENSE).
