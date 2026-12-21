package io.github.shamanalle.regionlens;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.shamanalle.regionlens.compat.Txt;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Settings screen for Minecraft 1.17.1 - 1.18.2 (PoseStack + renderButton + isHovered/isFocused + updateNarration). */
public final class SettingsScreen extends Screen {
    private final Screen parent;
    private final List<Control> controls = new ArrayList<>();
    private final KeyMapping[] keys = RegionController.shortcuts;
    private final Control[] binds = new Control[4], clears = new Control[4], resets = new Control[4];
    private Control grid, names, feetGuide, focusNearby;
    private int editing = -1;
    private boolean saveFailed;

    public SettingsScreen(Screen parent) {
        super(Txt.literal("WorldGuard: Region Borders"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = (width - SettingsPanel.W) / 2, top = (height - SettingsPanel.H) / 2;
        controls.clear();
        Control panel = new Control(left, top, SettingsPanel.W, SettingsPanel.H, title, null);
        panel.active = false;
        addRenderableWidget(panel);
        for (int i = 0; i < keys.length; i++) {
            int row = i, y = top + 44 + 23 * i;
            binds[i] = button(left + 130, y, 72, SettingsPanel.tr(SettingsPanel.ACTIONS[i]), () -> {
                editing = row;
                refresh();
            });
            clears[i] = button(left + 206, y, 20, Txt.literal("×"),
                    () -> assign(row, InputConstants.UNKNOWN));
            clears[i].hoverTip = SettingsPanel.tr("clear", SettingsPanel.tr(SettingsPanel.ACTIONS[i]));
            resets[i] = button(left + 230, y, 54, Txt.translatable("controls.reset"),
                    () -> assign(row, keys[row].getDefaultKey()));
        }
        grid = button(left + 12, top + 143, 134, SettingsPanel.tr("grid"), () -> {
            RegionController.display.grid = !RegionController.display.grid;
            saveDisplay();
        });
        names = button(left + 150, top + 143, 134, SettingsPanel.tr("names"), () -> {
            RegionController.display.names = !RegionController.display.names;
            saveDisplay();
        });
        feetGuide = button(left + 12, top + SettingsPanel.GUIDE_ROW, 134, SettingsPanel.tr("feetGuide"), () -> {
            RegionController.display.feetGuide = !RegionController.display.feetGuide;
            saveDisplay();
        });
        focusNearby = button(left + 150, top + SettingsPanel.GUIDE_ROW, 134, SettingsPanel.tr("focusNearby"), () -> {
            RegionController.display.focusNearby = !RegionController.display.focusNearby;
            saveDisplay();
        });
        feetGuide.hoverTip = SettingsPanel.tr("feetGuideTip");
        focusNearby.hoverTip = SettingsPanel.tr("focusNearbyTip");
        button(left + 12, top + SettingsPanel.DONE_ROW, 272, Txt.translatable("gui.done"), this::onClose).primary = true;
        refresh();
    }

    private Control button(int x, int y, int width, Component label, Runnable press) {
        Control control = new Control(x, y, width, 19, label, press);
        controls.add(control);
        return addRenderableWidget(control);
    }

    private void saveDisplay() {
        saveFailed = !RegionController.display.save();
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < keys.length; i++) {
            KeyMapping key = keys[i];
            Component conflict = SettingsPanel.findConflict(minecraft, key);
            boolean waiting = i == editing;
            binds[i].setMessage(waiting ? SettingsPanel.tr("press") : SettingsPanel.keyLabel(key));
            binds[i].tint = waiting ? SettingsPanel.MINT : conflict != null ? SettingsPanel.WARN
                    : key.isUnbound() ? SettingsPanel.DIM : SettingsPanel.WHITE;
            binds[i].hoverTip = conflict == null ? null : SettingsPanel.tr("conflict", conflict);
            clears[i].active = !key.isUnbound();
            resets[i].active = !key.isDefault();
        }
        grid.checked = RegionController.display.grid;
        names.checked = RegionController.display.names;
        feetGuide.checked = RegionController.display.feetGuide;
        focusNearby.checked = RegionController.display.focusNearby;
    }

    private void assign(int row, InputConstants.Key key) {
        editing = -1;
        keys[row].setKey(key);
        KeyMapping.resetMapping();
        minecraft.options.save();
        refresh();
    }

    @Override
    public void render(PoseStack pose, int mx, int my, float tick) {
        super.render(pose, mx, my, tick);
        for (Control c : controls) {
            if (c.hoverTip != null && c.isMouseOver(mx, my)) {
                renderTooltip(pose, c.hoverTip, mx, my);
                break;
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (editing < 0) return super.keyPressed(keyCode, scanCode, modifiers);
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            assign(editing, InputConstants.UNKNOWN);
        } else {
            InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
            if (!key.equals(InputConstants.UNKNOWN)) assign(editing, key);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (editing >= 0) {
            for (Control c : controls) {
                if (c.active && c.isMouseOver(mouseX, mouseY)) {
                    editing = -1;
                    refresh();
                    return super.mouseClicked(mouseX, mouseY, button);
                }
            }
            assign(editing, InputConstants.Type.MOUSE.getOrCreate(button));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private UiCanvas canvas(PoseStack pose) {
        return new UiCanvas() {
            @Override public void fill(int x1, int y1, int x2, int y2, int argb) { GuiComponent.fill(pose, x1, y1, x2, y2, argb); }
            @Override public void text(Component t, int x, int y, int argb) { font.draw(pose, t, x, y, argb); }
            @Override public void text(String t, int x, int y, int argb) { font.draw(pose, t, x, y, argb); }
            @Override public void centeredText(Component t, int cx, int y, int argb) { font.drawShadow(pose, t, cx - font.width(t) / 2.0f, y, argb); }
            @Override public int width(Component t) { return font.width(t); }
            @Override public int width(String t) { return font.width(t); }
            @Override public String plainSubstr(String t, int maxW) { return font.plainSubstrByWidth(t, maxW); }
        };
    }

    private final class Control extends AbstractWidget {
        private final Runnable press;
        int tint = SettingsPanel.WHITE;
        boolean primary;
        Boolean checked;
        Component hoverTip;

        Control(int x, int y, int w, int h, Component text, Runnable press) {
            super(x, y, w, h, text);
            this.press = press;
        }

        @Override
        public void renderButton(PoseStack pose, int mx, int my, float tick) {
            UiCanvas c = canvas(pose);
            if (press == null) {
                SettingsPanel.paintPanel(c, title, x, y, editing, saveFailed);
                return;
            }
            boolean hot = active && (isHovered || isFocused());
            SettingsPanel.paintButton(c, x, y, width, height,
                    active, hot, primary, tint, checked, getMessage().getString());
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (active && press != null) press.run();
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (!active || press == null) return false;
            if (keyCode != GLFW.GLFW_KEY_ENTER && keyCode != GLFW.GLFW_KEY_SPACE && keyCode != GLFW.GLFW_KEY_KP_ENTER) {
                return false;
            }
            playDownSound(minecraft.getSoundManager());
            press.run();
            return true;
        }

        @Override
        public void updateNarration(NarrationElementOutput out) {
            if (press != null) defaultButtonNarrationText(out);
        }
    }
}
