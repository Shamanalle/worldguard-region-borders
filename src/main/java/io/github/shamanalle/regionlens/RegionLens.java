package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.SequencedMap;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class RegionLens implements ClientModInitializer {
    private static final int CAPACITY = 8;
    private static final int MINT = 0x52F5CF;
    private final WorldGuardReply reply = new WorldGuardReply();
    private final SequencedMap<String, Region> regions = new LinkedHashMap<>();
    private boolean visible = true;
    private boolean grid = true;
    private long nextRequest;
    private KeyMapping inspect;
    private KeyMapping toggle;

    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("regionlens", "main"));
        // Numeric key codes changed in 26.3. Resolve them on the running client.
        inspect = bind("inspect", "key.keyboard.g", category);
        toggle = bind("toggle", "key.keyboard.j", category);
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientSendMessageEvents.COMMAND.register(command -> reply.command(command, Util.getMillis()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && Minecraft.getInstance().level != null) {
                reply.accept(message.getString(), Util.getMillis()).ifPresent(this::show);
            }
        });
        registerCommands();
    }

    private static KeyMapping bind(String action, String key, KeyMapping.Category category) {
        int code = InputConstants.getKey(key).getValue();
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.regionlens." + action, code, category));
    }

    private void reset() {
        regions.clear();
        reply.reset();
        nextRequest = 0;
        visible = true;
    }

    private void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            if (!regions.isEmpty()) reset();
            return;
        }
        while (inspect.consumeClick()) {
            if (client.gui.screen() == null) request("");
        }
        while (toggle.consumeClick()) {
            if (client.gui.screen() == null) toggle();
        }
        if (reply.expire(Util.getMillis())) notice("missing");
        if (!visible || regions.isEmpty()) return;
        int slot = 0;
        for (Region region : regions.values()) {
            String label = region.approximate()
                    ? Component.translatable("regionlens.approx", region.name()).getString() : region.name();
            BorderRenderer.draw(region, client.player.position(), BorderRenderer.color(region, slot++), grid, label);
        }
    }

    private int request(String name) {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() == null || client.hasSingleplayerServer()) return notice("solo");
        long now = Util.getMillis();
        if (now < nextRequest) return 0;
        if (!name.isEmpty() && !name.matches("[\\p{L}\\p{N}_.,'+/\\-]{1,100}")) return notice("invalid");
        nextRequest = now + 1500;
        String command = name.isEmpty() ? "rg info" : "rg info " + name;
        reply.command(command, now);
        client.getConnection().sendCommand(command);
        return 1;
    }

    private int show(Region region) {
        String key = region.name().toLowerCase(Locale.ROOT);
        regions.putLast(key, region);
        if (regions.size() > CAPACITY) regions.pollFirstEntry();
        visible = true;
        int color = BorderRenderer.color(region, regions.size() - 1);
        var text = Component.translatable(region.approximate() ? "regionlens.approx" : "regionlens.name", region.name());
        text.append("  ·  " + region.width() + " × " + region.depth()).withColor(color & 0xFFFFFF);
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(text);
        return 1;
    }

    private int toggle() {
        if (regions.isEmpty()) return notice("empty", inspect.getTranslatedKeyMessage());
        visible = !visible;
        return notice(visible ? "on" : "off");
    }

    private int notice(String key, Object... args) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.translatable("regionlens." + key, args).withColor(MINT));
        return 1;
    }

    private void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                literal("wgb")
                        .executes(c -> request(""))
                        .then(literal("show").then(argument("id", StringArgumentType.greedyString())
                                .executes(c -> request(StringArgumentType.getString(c, "id")))))
                        .then(literal("toggle").executes(c -> toggle()))
                        .then(literal("grid").executes(c -> {
                            grid = !grid;
                            return notice(grid ? "gridOn" : "gridOff");
                        }))
                        .then(literal("clear").executes(c -> {
                            reset();
                            return notice("cleared");
                        }))
                        .then(literal("list").executes(c -> {
                            if (regions.isEmpty()) return notice("empty", inspect.getTranslatedKeyMessage());
                            int i = 0;
                            for (Region r : regions.values()) {
                                String row = "%s  (%d, %d, %d) → (%d, %d, %d)".formatted(
                                        r.name(), r.minX(), r.minY(), r.minZ(), r.maxX(), r.maxY(), r.maxZ());
                                c.getSource().sendFeedback(Component.literal(row).withColor(BorderRenderer.color(r, i++) & 0xFFFFFF));
                            }
                            return 1;
                        }))
                        .then(literal("remove").then(argument("id", StringArgumentType.greedyString())
                                .suggests((c, builder) -> {
                                    regions.values().forEach(r -> builder.suggest(r.name()));
                                    return builder.buildFuture();
                                })
                                .executes(c -> {
                                    String id = StringArgumentType.getString(c, "id").toLowerCase(Locale.ROOT);
                                    return notice(regions.remove(id) == null ? "unknown" : "removed", id);
                                })))
                        .then(manualBox())));
    }

    private ArgumentBuilder<FabricClientCommandSource, ?> manualBox() {
        var range = IntegerArgumentType.integer(-Region.LIMIT, Region.LIMIT);
        ArgumentBuilder<FabricClientCommandSource, ?> tail = argument("z2", range).executes(c ->
                show(Region.of("#", false, getInteger(c, "x1"), getInteger(c, "y1"), getInteger(c, "z1"),
                        getInteger(c, "x2"), getInteger(c, "y2"), getInteger(c, "z2"))));
        for (String coord : new String[]{"y2", "x2", "z1", "y1", "x1"}) {
            tail = argument(coord, range).then(tail);
        }
        return literal("box").then(tail);
    }
}
