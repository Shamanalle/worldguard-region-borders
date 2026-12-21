package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Shared by Mod Menu, the optional settings shortcut and /wgb settings. */
final class SettingsScreen extends Screen {
    private static final int MINT = 0xFF66F2D1;
    private static final int WHITE = 0xFFF2F7FC;
    private static final int DIM = 0xFFA8B8CA;
    private static final int WARN = 0xFFFFB766;
    private static final int W = 296, H = 214;
    private final Screen parent;
    private final List<Control> controls = new ArrayList<>();
    private final KeyMapping[] keys = RegionBorders.shortcuts;
    private final String[] actions = {"inspect", "all", "toggle", "settings"};
    private final Control[] binds = new Control[4], clears = new Control[4], resets = new Control[4];
    private Control grid, names;
    private int editing = -1;
    private boolean saveFailed;

    SettingsScreen(Screen parent) {
        super(Component.literal("WorldGuard: Region Borders"));
        this.parent = parent;
    }

    private static Component tr(String id, Object... args) {
        return Component.translatable("regionlens.ui." + id, args);
    }

    @Override protected void init() {
        int left = (width - W) / 2, top = (height - H) / 2;
        controls.clear();
        Control panel = new Control(left, top, W, H, title, null);
        panel.active = false;
        addRenderableWidget(panel);
        for (int i = 0; i < keys.length; i++) {
            int row = i, y = top + 44 + 23 * i;
            binds[i] = button(left + 130, y, 72, tr(actions[i]), () -> {
                editing = row;
                refresh();
            });
            clears[i] = button(left + 206, y, 20, Component.literal("×"),
                    () -> assign(row, InputConstants.UNKNOWN));
            clears[i].setTooltip(Tooltip.create(tr("clear", tr(actions[i]))));
            resets[i] = button(left + 230, y, 54, Component.translatable("controls.reset"),
                    () -> assign(row, keys[row].getDefaultKey()));
        }
        grid = button(left + 12, top + 143, 134, tr("grid"), () -> {
            RegionBorders.display.grid = !RegionBorders.display.grid;
            saveDisplay();
        });
        names = button(left + 150, top + 143, 134, tr("names"), () -> {
            RegionBorders.display.names = !RegionBorders.display.names;
            saveDisplay();
        });
        button(left + 12, top + 183, 272, Component.translatable("gui.done"), this::onClose).primary = true;
        refresh();
    }

    private Control button(int x, int y, int width, Component label, Runnable press) {
        Control control = new Control(x, y, width, 19, label, press);
        controls.add(control);
        return addRenderableWidget(control);
    }

    private void saveDisplay() {
        saveFailed = !RegionBorders.display.save();
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < keys.length; i++) {
            KeyMapping key = keys[i];
            Component conflict = null;
            if (!key.isUnbound()) {
                for (KeyMapping other : minecraft.options.keyMappings) {
                    if (other != key && !other.getName().startsWith("key.debug.") && other.same(key)) {
                        conflict = Component.translatable(other.getName());
                        break;
                    }
                }
            }
            boolean waiting = i == editing;
            Component value = key.isUnbound() ? tr("none") : key.getTranslatedKeyMessage();
            String id = key.saveString();
            if (id.matches("key[.]keyboard[.][a-z]")) {
                String latin = id.substring(id.length() - 1).toUpperCase(java.util.Locale.ROOT);
                if (!latin.equalsIgnoreCase(value.getString())) value = Component.literal(latin + " · ").append(value);
            }
            binds[i].setMessage(waiting ? tr("press") : value);
            binds[i].tint = waiting ? MINT : conflict != null ? WARN : key.isUnbound() ? DIM : WHITE;
            binds[i].setTooltip(conflict == null ? null : Tooltip.create(tr("conflict", conflict)));
            clears[i].active = !key.isUnbound();
            resets[i].active = !key.isDefault();
        }
        grid.checked = RegionBorders.display.grid;
        names.checked = RegionBorders.display.names;
    }

    private void assign(int row, InputConstants.Key key) {
        editing = -1;
        keys[row].setKey(key);
        KeyMapping.resetMapping();
        minecraft.options.save();
        refresh();
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (editing < 0) return super.keyPressed(event);
        InputConstants.Key key = InputConstants.getKey(event);
        if (event.isEscape()) assign(editing, InputConstants.UNKNOWN);
        else if (!key.equals(InputConstants.UNKNOWN)) assign(editing, key);
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (editing >= 0) {
            for (Control c : controls) {
                if (c.active && c.isMouseOver(event.x(), event.y())) {
                    editing = -1;
                    refresh();
                    return super.mouseClicked(event, twice);
                }
            }
            assign(editing, InputConstants.Type.MOUSE.getOrCreate(event.button()));
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    private void panel(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x + 2, y + 3, x + W + 2, y + H + 3, 0x7704060C);
        g.fill(x, y, x + W, y + H, 0xFC101824);
        g.outline(x, y, W, H, 0xFF37485A);
        g.fill(x + 1, y + 1, x + W - 1, y + 26, 0xFF192635);
        g.fill(x + 1, y + 1, x + 3, y + 26, MINT);
        g.outline(x + 12, y + 10, 10, 10, 0xFFB19AFF);
        g.outline(x + 16, y + 6, 10, 10, MINT);
        g.fill(x + 17, y + 11, x + 21, y + 15, 0xFFFFC45B);
        Component heading = title.copy().withStyle(net.minecraft.ChatFormatting.BOLD);
        if (font.width(heading) > W - 44) heading = title;
        g.text(font, heading, x + 32, y + 9, WHITE, false);
        Component tag = tr("client");
        if (font.width(heading) + font.width(tag) <= W - 52) {
            g.text(font, tag, x + W - 12 - font.width(tag), y + 9, MINT, false);
        }
        g.text(font, tr("keys"), x + 12, y + 31, DIM, false);
        for (int i = 0; i < actions.length; i++) {
            int row = y + 44 + 23 * i;
            g.text(font, tr(actions[i]), x + 12, row + 5, i == editing ? MINT : WHITE, false);
        }
        g.fill(x + 12, y + 137, x + W - 12, y + 138, 0xFF2C3949);
        Component hint = saveFailed ? Component.translatable("regionlens.saveError")
                : tr(editing < 0 ? "hint" : "capture");
        g.centeredText(font, hint, x + W / 2, y + 168, saveFailed ? WARN : editing < 0 ? DIM : MINT);
    }

    private final class Control extends AbstractWidget {
        private final Runnable press;
        int tint = WHITE;
        boolean primary;
        Boolean checked;

        Control(int x, int y, int w, int h, Component text, Runnable press) {
            super(x, y, w, h, text);
            this.press = press;
        }

        // Minecraft 26.4 removed the mouse and partial tick arguments.
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) { paint(g); }
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) { paint(g); }

        private void paint(GuiGraphicsExtractor g) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            if (press == null) {
                panel(g, x, y);
                return;
            }
            boolean hot = active && (isHovered() || isFocused());
            int bg = primary ? (hot ? 0xFF80FFE1 : MINT) : hot ? 0xFF2D4253 : active ? 0xFF202F40 : 0xFF16212D;
            g.fill(x, y, x + w, y + h, bg);
            g.outline(x, y, w, h, hot ? MINT : primary ? 0xFF41CFAF : active ? 0xFF3B4D62 : 0xFF263444);
            int color = primary ? 0xFF0D2526 : active ? tint : 0xFF77879A;
            String value = getMessage().getString();
            if (checked != null) {
                g.text(font, value, x + 7, y + 6, color, false);
                int sx = x + w - 29;
                g.fill(sx, y + 5, sx + 22, y + 14, checked ? 0xFF258675 : 0xFF506076);
                int thumb = sx + (checked ? 13 : 2);
                g.fill(thumb, y + 6, thumb + 7, y + 13, checked ? MINT : DIM);
            } else {
                if (font.width(value) > w - 6) value = font.plainSubstrByWidth(value, w - 13) + "...";
                g.text(font, value, x + (w - font.width(value)) / 2, y + 6, color, false);
            }
        }

        @Override public void onClick(MouseButtonEvent event, boolean twice) {
            if (active && press != null) press.run();
        }

        @Override public boolean keyPressed(KeyEvent event) {
            if (!active || press == null || !event.isSelection()) return false;
            playButtonClickSound(minecraft.getSoundManager());
            press.run();
            return true;
        }

        @Override protected void updateWidgetNarration(NarrationElementOutput out) {
            if (press != null) defaultButtonNarrationText(out);
        }
    }
}
