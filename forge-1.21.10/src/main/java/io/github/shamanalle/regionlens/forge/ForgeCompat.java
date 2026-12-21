package io.github.shamanalle.regionlens.forge;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ScreenEvent;

/** Forge 1.21.9 - 1.21.10 compatibility helpers for shared/forge-bus7. */
final class ForgeCompat {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(ResourceLocation.fromNamespaceAndPath("regionlens", "main"));

    private ForgeCompat() {
    }

    static KeyMapping key(String name, int keyCode) {
        return new KeyMapping(name, keyCode, CATEGORY);
    }

    static void registerChatKeyHook() {
        ScreenEvent.KeyPressed.Pre.BUS.addListener(e -> {
            if (e.getInfo().isConfirmation()) {
                RegionController.INSTANCE.captureChatScreenCommand(e.getScreen());
            }
            return false;
        });
    }
}
