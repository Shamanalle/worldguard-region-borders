package io.github.shamanalle.regionlens;

import io.github.shamanalle.regionlens.compat.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.file.Path;

/** Resolves a stable persistence key for the current server/singleplayer world and dimension. */
final class WorldScope {
    private WorldScope() {
    }

    static String current(Minecraft client) {
        if (client == null || client.level == null) return null;
        String dimension = Mc.dimensionId(client);
        if (client.hasSingleplayerServer()) {
            IntegratedServer server = client.getSingleplayerServer();
            if (server != null) {
                Path root = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
                return RegionStore.scopeKey("local", root.toString(), dimension);
            }
        }
        ServerData server = client.getCurrentServer();
        if (server != null) {
            String addr = RegionStore.normalizeServerAddress(server.ip);
            if (!addr.isEmpty()) return RegionStore.scopeKey("server", addr, dimension);
        }
        ClientPacketListener listener = client.getConnection();
        if (listener != null && listener.getConnection() != null) {
            SocketAddress remote = listener.getConnection().getRemoteAddress();
            if (remote instanceof InetSocketAddress) {
                InetSocketAddress inet = (InetSocketAddress) remote;
                String addr = RegionStore.normalizeServerAddress(inet.getHostString() + ":" + inet.getPort());
                if (!addr.isEmpty()) return RegionStore.scopeKey("server", addr, dimension);
            } else if (remote != null) {
                String raw = Jv.strip(remote.toString());
                if (!raw.isEmpty()) return RegionStore.scopeKey("server", raw, dimension);
            }
        }
        return null;
    }
}
