package io.github.shamanalle.regionlens.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Minecraft 1.16.5 - 1.17.1 API hooks (renderDistance field; commands via LocalPlayer.chat). */
public final class Mc {
    private Mc() {
    }

    public static long millis() {
        return Util.getMillis();
    }

    public static void overlay(Minecraft client, Component text) {
        if (client.player != null) client.player.displayClientMessage(text, true);
    }

    public static void feedback(Minecraft client, Component text) {
        if (client.player != null) client.player.displayClientMessage(text, false);
    }

    public static void sendCommand(Minecraft client, String command) {
        if (client.player != null) client.player.chat("/" + command);
    }

    public static int renderDistance(Minecraft client) {
        return client.options.renderDistance;
    }

    public static int keyCode(String translationKey) {
        return InputConstants.getKey(translationKey).getValue();
    }

    public static String dimensionId(Minecraft client) {
        return client.level == null ? "" : client.level.dimension().location().toString();
    }
}
