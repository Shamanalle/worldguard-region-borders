package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.compat.Mc;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** Fabric client entrypoint for MC 26.1 - 26.4.1 (unobfuscated, Gizmos, universal 26.x jar). */
public final class RegionBorders implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("regionlens", "main"));
        // Numeric key codes changed in 26.3 (SDL3). Resolve them on the running client.
        KeyMapping inspect = bind("inspect", "key.keyboard.u", category);
        KeyMapping toggle = bind("toggle", "key.keyboard.j", category);
        KeyMapping nearby = bind("all", "key.keyboard.k", category);
        KeyMapping settings = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.regionlens.settings", InputConstants.UNKNOWN.getValue(), category));
        RegionController.INSTANCE.init(FabricLoader.getInstance().getConfigDir(), inspect, nearby, toggle, settings);

        ClientTickEvents.END_CLIENT_TICK.register(RegionController.INSTANCE::tick);
        ClientSendMessageEvents.COMMAND.register(RegionController.INSTANCE::onUserCommand);
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                overlay || RegionController.INSTANCE.onSystemMessageAllow(message.getString()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) RegionController.INSTANCE.onSystemMessage(message.getString());
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(WgbCommand.build(RegionController.INSTANCE)));
    }

    private static KeyMapping bind(String action, String key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.regionlens." + action, Mc.keyCode(key), category));
    }
}
