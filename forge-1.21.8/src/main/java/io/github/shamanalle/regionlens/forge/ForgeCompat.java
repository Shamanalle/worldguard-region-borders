package io.github.shamanalle.regionlens.forge;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/** Forge 1.21.6 - 1.21.8 compatibility helpers for shared/forge-bus7. */
final class ForgeCompat {
    private ForgeCompat() {
    }

    static KeyMapping key(String name, int keyCode) {
        return new KeyMapping(name, keyCode, "key.categories.regionlens");
    }

    static void registerChatKeyHook() {
        ScreenEvent.KeyPressed.Pre.BUS.addListener(e -> {
            int key = e.getKeyCode();
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                RegionController.INSTANCE.captureChatScreenCommand(e.getScreen());
            }
            return false;
        });
    }
}
