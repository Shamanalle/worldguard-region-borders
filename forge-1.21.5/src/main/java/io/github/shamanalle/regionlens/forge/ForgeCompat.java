package io.github.shamanalle.regionlens.forge;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Forge 1.21.3 - 1.21.5 compatibility helpers for shared/forge-bus6 (world render via DebugRendererMixin). */
final class ForgeCompat {
    private ForgeCompat() {
    }

    static void configScreen(FMLJavaModLoadingContext context, ConfigScreenHandler.ConfigScreenFactory factory) {
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () -> factory);
    }

    static void initRender() {
        // World rendering runs from DebugRendererMixin (Forge removed RenderLevelStageEvent).
    }
}
