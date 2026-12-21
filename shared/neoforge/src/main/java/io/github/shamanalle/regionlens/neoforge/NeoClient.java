package io.github.shamanalle.regionlens.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.SettingsScreen;
import io.github.shamanalle.regionlens.WgbCommand;
import io.github.shamanalle.regionlens.compat.Mc;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client hooks for MC 1.20.5 - 1.21.11. */
final class NeoClient {
    private NeoClient() {
    }

    static void init(IEventBus modBus, ModContainer container) {
        KeyMapping inspect = NeoCompat.key("key.regionlens.inspect", Mc.keyCode("key.keyboard.u"));
        KeyMapping toggle = NeoCompat.key("key.regionlens.toggle", Mc.keyCode("key.keyboard.j"));
        KeyMapping nearby = NeoCompat.key("key.regionlens.all", Mc.keyCode("key.keyboard.k"));
        KeyMapping settings = NeoCompat.key("key.regionlens.settings", InputConstants.UNKNOWN.getValue());
        RegionController.INSTANCE.init(FMLPaths.CONFIGDIR.get(), inspect, nearby, toggle, settings);

        container.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (mod, parent) -> new SettingsScreen(parent));

        modBus.addListener((RegisterKeyMappingsEvent e) ->
                NeoCompat.registerKeys(e, inspect, toggle, nearby, settings));

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) ->
                RegionController.INSTANCE.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) ->
                e.getDispatcher().register(WgbCommand.build(RegionController.INSTANCE)));
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System e) -> {
            if (RegionController.INSTANCE.handleIncomingSystemMessage(e.getMessage().getString(), e.isOverlay())) {
                e.setCanceled(true);
            }
        });
        NeoCompat.registerChatKeyHook();
        NeoCompat.registerRenderHook();
    }
}
