package io.github.shamanalle.regionlens.compat;

import io.github.shamanalle.regionlens.ModLog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Opens and reads the active screen on every 26.x release (26.1 uses Minecraft.screen/setScreen;
 * 26.2+ moved them to Gui.screen()/setScreen). 26.x is unobfuscated, so names are stable at runtime.
 */
public final class ScreenSwitch {
    private static final Method GUI_SET = method(Gui.class, "setScreen", Screen.class);
    private static final Method GUI_GET = method(Gui.class, "screen");
    private static final Method MC_SET = method(Minecraft.class, "setScreen", Screen.class);
    private static final Field MC_SCREEN = field(Minecraft.class, "screen");

    private ScreenSwitch() {
    }

    public static Screen current(Minecraft client) {
        try {
            if (GUI_GET != null && client.gui != null) return (Screen) GUI_GET.invoke(client.gui);
            if (MC_SCREEN != null) return (Screen) MC_SCREEN.get(client);
        } catch (ReflectiveOperationException e) {
            ModLog.LOG.warn("Cannot read active screen", e);
        }
        return null;
    }

    public static void open(Minecraft client, Screen screen) {
        try {
            if (GUI_SET != null && client.gui != null) GUI_SET.invoke(client.gui, screen);
            else if (MC_SET != null) MC_SET.invoke(client, screen);
        } catch (ReflectiveOperationException e) {
            ModLog.LOG.warn("Cannot open screen", e);
        }
    }

    private static Method method(Class<?> owner, String name, Class<?>... params) {
        try { return owner.getMethod(name, params); }
        catch (NoSuchMethodException e) { return null; }
    }

    private static Field field(Class<?> owner, String name) {
        try { return owner.getField(name); }
        catch (NoSuchFieldException e) { return null; }
    }
}
