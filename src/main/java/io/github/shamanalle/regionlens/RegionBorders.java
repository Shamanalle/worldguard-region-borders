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

public final class RegionBorders implements ClientModInitializer {
    private static final int CAPACITY = 8;
    private static final int MINT = 0x52F5CF;
    private final WorldGuardReply reply = new WorldGuardReply();
    private final SequencedMap<String, Region> regions = new LinkedHashMap<>();
    private final RegionSurvey survey = new RegionSurvey();
    private boolean all, sending, reportDue;
    private long nextProgress;
    private KeyMapping nearby;
    private boolean visible = true;
    static final DisplaySettings display = new DisplaySettings();
    static KeyMapping[] shortcuts;
    private KeyMapping settings;
    private boolean openSettings;
    private long nextRequest;
    private KeyMapping inspect;
    private KeyMapping toggle;

    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("regionlens", "main"));
        // Numeric key codes changed in 26.3. Resolve them on the running client.
        inspect = bind("inspect", "key.keyboard.u", category);
        toggle = bind("toggle", "key.keyboard.j", category);
        nearby = bind("all", "key.keyboard.k", category);
        settings = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.regionlens.settings", InputConstants.UNKNOWN.getValue(), category));
        shortcuts = new KeyMapping[]{inspect, nearby, toggle, settings};
        display.load();
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientSendMessageEvents.COMMAND.register(command -> {
            if (sending) return;
            if (survey.running() && command.matches("(?iu)^/?(?:worldguard:)?(?:rg|region)\\s+.*")) {
                survey.stop("paused");
                reportDue = false;
            }
            reply.command(command, Util.getMillis());
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) ->
                overlay || !survey.running() || !survey.receive(message.getString(), Util.getMillis()));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay && !survey.running() && Minecraft.getInstance().level != null) {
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
        openSettings = all = reportDue = false;
        survey.clear();
        regions.clear();
        reply.reset();
        nextRequest = 0;
        visible = true;
    }

    private void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            if (all || !regions.isEmpty() || !survey.regions().isEmpty()) reset();
            return;
        }
        while (settings.consumeClick()) {
            if (client.gui.screen() == null) openSettings = true;
        }
        if (openSettings && client.gui.screen() == null) {
            openSettings = false;
            client.gui.setScreen(new SettingsScreen(null));
        }
        while (inspect.consumeClick()) {
            if (client.gui.screen() == null) request("");
        }
        while (toggle.consumeClick()) {
            if (client.gui.screen() == null) toggle();
        }
        while (nearby.consumeClick()) {
            if (client.gui.screen() == null) toggleAll();
        }
        long now = Util.getMillis();
        if (reply.expire(now)) notice("missing");
        if (all && visible) updateSurvey(client, now);
        if (!visible) return;

        if (all) {
            var pos = client.player.blockPosition();
            var window = new RenderWindow(pos.getX() >> 4, pos.getZ() >> 4,
                    client.options.getEffectiveRenderDistance());
            RenderWindow.Loaded loaded = client.level.getChunkSource()::hasChunk;
            for (Region region : survey.regions().values()) {
                if (window.intersects(region, loaded)) draw(client, region, slot(region), window);
            }
        } else {
            int index = 0;
            for (Region region : regions.values()) draw(client, region, index++, null);
        }
    }

    private static int slot(Region r) {
        return Math.floorMod(r.name().toLowerCase(Locale.ROOT).hashCode(), 4);
    }

    private void draw(Minecraft client, Region region, int index, RenderWindow window) {
        String label = region.approximate()
                ? Component.translatable("regionlens.approx", region.name()).getString() : region.name();
        BorderRenderer.draw(region, client.player.position(), BorderRenderer.color(region, index), display.grid, display.names ? label : null, window);
    }

    private int toggleAll() {
        if (all) {
            survey.stop("paused");
            all = reportDue = false;
            return notice("manual");
        }
        return refresh();
    }

    private int refresh() {
        if (survey.running()) return notice("progress", survey.page(), survey.pages(), survey.regions().size());
        reply.reset();
        all = visible = reportDue = true;
        survey.start();
        survey.regions().putAll(regions);
        nextProgress = Util.getMillis() + 3000;
        return notice("starting", nearby.getTranslatedKeyMessage());
    }

    private void updateSurvey(Minecraft client, long now) {
        if (client.getConnection() == null) return;
        String command = survey.next(now);
        if (command != null) {
            sending = true;
            try {
                client.getConnection().sendCommand(command);
            } finally {
                sending = false;
            }
        }
        if (reportDue && !survey.running()) {
            reportDue = false;
            notice(survey.result(), survey.regions().size());
        } else if (survey.running() && now >= nextProgress) {
            notice(survey.limited() ? "progressLimited" : "progress",
                    survey.page(), survey.pages(), survey.regions().size());
            nextProgress = now + 3000;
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
        if (all) survey.regions().put(key, region);
        regions.putLast(key, region);
        if (regions.size() > CAPACITY) regions.pollFirstEntry();
        visible = true;
        int color = BorderRenderer.color(region, all ? slot(region) : regions.size() - 1);
        var text = Component.translatable(region.approximate() ? "regionlens.approx" : "regionlens.name", region.name());
        text.append("  ·  " + region.width() + " × " + region.depth()).withColor(color & 0xFFFFFF);
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(text);
        return 1;
    }

    private int toggle() {
        if (!all && regions.isEmpty()) return notice("empty", inspect.getTranslatedKeyMessage());
        visible = !visible;
        if (!visible && survey.running()) {
            survey.stop("paused");
            reportDue = false;
            return notice("paused");
        }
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
                        .then(literal("settings").executes(c -> {
                            openSettings = true;
                            return 1;
                        }))
                        .then(literal("all").executes(c -> toggleAll()))
                        .then(literal("refresh").executes(c -> refresh()))
                        .then(literal("toggle").executes(c -> toggle()))
                        .then(literal("grid").executes(c -> {
                            display.grid = !display.grid;
                            if (!display.save()) return notice("saveError");
                            return notice(display.grid ? "gridOn" : "gridOff");
                        }))
                        .then(literal("clear").executes(c -> {
                            reset();
                            return notice("cleared");
                        }))
                        .then(literal("list").executes(c -> {
                            var shown = all ? survey.regions() : regions;
                            if (shown.isEmpty()) return notice("empty", inspect.getTranslatedKeyMessage());
                            int i = 0;
                            for (Region r : shown.values()) {
                                if (i == 20) {
                                    c.getSource().sendFeedback(Component.translatable("regionlens.more", shown.size() - i));
                                    break;
                                }
                                i++;
                                String row = "%s  (%d, %d, %d) → (%d, %d, %d)".formatted(
                                        r.name(), r.minX(), r.minY(), r.minZ(), r.maxX(), r.maxY(), r.maxZ());
                                c.getSource().sendFeedback(Component.literal(row).withColor(BorderRenderer.color(r, all ? slot(r) : i - 1) & 0xFFFFFF));
                            }
                            return 1;
                        }))
                        .then(literal("remove").then(argument("id", StringArgumentType.greedyString())
                                .suggests((c, builder) -> {
                                    (all ? survey.regions() : regions).values().stream()
                                            .filter(r -> r.name().startsWith(builder.getRemaining()))
                                            .limit(50).forEach(r -> builder.suggest(r.name()));
                                    return builder.buildFuture();
                                })
                                .executes(c -> {
                                    String id = StringArgumentType.getString(c, "id").toLowerCase(Locale.ROOT);
                                    boolean found = regions.remove(id) != null;
                                    if (all) found |= survey.regions().remove(id) != null;
                                    return notice(found ? "removed" : "unknown", id);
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
