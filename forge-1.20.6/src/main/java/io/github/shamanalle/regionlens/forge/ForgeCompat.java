package io.github.shamanalle.regionlens.forge;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Forge 1.20.6 compatibility helpers for shared/forge-bus6. */
final class ForgeCompat {
    private ForgeCompat() {
    }

    static void configScreen(FMLJavaModLoadingContext context, ConfigScreenHandler.ConfigScreenFactory factory) {
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () -> factory);
    }

    static void initRender() {
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                Vec3 cam = e.getCamera().getPosition();
                // On 1.20.6 RenderSystem's modelViewMatrix already holds camera rotation, so PoseStack starts at identity.
                WorldBorderRenderer.render(new PoseStack(),
                        Minecraft.getInstance().renderBuffers().bufferSource(), cam.x, cam.y, cam.z);
            }
        });
    }
}
