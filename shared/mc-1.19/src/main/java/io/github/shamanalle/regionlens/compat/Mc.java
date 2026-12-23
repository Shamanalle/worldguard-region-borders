package io.github.shamanalle.regionlens.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Minecraft 1.19 - 1.19.2 API hooks (commands sent via LocalPlayer.commandUnsigned). */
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
        if (client.player != null) client.player.commandUnsigned(command);
    }

    public static int renderDistance(Minecraft client) {
        return client.options.getEffectiveRenderDistance();
    }

    public static int keyCode(String translationKey) {
        return InputConstants.getKey(translationKey).getValue();
    }

    public static String dimensionId(Minecraft client) {
        return client.level == null ? "" : client.level.dimension().location().toString();
    }
}
