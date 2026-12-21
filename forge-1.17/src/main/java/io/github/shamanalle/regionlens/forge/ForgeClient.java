package io.github.shamanalle.regionlens.forge;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.SettingsScreen;
import io.github.shamanalle.regionlens.WgbCommand;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import io.github.shamanalle.regionlens.compat.Mc;
import io.github.shamanalle.regionlens.compat.Txt;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ChatType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fmlclient.ConfigGuiHandler;
import net.minecraftforge.fmlclient.registry.ClientRegistry;

/** Forge client hooks for MC 1.17.1. */
final class ForgeClient {
    private static final String CATEGORY = "key.categories.regionlens";

    private ForgeClient() {
    }

    @SuppressWarnings("removal")
    static void init() {
        KeyMapping inspect = new KeyMapping("key.regionlens.inspect", Mc.keyCode("key.keyboard.u"), CATEGORY);
        KeyMapping toggle = new KeyMapping("key.regionlens.toggle", Mc.keyCode("key.keyboard.j"), CATEGORY);
        KeyMapping nearby = new KeyMapping("key.regionlens.all", Mc.keyCode("key.keyboard.k"), CATEGORY);
        KeyMapping settings = new KeyMapping("key.regionlens.settings", InputConstants.UNKNOWN.getValue(), CATEGORY);
        RegionController.INSTANCE.init(FMLPaths.CONFIGDIR.get(), inspect, nearby, toggle, settings);

        ModLoadingContext.get().registerExtensionPoint(ConfigGuiHandler.ConfigGuiFactory.class,
                () -> new ConfigGuiHandler.ConfigGuiFactory((mc, parent) -> new SettingsScreen(parent)));

        ClientRegistry.registerKeyBinding(inspect);
        ClientRegistry.registerKeyBinding(toggle);
        ClientRegistry.registerKeyBinding(nearby);
        ClientRegistry.registerKeyBinding(settings);

        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
                RegionController.INSTANCE.tick(Minecraft.getInstance());
            }
        });

        MinecraftForge.EVENT_BUS.addListener((ClientChatReceivedEvent e) -> {
            if (e.getType() == ChatType.GAME_INFO) return;
            if (e.getType() != ChatType.SYSTEM
                    && e.getSenderUUID() != null && !Util.NIL_UUID.equals(e.getSenderUUID())) {
                return;
            }
            if (RegionController.INSTANCE.handleIncomingSystemMessage(e.getMessage().getString(), false)) {
                e.setCanceled(true);
            }
        });

        CommandDispatcher<Object> commands = new CommandDispatcher<>();
        commands.register(WgbCommand.<Object>build(RegionController.INSTANCE));
        MinecraftForge.EVENT_BUS.addListener((ClientChatEvent e) -> {
            String message = e.getMessage();
            if (message == null || !message.startsWith("/")) return;
            if (message.equals("/wgb") || message.startsWith("/wgb ")) {
                e.setCanceled(true);
                Minecraft client = Minecraft.getInstance();
                client.gui.getChat().addRecentChat(message);
                try {
                    commands.execute(message.substring(1), new Object());
                } catch (CommandSyntaxException ex) {
                    Mc.feedback(client, Txt.literal(ex.getMessage()));
                }
                return;
            }
            RegionController.INSTANCE.onUserCommand(message.substring(1));
        });

        MinecraftForge.EVENT_BUS.addListener((RenderWorldLastEvent e) -> {
            Minecraft client = Minecraft.getInstance();
            Vec3 cam = client.gameRenderer.getMainCamera().getPosition();
            WorldBorderRenderer.render(e.getMatrixStack(),
                    client.renderBuffers().bufferSource(), cam.x, cam.y, cam.z);
        });
    }
}
