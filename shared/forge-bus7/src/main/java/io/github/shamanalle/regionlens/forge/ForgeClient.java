package io.github.shamanalle.regionlens.forge;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.SettingsScreen;
import io.github.shamanalle.regionlens.WgbCommand;
import io.github.shamanalle.regionlens.compat.Mc;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.SystemMessageReceivedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge EventBus 7 client hooks for MC 1.21.6 - 1.21.11. */
final class ForgeClient {
    private ForgeClient() {
    }

    static void init(FMLJavaModLoadingContext context) {
        BusGroup modBus = context.getModBusGroup();
        KeyMapping inspect = ForgeCompat.key("key.regionlens.inspect", Mc.keyCode("key.keyboard.u"));
        KeyMapping toggle = ForgeCompat.key("key.regionlens.toggle", Mc.keyCode("key.keyboard.j"));
        KeyMapping nearby = ForgeCompat.key("key.regionlens.all", Mc.keyCode("key.keyboard.k"));
        KeyMapping settings = ForgeCompat.key("key.regionlens.settings", InputConstants.UNKNOWN.getValue());
        RegionController.INSTANCE.init(FMLPaths.CONFIGDIR.get(), inspect, nearby, toggle, settings);

        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));

        RegisterKeyMappingsEvent.getBus(modBus).addListener(e -> {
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
        ForgeCompat.registerChatKeyHook();
    }
}
