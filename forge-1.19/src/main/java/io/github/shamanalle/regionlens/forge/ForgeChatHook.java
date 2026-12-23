package io.github.shamanalle.regionlens.forge;

import io.github.shamanalle.regionlens.RegionController;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;

/** System chat hook compatible with both Forge 43.0.0 (no $System subclass) and Forge 43.1.25+ ($System). */
final class ForgeChatHook {
    private ForgeChatHook() {
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((ClientChatReceivedEvent e) -> {
            boolean isSystemSub = e.getClass().getName().endsWith("$System");
            if (!isSystemSub && !e.isSystem()) return;
            boolean overlay = false;
            if (isSystemSub) {
                try {
                    overlay = Boolean.TRUE.equals(e.getClass().getMethod("isOverlay").invoke(e));
                } catch (ReflectiveOperationException ignored) {
                }
            }
            if (RegionController.INSTANCE.handleIncomingSystemMessage(e.getMessage().getString(), overlay)) {
                e.setCanceled(true);
            }
        });
    }
}
