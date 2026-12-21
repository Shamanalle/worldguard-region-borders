package io.github.shamanalle.regionlens;

import io.github.shamanalle.regionlens.compat.BorderEmitter;
import io.github.shamanalle.regionlens.compat.Mc;
import io.github.shamanalle.regionlens.compat.ScreenSwitch;
import io.github.shamanalle.regionlens.compat.Txt;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Loader- and version-independent client controller for WorldGuard: Region Borders. */
public final class RegionController {
    private static final int CAPACITY = 8;
    private static final int MINT = 0x52F5CF;

    public static final RegionController INSTANCE = new RegionController();
    public static final DisplaySettings display = new DisplaySettings();
    public static KeyMapping[] shortcuts;

    private final WorldGuardReply reply = new WorldGuardReply();
    private final Map<String, Region> regions = new LinkedHashMap<>();
    private final RegionSurvey survey = new RegionSurvey();
    private boolean all, sending, reportDue;
    private long nextProgress;
    private boolean visible = true;
    private boolean openSettings;
    private long nextRequest;
    private KeyMapping inspect;
    private KeyMapping nearby;
    private KeyMapping toggle;
    private KeyMapping settings;
    private ClientLevel lastLevel;

    private RegionController() {
    }

    public void init(Path configDir, KeyMapping inspect, KeyMapping nearby, KeyMapping toggle, KeyMapping settings) {
        this.inspect = inspect;
        this.nearby = nearby;
        this.toggle = toggle;
        this.settings = settings;
        shortcuts = new KeyMapping[]{inspect, nearby, toggle, settings};
        display.setConfigDir(configDir);
        display.load();
    }

    public void reset() {
        openSettings = all = reportDue = false;
        survey.clear();
        regions.clear();
        reply.reset();
        nextRequest = 0;
        visible = true;
    }

    public void onUserCommand(String command) {
        if (sending || command == null) return;
        if (survey.running() && command.matches("(?iu)^/?(?:worldguard:)?(?:rg|region)\\s+.*")) {
            survey.stop("paused");
            reportDue = false;
        }
        reply.command(command, Mc.millis());
    }

    public void captureChatScreenCommand(Screen screen) {
        if (!(screen instanceof ChatScreen)) return;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof EditBox) {
                String text = Jv.strip(((EditBox) child).getValue());
                if (text.startsWith("/")) {
                    onUserCommand(text.substring(1));
                }
                break;
            }
        }
    }

    /** Returns false if this system message should be suppressed from chat during an active survey. */
    public boolean onSystemMessageAllow(String text) {
        return !survey.running() || !survey.receive(text, Mc.millis());
    }

    /** Handles a non-overlay system message when not in survey mode. */
    public void onSystemMessage(String text) {
        if (!survey.running() && Minecraft.getInstance().level != null) {
            reply.accept(text, Mc.millis()).ifPresent(this::show);
        }
    }

    /** Combined handler for loaders whose chat event fires once and can be cancelled (Forge/NeoForge/legacy Fabric). */
    public boolean handleIncomingSystemMessage(String text, boolean overlay) {
        if (overlay || text == null) return false;
        if (!onSystemMessageAllow(text)) return true;
        onSystemMessage(text);
        return false;
    }

    public void tick(Minecraft client) {
        if (client.level != lastLevel) {
            lastLevel = client.level;
            reset();
        }
        if (client.level == null || client.player == null) {
            if (all || !regions.isEmpty() || !survey.regions().isEmpty()) reset();
            return;
        }
        if (settings != null) {
            while (settings.consumeClick()) {
                if (ScreenSwitch.current(client) == null) openSettings = true;
            }
        }
        if (openSettings && ScreenSwitch.current(client) == null) {
            openSettings = false;
            ScreenSwitch.open(client, new SettingsScreen(null));
        }
        if (inspect != null) {
            while (inspect.consumeClick()) {
                if (ScreenSwitch.current(client) == null) request("");
            }
        }
        if (toggle != null) {
            while (toggle.consumeClick()) {
                if (ScreenSwitch.current(client) == null) toggle();
            }
        }
        if (nearby != null) {
            while (nearby.consumeClick()) {
                if (ScreenSwitch.current(client) == null) toggleAll();
            }
        }
        long now = Mc.millis();
        if (reply.expire(now)) notice("missing");
        if (all && visible) updateSurvey(client, now);
        if (!visible) return;
        BorderEmitter.onTick(client, this);
    }

    public boolean hasVisibleRegions() {
        if (!visible) return false;
        return all ? !survey.regions().isEmpty() : !regions.isEmpty();
    }

    public void emitVisible(Minecraft client, BorderGeometry.Sink sink) {
        if (!hasVisibleRegions() || client.level == null || client.player == null) return;
        Vec3 player = client.player.position();
        BlockPos pos = client.player.blockPosition();
        RenderWindow window = all
                ? new RenderWindow(pos.getX() >> 4, pos.getZ() >> 4, Mc.renderDistance(client)) : null;
        RenderWindow.Loaded loaded = client.level.getChunkSource()::hasChunk;
        Collection<Region> plots = activeRegions();

        // Defer just the best candidate. This avoids a second pass over loaded chunks
        // and draws the bright edges last when two plots share a wall.
        Region nearest = null;
        int nearestSlot = 0, index = 0;
        double best = Double.POSITIVE_INFINITY;
        for (Region region : plots) {
            if (window != null && !window.intersects(region, loaded)) continue;
            int colorSlot = all ? slot(region) : index++;
            if (!display.focusNearby) {
                emitOne(region, colorSlot, player, window, BorderGeometry.Style.CLASSIC, sink);
                continue;
            }
            double distance = BorderGeometry.wallDistanceSquared(region, player.x, player.y, player.z);
            if (distance < best) {
                if (nearest != null) {
                    emitOne(nearest, nearestSlot, player, window, BorderGeometry.Style.NEIGHBOUR, sink);
                }
                nearest = region;
                nearestSlot = colorSlot;
                best = distance;
            } else {
                emitOne(region, colorSlot, player, window, BorderGeometry.Style.NEIGHBOUR, sink);
            }
        }
        if (nearest != null) emitOne(nearest, nearestSlot, player, window, BorderGeometry.Style.FOCUS, sink);
    }

    private void emitOne(Region region, int index, Vec3 player, RenderWindow window,
                         BorderGeometry.Style style, BorderGeometry.Sink sink) {
        String label = null;
        if (display.names) {
            label = region.approximate()
                    ? Txt.translatable("regionlens.approx", region.name()).getString()
                    : region.name();
        }
        BorderGeometry.emit(region, player.x, player.y, player.z, BorderGeometry.color(region, index),
                display, style, label, window, sink);
    }

    public static int slot(Region r) {
        return Math.floorMod(r.name().toLowerCase(Locale.ROOT).hashCode(), 4);
    }

    public int toggleAll() {
        if (all) {
            survey.stop("paused");
            all = reportDue = false;
            return notice("manual");
        }
        return refresh();
    }

    public int refresh() {
        if (survey.running()) return notice("progress", survey.page(), survey.pages(), survey.regions().size());
        reply.reset();
        all = visible = reportDue = true;
        survey.start();
        survey.regions().putAll(regions);
        nextProgress = Mc.millis() + 3000;
        Object keyLabel = nearby != null ? nearby.getTranslatedKeyMessage() : Txt.literal("K");
        return notice("starting", keyLabel);
    }

    private void updateSurvey(Minecraft client, long now) {
        if (client.getConnection() == null) return;
        String command = survey.next(now);
        if (command != null) {
            sending = true;
            try {
                Mc.sendCommand(client, command);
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

    public int request(String name) {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() == null || client.hasSingleplayerServer()) return notice("solo");
        long now = Mc.millis();
        if (now < nextRequest) return 0;
        if (!name.isEmpty() && !name.matches("[\\p{L}\\p{N}_.,'+/\\-]{1,100}")) return notice("invalid");
        nextRequest = now + 1500;
        String command = name.isEmpty() ? "rg info" : "rg info " + name;
        reply.command(command, now);
        sending = true;
        try {
            Mc.sendCommand(client, command);
        } finally {
            sending = false;
        }
        return 1;
    }

    public int show(Region region) {
        String key = region.name().toLowerCase(Locale.ROOT);
        if (all) survey.regions().put(key, region);
        regions.remove(key);
        regions.put(key, region);
        if (regions.size() > CAPACITY) {
            Iterator<String> it = regions.keySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
        }
        visible = true;
        int color = BorderGeometry.color(region, all ? slot(region) : regions.size() - 1);
        MutableComponent text = Txt.translatable(region.approximate() ? "regionlens.approx" : "regionlens.name", region.name());
        text.append("  ·  " + region.width() + " × " + region.depth());
        Mc.overlay(Minecraft.getInstance(), Txt.colored(text, color));
        return 1;
    }

    public int toggle() {
        if (!all && regions.isEmpty()) {
            Object keyLabel = inspect != null ? inspect.getTranslatedKeyMessage() : Txt.literal("U");
            return notice("empty", keyLabel);
        }
        visible = !visible;
        if (!visible && survey.running()) {
            survey.stop("paused");
            reportDue = false;
            return notice("paused");
        }
        return notice(visible ? "on" : "off");
    }

    public int toggleGrid() {
        display.grid = !display.grid;
        if (!display.save()) return notice("saveError");
        return notice(display.grid ? "gridOn" : "gridOff");
    }

    public int clear() {
        reset();
        return notice("cleared");
    }

    public void openSettingsLater() {
        openSettings = true;
    }

    public Collection<Region> activeRegions() {
        return (all ? survey.regions() : regions).values();
    }

    public int list() {
        Minecraft client = Minecraft.getInstance();
        Map<String, Region> shown = all ? survey.regions() : regions;
        if (shown.isEmpty()) {
            Object keyLabel = inspect != null ? inspect.getTranslatedKeyMessage() : Txt.literal("U");
            return notice("empty", keyLabel);
        }
        int i = 0;
        for (Region r : shown.values()) {
            if (i == 20) {
                Mc.feedback(client, Txt.translatable("regionlens.more", shown.size() - i));
                break;
            }
            i++;
            String row = String.format(Locale.ROOT, "%s  (%d, %d, %d) → (%d, %d, %d)",
                    r.name(), r.minX(), r.minY(), r.minZ(), r.maxX(), r.maxY(), r.maxZ());
            int color = BorderGeometry.color(r, all ? slot(r) : i - 1);
            Mc.feedback(client, Txt.colored(Txt.literal(row), color));
        }
        return 1;
    }

    public int remove(String rawId) {
        String id = rawId.toLowerCase(Locale.ROOT);
        boolean found = regions.remove(id) != null;
        if (all) found |= survey.regions().remove(id) != null;
        return notice(found ? "removed" : "unknown", id);
    }

    public int notice(String key, Object... args) {
        Mc.overlay(Minecraft.getInstance(), Txt.colored(Txt.translatable("regionlens." + key, args), MINT));
        return 1;
    }
}
