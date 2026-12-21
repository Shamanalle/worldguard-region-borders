package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.gizmos.LineGizmo;
import net.minecraft.gizmos.TextGizmo;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.network.chat.Component;

public final class OverlayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var connection = world.getConnection();
            connection.waitForChunksRender();
            context.waitTicks(15);
            var position = context.computeOnClient(client -> client.player.blockPosition());
            int x = position.getX(), y = position.getY(), z = position.getZ();
            // Keep the initial window size. A live resize rebuilds the Vulkan swapchain on 26.4.
            // Give the test plot a visible scale reference in the otherwise empty flat world.
            var server = world.getServer();
            server.runCommand("fill -6 -61 10 6 -61 20 minecraft:moss_block");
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
            context.waitTicks(65);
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
                    "Region: garden (type=cuboid, priority=0)\nBounds: (-15, -60, 15) -> (-9, -57, 22)",
                    "Region: orchard (type=cuboid, priority=0)\nBounds: (9, -60, 15) -> (15, -57, 22)"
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
            context.takeScreenshot("region-lens-all");
            context.getInput().pressKey(InputConstants.KEY_K);
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .noneMatch(g -> g.gizmo() instanceof LineGizmo), 40);
            if (!sent.isEmpty()) throw new AssertionError("Unexpected extra query");
            context.runOnClient(client -> client.getConnection().sendCommand("wgb box -2 -60 3 2 -56 7"));
            context.waitFor(client -> client.getPerTickGizmos().stream()
                    .anyMatch(g -> g.gizmo() instanceof LineGizmo), 40);
        }
    }
}
