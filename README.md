<p align="center"><img src="docs/images/social-preview.png" width="100%" alt="WorldGuard: Region Borders · Fabric · NeoForge · Forge"></p>

<p align="center"><b>English</b> · <a href="README.ru.md">Русский</a></p>

<p align="center">
<a href="https://github.com/Shamanalle/worldguard-region-borders/releases/latest"><img alt="GitHub release" src="https://img.shields.io/github/v/release/Shamanalle/worldguard-region-borders?logo=github&color=35b39a"></a>
<a href="https://github.com/Shamanalle/worldguard-region-borders/actions/workflows/build.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/Shamanalle/worldguard-region-borders/build.yml?branch=main"></a>
<img alt="Minecraft 1.16.5–26.4.1" src="https://img.shields.io/badge/Minecraft-1.16.5%20%E2%80%93%2026.4.1-638dec">
<img alt="Fabric · NeoForge · Forge" src="https://img.shields.io/badge/Loaders-Fabric%20%C2%B7%20NeoForge%20%C2%B7%20Forge-8573d8">
<a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-dca84d" alt="MIT"></a>
</p>

# WorldGuard: Region Borders

Press **U** to see where your WorldGuard claim ends. Press **K** to compare plots the server shares. The nearest boundary stays bright while neighbouring plots keep thin outlines.

**New in 1.3.2** · Live region updates and deletion handling: `/rg redefine`/`claim`/`define` auto-refreshes borders, `/rg remove` and `/wgb refresh` clear stale plots from cache, and saved regions persist per server and dimension. [Download one universal JAR for 26.x](https://github.com/Shamanalle/worldguard-region-borders/releases/download/v1.3.2/worldguard-region-borders-fabric-1.3.2%2Bmc26.x.jar) or use the version table below.

**[Latest Releases (Fabric, Quilt, NeoForge, Forge)](https://github.com/Shamanalle/worldguard-region-borders/releases/latest)** · [Fabric API](https://modrinth.com/mod/fabric-api/versions) · [Mod Menu](https://modrinth.com/mod/modmenu/versions) · [Changelog](CHANGELOG.md)

| Three plots in view | Shortcuts and display settings |
| --- | --- |
| ![Nearby](docs/images/nearby.png) | ![Settings](docs/images/settings.png) |

## Quick start

1. Install **Fabric / Quilt** (with Fabric API; Mod Menu is optional), **NeoForge**, or **Forge** for your version of **Minecraft Java**. Place the matching JAR in your profile’s `mods` folder. Remove any previous version first, including `region-lens-*.jar`. Your controls and display settings carry over.
2. On a WorldGuard server, stand inside a region and press **U**. For overlapping regions, use `/rg info <name>`.
3. Press **K** to load nearby claims. Press it again to stop the lookup and return to your manually selected plots. **J** hides or restores the overlay.

**Upgrading from 1.1?** Minecraft keeps existing assignments. If **G** opens Quick Actions, open `/wgb settings` and reset the first row to **U**.

## Settings and shortcuts

Open **Mods → WorldGuard: Region Borders → Configure** (via Mod Menu on Fabric, or the built-in **Config** button in the Mods list on Forge and NeoForge), or type `/wgb settings` in a world. The settings shortcut starts unbound. Select a key and press its replacement. Use **×** or **Esc** while listening to clear a binding. Hover over an amber binding to see the conflicting action. Reset restores one row without touching other mods.

- **Foot guide** starts off. Enable it to draw a line at your feet even with the grid off.
- **Nearby focus** starts on. Only the plot with the nearest wall gets a bright outline, grid and fill. Other regions keep thin outlines. Turn focus off to show equal outlines and grids on all nearby plots.
- **Grid and fill** and **Region names** work independently of the guide. Display preferences are saved in `config/regionlens.properties`. Key bindings use Minecraft’s standard control settings. Saved regions are cached per server (or singleplayer world) and dimension in `config/regionlens/worlds/`, and cleared with `/wgb clear`.

| Default | Command | What it does |
| --- | --- | --- |
| U | `/wgb` | Request the current plot with `/rg info` |
| K | `/wgb all` | Switch between the accessible list and manual selection |
| J | `/wgb toggle` | Hide or show borders. Hiding stops pending requests |
| Unbound | `/wgb settings` | Edit bindings, borders, foot guide and names |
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

This independent client-only mod works with WorldGuard on the server. No additional server plugin is needed. On Minecraft **1.20.1**, NeoForge loads the Forge `mc1.20.1` JAR. On Minecraft **26.1 – 26.4.1**, the universal `mc26.x` JAR supports Fabric, Quilt, NeoForge, and Forge in one file (published under all three loader filenames).

| Minecraft Java | Java | Fabric / Quilt | NeoForge | Forge |
| --- | --- | --- | --- | --- |
| 26.1 – 26.4.1 | 25 | `fabric-1.3.2+mc26.x.jar` | `neoforge-1.3.2+mc26.x.jar` | `forge-1.3.2+mc26.x.jar` |
| 1.21.11 | 21 | `fabric-1.3.2+mc1.21.11.jar` | `neoforge-1.3.2+mc1.21.11.jar` | `forge-1.3.2+mc1.21.11.jar` |
| 1.21.9 – 1.21.10 | 21 | `fabric-1.3.2+mc1.21.9-1.21.10.jar` | `neoforge-1.3.2+mc1.21.9-1.21.10.jar` | `forge-1.3.2+mc1.21.9-1.21.10.jar` |
| 1.21.6 – 1.21.8 | 21 | `fabric-1.3.2+mc1.21.6-1.21.8.jar` | `neoforge-1.3.2+mc1.21.6-1.21.8.jar` | `forge-1.3.2+mc1.21.6-1.21.8.jar` |
| 1.21.2 – 1.21.5 | 21 | `fabric-1.3.2+mc1.21.2-1.21.5.jar` | `neoforge-1.3.2+mc1.21.2-1.21.5.jar` | `forge-1.3.2+mc1.21.3-1.21.5.jar` (1.21.3–1.21.5) |
| 1.21 – 1.21.1 | 21 | `fabric-1.3.2+mc1.21-1.21.1.jar` | `neoforge-1.3.2+mc1.21-1.21.1.jar` | `forge-1.3.2+mc1.21-1.21.1.jar` |
| 1.20.5 – 1.20.6 | 21 | `fabric-1.3.2+mc1.20.5-1.20.6.jar` | `neoforge-1.3.2+mc1.20.5-1.20.6.jar` | `forge-1.3.2+mc1.20.6.jar` (1.20.6) |
| 1.20.2 – 1.20.4 | 17 | `fabric-1.3.2+mc1.20.2-1.20.4.jar` | `neoforge-1.3.2+mc1.20.4.jar` · `mc1.20.2-1.20.3.jar` | `forge-1.3.2+mc1.20.2-1.20.4.jar` |
| 1.20 – 1.20.1 | 17 | `fabric-1.3.2+mc1.20.1.jar` | Uses Forge `mc1.20.1.jar` | `forge-1.3.2+mc1.20.1.jar` |
| 1.19.4 | 17 | `fabric-1.3.2+mc1.19.4.jar` | — | `forge-1.3.2+mc1.19.4.jar` |
| 1.19 – 1.19.2 | 17 | `fabric-1.3.2+mc1.19.2.jar` | — | `forge-1.3.2+mc1.19.2.jar` (1.19.2) |
| 1.18.2 | 17 | `fabric-1.3.2+mc1.18.2.jar` | — | `forge-1.3.2+mc1.18.2.jar` |
| 1.17.1 | 16 | `fabric-1.3.2+mc1.17.1.jar` | — | `forge-1.3.2+mc1.17.1.jar` |
| 1.16.5 | 8 | `fabric-1.3.2+mc1.16.5.jar` | — | `forge-1.3.2+mc1.16.5.jar` |

All release files are prefixed with `worldguard-region-borders-`.

## Building and tests

Use JDK 25 for the main build (JDK 17 is also required for Java 8 Jabel bytecode builds and `legacy/forge-1.16.5`, and JDK 17/21 for the remaining `legacy/` Gradle 8 projects). On Windows, use `.\gradlew.bat` instead of `./gradlew`.

```sh
./gradlew :common:test
./gradlew build
./gradlew :fabric-26:runClientGameTest
./gradlew :fabric-26:runClientGameTest -PwithoutMenu
```

`./gradlew build` runs unit tests and collects all 37 release JARs into `build/libs/`. The Fabric 26.x client test creates an isolated world, simulates WorldGuard messages, checks requests and key rebinding, and captures screenshots. No public server is contacted. See [Contributing](CONTRIBUTING.md) and [MIT license](LICENSE).
