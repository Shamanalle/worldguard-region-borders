package io.github.shamanalle.regionlens.neoforge;

import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** NeoForge 1.21.2 - 1.21.5 compatibility helpers for shared/neoforge. */
final class NeoCompat {
    private NeoCompat() {
    }

    static KeyMapping key(String name, int keyCode) {
        return new KeyMapping(name, keyCode, "key.categories.regionlens");
    }

    static void registerKeys(RegisterKeyMappingsEvent e, KeyMapping... keys) {
        for (KeyMapping key : keys) {
            e.register(key);
        }
    }

    static void registerChatKeyHook() {
        NeoForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre e) -> {
            int key = e.getKeyCode();
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                RegionController.INSTANCE.captureChatScreenCommand(e.getScreen());
            }
        });
    }

    static void registerRenderHook() {
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                Vec3 cam = e.getCamera().getPosition();
                WorldBorderRenderer.render(e.getPoseStack(),
                        Minecraft.getInstance().renderBuffers().bufferSource(), cam.x, cam.y, cam.z);
            }
        });
    }
}
