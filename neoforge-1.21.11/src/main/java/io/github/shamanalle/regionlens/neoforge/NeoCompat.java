package io.github.shamanalle.regionlens.neoforge;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge 1.21.11 compatibility helpers for shared/neoforge (rendering uses shared/mc-gizmo). */
final class NeoCompat {
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath("regionlens", "main"));

    private NeoCompat() {
    }

    static KeyMapping key(String name, int keyCode) {
        return new KeyMapping(name, keyCode, CATEGORY);
    }

    static void registerKeys(RegisterKeyMappingsEvent e, KeyMapping... keys) {
        e.registerCategory(CATEGORY);
        for (KeyMapping key : keys) {
            e.register(key);
        }
    }

    static void registerChatKeyHook() {
        NeoForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre e) -> {
            if (e.getKeyEvent().isConfirmation()) {
                RegionController.INSTANCE.captureChatScreenCommand(e.getScreen());
            }
        });
    }

    static void registerRenderHook() {
        // Borders are emitted per tick via shared/mc-gizmo BorderEmitter.
    }
}
