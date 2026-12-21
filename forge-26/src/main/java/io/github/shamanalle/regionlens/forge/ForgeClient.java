package io.github.shamanalle.regionlens.forge;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.SettingsScreen;
import io.github.shamanalle.regionlens.WgbCommand;
import io.github.shamanalle.regionlens.compat.Mc;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.SystemMessageReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge client hooks for MC 26.1 - 26.4.1. */
final class ForgeClient {
    private ForgeClient() {
    }

    static void init(FMLJavaModLoadingContext context) {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("regionlens", "main"));
        KeyMapping inspect = new KeyMapping("key.regionlens.inspect", Mc.keyCode("key.keyboard.u"), category);
        KeyMapping toggle = new KeyMapping("key.regionlens.toggle", Mc.keyCode("key.keyboard.j"), category);
        KeyMapping nearby = new KeyMapping("key.regionlens.all", Mc.keyCode("key.keyboard.k"), category);
        KeyMapping settings = new KeyMapping("key.regionlens.settings", InputConstants.UNKNOWN.getValue(), category);
        RegionController.INSTANCE.init(FMLPaths.CONFIGDIR.get(), inspect, nearby, toggle, settings);

        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));

        RegisterKeyMappingsEvent.BUS.addListener(e -> {
            e.register(inspect);
            e.register(toggle);
            e.register(nearby);
            e.register(settings);
        });

        TickEvent.ClientTickEvent.Post.BUS.addListener(e ->
                RegionController.INSTANCE.tick(Minecraft.getInstance()));
        RegisterClientCommandsEvent.BUS.addListener(e ->
                e.getDispatcher().register(WgbCommand.build(RegionController.INSTANCE)));
        SystemMessageReceivedEvent.BUS.addListener(e -> {
            return RegionController.INSTANCE.handleIncomingSystemMessage(e.getMessage().getString(), e.isOverlay());
        });
        ScreenEvent.KeyPressed.Pre.BUS.addListener(e -> {
            if (e.getInfo().isConfirmation()) {
                RegionController.INSTANCE.captureChatScreenCommand(e.getScreen());
            }
            return false;
        });
    }
}
