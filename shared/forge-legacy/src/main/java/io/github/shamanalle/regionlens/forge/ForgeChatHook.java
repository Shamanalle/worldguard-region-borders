package io.github.shamanalle.regionlens.forge;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;

/** System chat hook for Forge 1.19.4 - 1.20.4 (overridden in forge-1.19 for Forge 43.0 compatibility). */
final class ForgeChatHook {
    private ForgeChatHook() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System e) -> {
            if (RegionController.INSTANCE.handleIncomingSystemMessage(e.getMessage().getString(), e.isOverlay())) {
                e.setCanceled(true);
            }
        });
    }
}
