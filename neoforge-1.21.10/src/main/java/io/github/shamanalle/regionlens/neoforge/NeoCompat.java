package io.github.shamanalle.regionlens.neoforge;

import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge 1.21.9 - 1.21.10 compatibility helpers for shared/neoforge. */
final class NeoCompat {
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath("regionlens", "main"));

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
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterTranslucentBlocks e) -> {
            Minecraft client = Minecraft.getInstance();
            Vec3 cam = client.gameRenderer.getMainCamera().getPosition();
            WorldBorderRenderer.render(e.getPoseStack(),
                    client.renderBuffers().bufferSource(), cam.x, cam.y, cam.z);
        });
    }
}
