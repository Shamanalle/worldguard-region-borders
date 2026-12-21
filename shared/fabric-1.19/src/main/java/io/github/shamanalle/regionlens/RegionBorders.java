package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.compat.Mc;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.phys.Vec3;

/** Fabric client entrypoint for MC 1.19 - 1.19.2 (v2 client commands + Mixin chat/command hooks). */
public final class RegionBorders implements ClientModInitializer {
    private static final String CATEGORY = "key.category.regionlens.main";

    @Override
    public void onInitializeClient() {
        KeyMapping inspect = bind("inspect", "key.keyboard.u");
        KeyMapping toggle = bind("toggle", "key.keyboard.j");
        KeyMapping nearby = bind("all", "key.keyboard.k");
        KeyMapping settings = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.regionlens.settings", InputConstants.UNKNOWN.getValue(), CATEGORY));
        RegionController.INSTANCE.init(FabricLoader.getInstance().getConfigDir(), inspect, nearby, toggle, settings);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(WgbCommand.build(RegionController.INSTANCE)));
        ClientTickEvents.END_CLIENT_TICK.register(RegionController.INSTANCE::tick);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx -> {
            Vec3 cam = ctx.camera().getPosition();
            WorldBorderRenderer.render(ctx.matrixStack(), cam.x, cam.y, cam.z);
        });
    }

    private static KeyMapping bind(String action, String key) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.regionlens." + action, Mc.keyCode(key), CATEGORY));
    }
}
