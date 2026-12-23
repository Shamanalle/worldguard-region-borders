package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.compat.ScreenSwitch;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.gizmos.LineGizmo;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.network.chat.Component;

import java.util.concurrent.ConcurrentLinkedQueue;

public final class OverlayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        String displayName = FabricLoader.getInstance().getModContainer("regionlens")
                .orElseThrow().getMetadata().getName();
        if (!"WorldGuard: Region Borders".equals(displayName)) throw new AssertionError(displayName);
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            context.runOnClient(client -> {
                var parent = ScreenSwitch.current(client);
                Object factoryResult;
                try {
                    var api = Class.forName("com.terraformersmc.modmenu.ModMenu");
                    factoryResult = api.getMethod("getConfigScreen", String.class, Screen.class)
                            .invoke(null, "regionlens", parent);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError("Mod Menu integration failed", e);
                }
                if (!(factoryResult instanceof SettingsScreen settings)) throw new AssertionError("Missing Mod Menu screen");
                if (!settings.getTitle().getString().equals(displayName)) throw new AssertionError("Wrong screen title");
                ScreenSwitch.open(client, settings);
                settings.onClose();
                if (ScreenSwitch.current(client) != parent) throw new AssertionError("Did not return to Mod Menu parent");
            });
        }
        String language = System.getProperty("regionlens.testLanguage", "en_us");
        if (!"en_us".equals(language)) {
            var reload = context.computeOnClient(client -> {
                client.getLanguageManager().setSelected(language);
                return client.reloadResourcePacks();
            });
            context.waitFor(client -> reload.isDone(), 400);
            reload.join();
        }
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksRender();
            context.waitTicks(15);
            var position = context.computeOnClient(client -> client.player.blockPosition());
            int x = position.getX(), y = position.getY(), z = position.getZ();
            var server = world.getServer();
            server.runCommand("fill -24 -61 6 24 -61 32 minecraft:grass_block");
            server.runCommand("fill -24 -61 13 24 -61 14 minecraft:dirt_path");
            for (int dx : new int[]{-8, 8}) {
                server.runCommand("fill " + dx + " -61 6 " + dx + " -61 27 minecraft:dirt_path");
            }
            server.runCommand("fill -15 -61 15 -9 -61 22 minecraft:farmland[moisture=7]");
            server.runCommand("fill -15 -60 15 -9 -60 22 minecraft:wheat[age=7]");
            server.runCommand("fill -12 -61 15 -12 -60 22 minecraft:air");
            server.runCommand("fill -12 -61 15 -12 -61 22 minecraft:water");
            for (int dx : new int[]{-20, -14, -8, -3, 5, 11, 17, 22}) {
                int dz = 26 + Math.floorMod(dx, 5);
                tree(server, dx, dz, dx == 11 || dx == -14 ? "cherry" : "oak");
            }
            tree(server, 11, 19, "cherry");
            tree(server, 15, 21, "oak");
            server.runCommand("fill -6 -61 10 6 -61 20 minecraft:moss_block");
            for (int dx : new int[]{-6, 6}) {
                server.runCommand("fill " + dx + " -60 10 " + dx + " -60 20 minecraft:flowering_azalea_leaves[persistent=true]");
            }
            for (int dx : new int[]{-4, 4}) {
                server.runCommand("fill " + dx + " -60 14 " + dx + " -60 16 minecraft:orange_tulip");
            }
            server.runCommand("fill -2 -61 11 2 -61 18 minecraft:stone_bricks");
            server.runCommand("fill -1 -61 12 1 -61 17 minecraft:water");
            for (int dx : new int[]{-4, 4}) {
                for (int dz : new int[]{12, 18}) {
                    server.runCommand("setblock " + dx + " -60 " + dz + " minecraft:oak_fence");
                    server.runCommand("setblock " + dx + " -59 " + dz + " minecraft:lantern");
                }
            }
            server.runCommand("fill -1 -56 -1 1 -56 1 minecraft:stone");
            server.runCommand("tp @a 0.5 -55 0.5");
            connection.waitForClientboundPackets();
            context.waitTicks(15);
            context.getInput().lookAt(position.offset(0, 1, 15));
            String response = """
                    Region: lakeside (type=cuboid, priority=0)
                    Flags: (none)
                    Bounds: (%d, %d, %d) -> (%d, %d, %d) [Teleport]
                    """.formatted(x - 6, y, z + 10, x + 6, y + 5, z + 20);
            server.runOnServer(ignored ->
                    connection.getServerPlayer().sendSystemMessage(Component.literal(response)));
            connection.waitForClientboundPackets();
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .filter(g -> g.gizmo() instanceof LineGizmo).count() >= 12, 100);
            context.waitTicks(215);
            context.takeScreenshot("worldguard-region-borders-single");
            context.getInput().pressKey(InputConstants.KEY_J);
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .noneMatch(g -> g.gizmo() instanceof LineGizmo), 40);
            context.getInput().pressKey(InputConstants.KEY_J);
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .anyMatch(g -> g.gizmo() instanceof LineGizmo), 40);
            context.runOnClient(client -> client.getConnection().sendCommand("wgb clear"));
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .noneMatch(g -> g.gizmo() instanceof LineGizmo), 40);
            var sent = new ConcurrentLinkedQueue<String>();
            ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
                if (!command.startsWith("rg ")) return true;
                sent.add(command);
                return false;
            });
            context.getInput().pressKey(InputConstants.KEY_K);
            String[] commands = {"rg list 1", "rg info lakeside", "rg info garden", "rg info orchard"};
            String[] messages = {
                    "---------------- Regions ----------------\n1. lakeside [Info]\n2. + garden [Info]\n3. orchard [Info]",
                    response,
                    "Region: garden (type=cuboid, priority=0)\nBounds: (-15, -60, 15) -> (-9, -54, 22)",
                    "Region: orchard (type=cuboid, priority=0)\nBounds: (9, -60, 15) -> (15, -54, 22)"
            };
            for (int i = 0; i < commands.length; i++) {
                context.waitFor(client -> !sent.isEmpty(), 300);
                String actual = sent.remove();
                if (!commands[i].equals(actual)) throw new AssertionError("Unexpected command " + actual);
                var message = Component.literal(messages[i]);
                server.runOnServer(ignored -> connection.getServerPlayer().sendSystemMessage(message));
                connection.waitForClientboundPackets();
            }
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .filter(g -> g.gizmo() instanceof TextGizmo).count() >= 6, 80);
            context.waitTicks(75);
            context.takeScreenshot("worldguard-region-borders-all");
            // Only the closest box has twelve strong edges. Two neighbours stay thin.
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .filter(g -> g.gizmo() instanceof LineGizmo line && line.width() >= 2).count() == 12, 40);
            context.runOnClient(client -> client.getConnection().sendCommand("wgb settings"));
            context.waitForScreen(SettingsScreen.class);
            context.getInput().setCursorPos(4, 4);
            context.waitTicks(10);
            context.takeScreenshot("worldguard-region-borders-settings");
            context.runOnClient(client -> click(ScreenSwitch.current(client), 165, 122));
            context.getInput().pressKey(InputConstants.KEY_Y);
            context.waitFor(client -> RegionController.shortcuts[3].saveString().equals("key.keyboard.y"), 40);
            context.runOnClient(client -> click(ScreenSwitch.current(client), 215, 122));
            context.waitFor(client -> RegionController.shortcuts[3].isUnbound(), 40);
            context.runOnClient(client -> click(ScreenSwitch.current(client), 165, 53));
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitFor(client -> RegionController.shortcuts[0].isUnbound(), 40);
            context.runOnClient(client -> click(ScreenSwitch.current(client), 255, 53));
            context.waitFor(client -> RegionController.shortcuts[0].isDefault(), 40);
            context.runOnClient(client -> {
                click(ScreenSwitch.current(client), 50, 152);
                if (RegionController.display.grid) throw new AssertionError("Grid toggle");
                click(ScreenSwitch.current(client), 50, 152);
                var display = RegionController.display;
                if (display.feetGuide || !display.focusNearby) throw new AssertionError("Wrong display defaults");
                click(ScreenSwitch.current(client), 50, SettingsPanel.GUIDE_ROW + 9);
                click(ScreenSwitch.current(client), 200, SettingsPanel.GUIDE_ROW + 9);
                if (!display.feetGuide || display.focusNearby || !display.grid) throw new AssertionError("Display switches");
                var saved = new DisplaySettings(FabricLoader.getInstance().getConfigDir());
                saved.load();
                if (!saved.feetGuide || saved.focusNearby) throw new AssertionError("Display switches not saved");
                click(ScreenSwitch.current(client), 140, SettingsPanel.DONE_ROW + 9);
            });
            context.waitFor(client -> ScreenSwitch.current(client) == null, 40);
            context.waitTicks(10);
            context.takeScreenshot("worldguard-region-borders-classic-guide");
            // Three boxes, each with twelve real edges plus a four-line guide.
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .filter(g -> g.gizmo() instanceof LineGizmo line && line.width() >= 2).count() == 48, 40);
            context.runOnClient(client -> client.getConnection().sendCommand("wgb settings"));
            context.waitForScreen(SettingsScreen.class);
            context.runOnClient(client -> {
                click(ScreenSwitch.current(client), 50, SettingsPanel.GUIDE_ROW + 9);
                click(ScreenSwitch.current(client), 200, SettingsPanel.GUIDE_ROW + 9);
                if (RegionController.display.feetGuide || !RegionController.display.focusNearby) {
                    throw new AssertionError("Could not restore display defaults");
                }
                click(ScreenSwitch.current(client), 140, SettingsPanel.DONE_ROW + 9);
            });
            context.waitFor(client -> ScreenSwitch.current(client) == null, 40);
            context.getInput().pressKey(InputConstants.KEY_K);
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .noneMatch(g -> g.gizmo() instanceof LineGizmo), 40);
            if (!sent.isEmpty()) throw new AssertionError("Unexpected extra query");
            context.runOnClient(client -> client.getConnection().sendCommand("wgb box -2 -60 3 2 -56 7"));
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .anyMatch(g -> g.gizmo() instanceof LineGizmo), 40);
            // Simulate rejoining the same world: saved regions reload automatically from disk.
            context.runOnClient(client -> {
                RegionController.INSTANCE.reset();
                if (!RegionController.INSTANCE.activeRegions().isEmpty()) {
                    throw new AssertionError("Reset did not clear in-memory regions");
                }
            });
            context.waitFor(client -> !RegionController.INSTANCE.activeRegions().isEmpty()
                    && client.getPerTickGizmos().stream().anyMatch(g -> g.gizmo() instanceof LineGizmo), 40);
            context.runOnClient(client -> client.getConnection().sendCommand("wgb clear"));
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .noneMatch(g -> g.gizmo() instanceof LineGizmo), 40);
        }
    }

    private static void tree(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server,
                             int x, int z, String kind) {
        String leaves = " minecraft:" + kind + "_leaves[persistent=true]";
        server.runCommand("fill " + (x - 2) + " -57 " + (z - 2) + " " + (x + 2) + " -56 " + (z + 2) + leaves);
        server.runCommand("fill " + (x - 1) + " -55 " + (z - 1) + " " + (x + 1) + " -54 " + (z + 1) + leaves);
        server.runCommand("fill " + x + " -60 " + z + " " + x + " -56 " + z + " minecraft:" + kind + "_log");
    }

    private static void click(Screen screen, int x, int y) {
        var event = new MouseButtonEvent((screen.width - SettingsPanel.W) / 2 + x,
                (screen.height - SettingsPanel.H) / 2 + y,
                new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
        if (!screen.mouseClicked(event, false)) throw new AssertionError("Click missed at " + x + ", " + y);
        screen.mouseReleased(event);
    }
}
