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
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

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
    private final RegionStore store = new RegionStore();
    private boolean all, sending, reportDue, refreshPending;
    private long nextProgress;
    private boolean visible = true;
    private boolean openSettings;
    private long nextRequest;
    private KeyMapping inspect;
    private KeyMapping nearby;
    private KeyMapping toggle;
    private KeyMapping settings;
    private ClientLevel lastLevel;
    private String currentScope;
    private boolean hasRequestPos;
    private int reqX, reqY, reqZ;
    private String pendingAutoInfo;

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
        store.setConfigDir(configDir);
    }

    /** Clears in-memory state (e.g. when leaving a world); saved disk files remain intact. */
    public void reset() {
        clearInMemory();
        lastLevel = null;
        currentScope = null;
    }

    private void clearInMemory() {
        openSettings = all = reportDue = refreshPending = hasRequestPos = false;
        pendingAutoInfo = null;
        survey.clear();
        regions.clear();
        reply.reset();
        nextRequest = 0;
        visible = true;
    }

    private void syncWorld(Minecraft client) {
        if (client == null || client.level == null) {
            if (currentScope != null || lastLevel != null || all || !regions.isEmpty() || !survey.regions().isEmpty()) {
                reset();
            }
            return;
        }
        String scope = WorldScope.current(client);
        if (client.level != lastLevel || !Objects.equals(scope, currentScope)) {
            lastLevel = client.level;
            if (!Objects.equals(scope, currentScope)) {
                clearInMemory();
                currentScope = scope;
                loadCurrentWorld();
            } else {
                // Same server and dimension (e.g. respawn or /spawn recreating ClientLevel): keep borders.
                reply.reset();
                hasRequestPos = false;
                pendingAutoInfo = null;
                nextRequest = 0;
            }
        }
    }

    private void loadCurrentWorld() {
        if (currentScope == null) return;
        RegionStore.Snapshot saved = store.load(currentScope);
        if (saved.isEmpty()) return;
        for (Region region : saved.manual()) {
            putManual(region);
        }
        survey.restore(saved.survey());
        all = saved.all() && !survey.regions().isEmpty();
        visible = saved.visible();
    }

    private void persist() {
        if (currentScope == null) return;
        if (refreshPending && survey.regions().isEmpty()) return;
        store.save(currentScope, all, visible, regions.values(), survey.regions().values());
    }

    private void putManual(Region region) {
        String key = region.name().toLowerCase(Locale.ROOT);
        regions.remove(key);
        regions.put(key, region);
        if (regions.size() > CAPACITY) {
            Iterator<String> it = regions.keySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            }
        }
    }

    private void captureRequestPos(Minecraft client) {
        if (client != null && client.player != null) {
            BlockPos pos = client.player.blockPosition();
            reqX = pos.getX();
            reqY = pos.getY();
            reqZ = pos.getZ();
            hasRequestPos = true;
        } else {
            hasRequestPos = false;
        }
    }

    public void onUserCommand(String command) {
        if (sending || command == null) return;
        if (survey.running() && command.matches("(?iu)^/?(?:worldguard:)?(?:rg|region)\\s+.*")) {
            survey.stop("paused");
            reportDue = false;
            finishRefresh("paused");
        }
        if (command.matches("(?iu)^/?(?:worldguard:)?(?:rg|region)\\s+(?:i|info)\\s*$")) {
            captureRequestPos(Minecraft.getInstance());
        } else if (command.matches("(?iu)^/?(?:worldguard:)?(?:rg|region)\\s+(?:i|info)\\s+.*")) {
            hasRequestPos = false;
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
        if (!survey.running()) return true;
        int before = survey.revision();
        boolean consumed = survey.receive(text, Mc.millis());
        if (survey.revision() != before) {
            if (currentScope == null) {
                currentScope = WorldScope.current(Minecraft.getInstance());
            }
            Region fresh = survey.lastUpdated();
            if (fresh != null) {
                String key = fresh.name().toLowerCase(Locale.ROOT);
                if (regions.containsKey(key)) regions.put(key, fresh);
            }
            refreshPending = false;
            persist();
        }
        String missing = survey.pollMissing();
        if (missing != null) {
            if (regions.remove(missing.toLowerCase(Locale.ROOT)) != null) {
                persist();
            }
        }
        return !consumed;
    }

    /** Handles a non-overlay system message when not in survey mode. */
    public void onSystemMessage(String text) {
        Minecraft client = Minecraft.getInstance();
        if (!survey.running() && client.level != null) {
            reply.acceptEvent(text, Mc.millis()).ifPresent(event -> handleReplyEvent(client, event));
        }
    }

    private void handleReplyEvent(Minecraft client, WorldGuardReply.Event event) {
        switch (event.kind()) {
            case REGION:
                hasRequestPos = false;
                show(event.region());
                break;
            case REMOVED:
            case NOT_FOUND:
                hasRequestPos = false;
                evictRegions(client, event.ids());
                break;
            case NO_REGION_HERE:
                evictStaleAtRequestPos(client);
                break;
            case UPDATED:
                handleRegionUpdated(client, event.id(), event.fromOwnCommand());
                break;
            default:
                break;
        }
    }

    private void evictRegions(Minecraft client, List<String> rawIds) {
        if (rawIds == null || rawIds.isEmpty()) return;
        syncWorld(client);
        List<String> evicted = new ArrayList<>();
        for (String rawId : rawIds) {
            if (rawId == null || rawId.isEmpty()) continue;
            String key = rawId.toLowerCase(Locale.ROOT);
            boolean found = regions.remove(key) != null;
            found |= survey.regions().remove(key) != null;
            if (key.equalsIgnoreCase(pendingAutoInfo)) pendingAutoInfo = null;
            if (found && !containsIgnoreCase(evicted, rawId)) {
                evicted.add(rawId);
            }
        }
        if (!evicted.isEmpty()) {
            persist();
            notice("removed", String.join(", ", evicted));
        }
    }

    private void evictStaleAtRequestPos(Minecraft client) {
        if (!hasRequestPos) return;
        hasRequestPos = false;
        syncWorld(client);
        List<String> stale = new ArrayList<>();
        collectStaleAt(regions.values(), stale);
        collectStaleAt(survey.regions().values(), stale);
        if (stale.isEmpty()) return;
        for (String name : stale) {
            String key = name.toLowerCase(Locale.ROOT);
            regions.remove(key);
            survey.regions().remove(key);
        }
        persist();
        notice("removed", String.join(", ", stale));
    }

    private void collectStaleAt(Collection<Region> source, List<String> out) {
        for (Region r : source) {
            if (r.approximate() || "#".equals(r.name())) continue;
            if (r.contains(reqX, reqY, reqZ) && !containsIgnoreCase(out, r.name())) {
                out.add(r.name());
            }
        }
    }

    private static boolean containsIgnoreCase(List<String> list, String value) {
        for (String s : list) {
            if (s.equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    private void handleRegionUpdated(Minecraft client, String id, boolean fromOwnCommand) {
        if (id == null || id.isEmpty() || client.getConnection() == null || client.hasSingleplayerServer()) return;
        syncWorld(client);
        String key = id.toLowerCase(Locale.ROOT);
        boolean tracked = regions.containsKey(key) || survey.regions().containsKey(key);
        if (!fromOwnCommand && !tracked) return;
        if (Mc.millis() >= nextRequest) {
            request(id);
        } else {
            pendingAutoInfo = id;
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
        syncWorld(client);
        if (client.level == null || client.player == null) {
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
        if (reply.expire(now)) {
            hasRequestPos = false;
            notice("missing");
        }
        if (pendingAutoInfo != null && !survey.running() && now >= nextRequest) {
            String id = pendingAutoInfo;
            pendingAutoInfo = null;
            request(id);
        }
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
        syncWorld(Minecraft.getInstance());
        if (all) {
            survey.stop("paused");
            all = reportDue = false;
            finishRefresh("paused");
            persist();
            return notice("manual");
        }
        if (!survey.regions().isEmpty()) {
            all = visible = true;
            persist();
            return notice("complete", survey.regions().size());
        }
        return refresh();
    }

    public int refresh() {
        syncWorld(Minecraft.getInstance());
        if (survey.running()) return notice("progress", survey.page(), survey.pages(), survey.regions().size());
        reply.reset();
        hasRequestPos = false;
        pendingAutoInfo = null;
        all = visible = reportDue = refreshPending = true;
        survey.start();
        nextProgress = Mc.millis() + 3000;
        Object keyLabel = nearby != null ? nearby.getTranslatedKeyMessage() : Txt.literal("K");
        return notice("starting", keyLabel);
    }

    private void finishRefresh(String result) {
        boolean authoritative = "complete".equals(result) || "emptyList".equals(result);
        boolean restricted = "ownOnly".equals(result) || "limited".equals(result);
        if (authoritative) {
            refreshPending = false;
            // Server gave the full list: prune deleted server regions from manual cache, keep manual "#" boxes.
            Iterator<Map.Entry<String, Region>> it = regions.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Region> entry = it.next();
                Region existing = entry.getValue();
                if ("#".equals(existing.name())) continue;
                Region fresh = survey.regions().get(entry.getKey());
                if (fresh != null) {
                    entry.setValue(fresh);
                } else {
                    it.remove();
                }
            }
            persist();
            return;
        }
        if (restricted) {
            refreshPending = false;
            // Restricted list omits other players' regions; keep manual entries and merge missing ones into survey.
            for (Map.Entry<String, Region> entry : regions.entrySet()) {
                Region fresh = survey.regions().get(entry.getKey());
                if (fresh != null) {
                    entry.setValue(fresh);
                } else {
                    survey.regions().put(entry.getKey(), entry.getValue());
                }
            }
            persist();
            return;
        }
        if (!refreshPending) return;
        refreshPending = false;
        if (!survey.regions().isEmpty()) {
            for (Map.Entry<String, Region> entry : regions.entrySet()) {
                Region fresh = survey.regions().get(entry.getKey());
                if (fresh != null) entry.setValue(fresh);
            }
            persist();
            return;
        }
        // Refresh was interrupted before receiving anything; restore previously cached survey regions if present.
        if (currentScope != null) {
            RegionStore.Snapshot saved = store.load(currentScope);
            if (!saved.survey().isEmpty()) {
                survey.restore(saved.survey());
            }
        }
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
            String res = survey.result();
            finishRefresh(res);
            persist();
            notice(res, survey.regions().size());
        } else if (survey.running() && now >= nextProgress) {
            notice(survey.limited() ? "progressLimited" : "progress",
                    survey.page(), survey.pages(), survey.regions().size());
            nextProgress = now + 3000;
        }
    }

    public int request(String name) {
        Minecraft client = Minecraft.getInstance();
        syncWorld(client);
        if (client.getConnection() == null || client.hasSingleplayerServer()) return notice("solo");
        long now = Mc.millis();
        if (now < nextRequest) return 0;
        if (!name.isEmpty() && !name.matches("[\\p{L}\\p{N}_.,'+/\\-]{1,100}")) return notice("invalid");
        nextRequest = now + 1500;
        String command = name.isEmpty() ? "rg info" : "rg info " + name;
        if (name.isEmpty()) captureRequestPos(client);
        else hasRequestPos = false;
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
        Minecraft client = Minecraft.getInstance();
        syncWorld(client);
        String key = region.name().toLowerCase(Locale.ROOT);
        if (all || (!survey.regions().isEmpty() && !"#".equals(region.name()))) {
            survey.regions().put(key, region);
        }
        putManual(region);
        visible = true;
        refreshPending = false;
        persist();
        int color = BorderGeometry.color(region, all ? slot(region) : regions.size() - 1);
        MutableComponent text = Txt.translatable(region.approximate() ? "regionlens.approx" : "regionlens.name", region.name());
        text.append("  ·  " + region.width() + " × " + region.depth());
        Mc.overlay(client, Txt.colored(text, color));
        return 1;
    }

    public int toggle() {
        syncWorld(Minecraft.getInstance());
        if (!all && regions.isEmpty()) {
            Object keyLabel = inspect != null ? inspect.getTranslatedKeyMessage() : Txt.literal("U");
            return notice("empty", keyLabel);
        }
        visible = !visible;
        if (!visible && survey.running()) {
            survey.stop("paused");
            reportDue = false;
            finishRefresh("paused");
            persist();
            return notice("paused");
        }
        persist();
        return notice(visible ? "on" : "off");
    }

    public int toggleGrid() {
        display.grid = !display.grid;
        if (!display.save()) return notice("saveError");
        return notice(display.grid ? "gridOn" : "gridOff");
    }

    public int clear() {
        Minecraft client = Minecraft.getInstance();
        syncWorld(client);
        String scope = currentScope;
        ClientLevel level = lastLevel;
        clearInMemory();
        currentScope = scope;
        lastLevel = level;
        if (scope != null) store.delete(scope);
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
        syncWorld(client);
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
        syncWorld(Minecraft.getInstance());
        String id = rawId.toLowerCase(Locale.ROOT);
        boolean found = regions.remove(id) != null;
        found |= survey.regions().remove(id) != null;
        if (id.equalsIgnoreCase(pendingAutoInfo)) pendingAutoInfo = null;
        if (found) persist();
        return notice(found ? "removed" : "unknown", id);
    }

    public int notice(String key, Object... args) {
        Mc.overlay(Minecraft.getInstance(), Txt.colored(Txt.translatable("regionlens." + key, args), MINT));
        return 1;
    }
}
