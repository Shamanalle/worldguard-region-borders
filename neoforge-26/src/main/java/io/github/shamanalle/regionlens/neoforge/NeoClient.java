package io.github.shamanalle.regionlens.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.SettingsScreen;
import io.github.shamanalle.regionlens.WgbCommand;
import io.github.shamanalle.regionlens.compat.Mc;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client hooks for MC 26.1 - 26.4.1. */
final class NeoClient {
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath("regionlens", "main"));

    private NeoClient() {
    }

    static void init(IEventBus modBus, ModContainer container) {
        KeyMapping inspect = new KeyMapping("key.regionlens.inspect", Mc.keyCode("key.keyboard.u"), CATEGORY);
        KeyMapping toggle = new KeyMapping("key.regionlens.toggle", Mc.keyCode("key.keyboard.j"), CATEGORY);
        KeyMapping nearby = new KeyMapping("key.regionlens.all", Mc.keyCode("key.keyboard.k"), CATEGORY);
        KeyMapping settings = new KeyMapping("key.regionlens.settings", InputConstants.UNKNOWN.getValue(), CATEGORY);
        RegionController.INSTANCE.init(FMLPaths.CONFIGDIR.get(), inspect, nearby, toggle, settings);

        container.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (mod, parent) -> new SettingsScreen(parent));

        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.registerCategory(CATEGORY);
            e.register(inspect);
            e.register(toggle);
            e.register(nearby);
            e.register(settings);
        });

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) ->
                RegionController.INSTANCE.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) ->
                e.getDispatcher().register(WgbCommand.build(RegionController.INSTANCE)));
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System e) -> {
            if (RegionController.INSTANCE.handleIncomingSystemMessage(e.getMessage().getString(), e.isOverlay())) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre e) -> {
            if (e.getKeyEvent().isConfirmation()) {
                RegionController.INSTANCE.captureChatScreenCommand(e.getScreen());
            }
        });
    }
}
