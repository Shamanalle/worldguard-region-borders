package io.github.shamanalle.regionlens.forge;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.shamanalle.regionlens.ModLog;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.lang.reflect.Method;
import java.util.function.Supplier;

/** Forge 1.21 (51) & 1.21.1 (52) compatibility helpers for shared/forge-bus6. */
final class ForgeCompat {
    private static final String MOD_LOADING_CONTEXT = "net.minecraftforge.fml.ModLoadingContext";

    private ForgeCompat() {
    }

    static void configScreen(FMLJavaModLoadingContext context, ConfigScreenHandler.ConfigScreenFactory factory) {
        Supplier<ConfigScreenHandler.ConfigScreenFactory> supplier = () -> factory;
        if (register(context, supplier)) return;
        try {
            if (register(Class.forName(MOD_LOADING_CONTEXT).getMethod("get").invoke(null), supplier)) return;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
        }
        ModLog.LOG.warn("Could not register Forge Config button; use /wgb settings", null);
    }

    private static boolean register(Object target, Supplier<ConfigScreenHandler.ConfigScreenFactory> supplier) {
        try {
            Method m = target.getClass().getMethod("registerExtensionPoint", Class.class, Supplier.class);
            m.invoke(target, ConfigScreenHandler.ConfigScreenFactory.class, supplier);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    static void initRender() {
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                Vec3 cam = e.getCamera().getPosition();
                // On 1.21 RenderSystem's modelViewMatrix already holds camera rotation, so PoseStack starts at identity.
                WorldBorderRenderer.render(new PoseStack(),
                        Minecraft.getInstance().renderBuffers().bufferSource(), cam.x, cam.y, cam.z);
            }
        });
    }
}
