![WorldGuard: Region Borders](https://raw.githubusercontent.com/Shamanalle/worldguard-region-borders/v1.3.2/docs/images/social-preview.png)

## Check the last block of your claim

Press **U** on a WorldGuard server to outline the plot you are standing in. Use **K** to compare regions in loaded chunks. **J** hides the overlay and stops any pending lookups. Saved regions persist per server and dimension across rejoins and restarts, auto-refresh on `/rg redefine`/`claim`/`define`, and clear automatically when removed.

![Nearby regions](https://raw.githubusercontent.com/Shamanalle/worldguard-region-borders/v1.3.2/docs/images/gallery/regions.png)

## Settings

Open **Mods → WorldGuard: Region Borders → Configure** (via Mod Menu on Fabric, or the built-in Config button on Forge and NeoForge) or use `/wgb settings`. Change individual shortcuts, clear a key with **Esc** or **×**, toggle the grid and hide name tags. **Foot guide** starts off and follows your height when enabled. **Nearby focus** starts on and limits grid lines to the plot with the nearest wall.

![Controls](https://raw.githubusercontent.com/Shamanalle/worldguard-region-borders/v1.3.2/docs/images/gallery/settings.png)

## Requirements

Client-only mod for **Minecraft Java 1.16.5 – 26.4.1** on **Fabric / Quilt**, **NeoForge**, and **Forge** (no server plugin required beyond WorldGuard).
- **Fabric / Quilt**: requires [Fabric API](https://modrinth.com/mod/fabric-api); [Mod Menu](https://modrinth.com/mod/modmenu) is optional.
- **NeoForge & Forge**: standalone (no extra dependencies). On Minecraft 1.20.1, NeoForge loads the Forge `mc1.20.1` JAR. On Minecraft 26.1 – 26.4.1, one universal `mc26.x` file works across Fabric, Quilt, NeoForge, and Forge.

WorldGuard must allow access to region coordinates. Nearby mode uses `/rg list` and `/rg info` at least two seconds apart. Only use it where automated commands are permitted. Orange frames approximate polygonal bounds. In singleplayer, use `/wgb box x1 y1 z1 x2 y2 z2`.

[Full documentation](https://github.com/Shamanalle/worldguard-region-borders) · [Русский](https://github.com/Shamanalle/worldguard-region-borders/blob/main/README.ru.md)
