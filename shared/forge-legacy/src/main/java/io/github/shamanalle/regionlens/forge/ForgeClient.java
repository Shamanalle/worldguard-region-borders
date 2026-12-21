package io.github.shamanalle.regionlens.forge;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shamanalle.regionlens.RegionController;
import io.github.shamanalle.regionlens.SettingsScreen;
import io.github.shamanalle.regionlens.WgbCommand;
import io.github.shamanalle.regionlens.WorldBorderRenderer;
import io.github.shamanalle.regionlens.compat.Mc;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

/** Forge client hooks for MC 1.19.2, 1.19.4, 1.20 - 1.20.1, and 1.20.2 - 1.20.4. */
final class ForgeClient {
    private static final String CATEGORY = "key.categories.regionlens";

    private ForgeClient() {
    }

    @SuppressWarnings("removal")
    static void init(IEventBus modBus) {
        KeyMapping inspect = new KeyMapping("key.regionlens.inspect", Mc.keyCode("key.keyboard.u"), CATEGORY);
        KeyMapping toggle = new KeyMapping("key.regionlens.toggle", Mc.keyCode("key.keyboard.j"), CATEGORY);
        KeyMapping nearby = new KeyMapping("key.regionlens.all", Mc.keyCode("key.keyboard.k"), CATEGORY);
        KeyMapping settings = new KeyMapping("key.regionlens.settings", InputConstants.UNKNOWN.getValue(), CATEGORY);
        RegionController.INSTANCE.init(FMLPaths.CONFIGDIR.get(), inspect, nearby, toggle, settings);

        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));

        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.register(inspect);
            e.register(toggle);
            e.register(nearby);
            e.register(settings);
        });

        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
                RegionController.INSTANCE.tick(Minecraft.getInstance());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) ->
                e.getDispatcher().register(WgbCommand.build(RegionController.INSTANCE)));
        MinecraftForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System e) -> {
            if (RegionController.INSTANCE.handleIncomingSystemMessage(e.getMessage().getString(), e.isOverlay())) {
                e.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre e) -> {
            int key = e.getKeyCode();
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                RegionController.INSTANCE.captureChatScreenCommand(e.getScreen());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                Vec3 cam = e.getCamera().getPosition();
                WorldBorderRenderer.render(e.getPoseStack(),
                        Minecraft.getInstance().renderBuffers().bufferSource(), cam.x, cam.y, cam.z);
            }
        });
    }
}
