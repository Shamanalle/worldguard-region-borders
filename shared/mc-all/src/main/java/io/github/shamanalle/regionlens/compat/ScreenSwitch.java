package io.github.shamanalle.regionlens.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Screen access for MC 1.16.5 - 1.21.11 (overridden in shared/mc-26 for 26.1 - 26.4.1). */
public final class ScreenSwitch {
    private ScreenSwitch() {
    }

    public static Screen current(Minecraft client) {
        return client.screen;
    }

    public static void open(Minecraft client, Screen screen) {
        client.setScreen(screen);
    }
}
