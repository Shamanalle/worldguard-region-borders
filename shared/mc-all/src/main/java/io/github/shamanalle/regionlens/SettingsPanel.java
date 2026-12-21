package io.github.shamanalle.regionlens;

import io.github.shamanalle.regionlens.compat.Txt;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Shared visual styling, key conflict resolution and state helpers for SettingsScreen across all MC versions. */
public final class SettingsPanel {
    public static final int MINT = 0xFF66F2D1;
    public static final int WHITE = 0xFFF2F7FC;
    public static final int DIM = 0xFFA8B8CA;
    public static final int WARN = 0xFFFFB766;
    public static final int W = 296;
    public static final int H = 234;
    public static final int GUIDE_ROW = 166;
    public static final int DONE_ROW = 204;
    public static final String[] ACTIONS = {"inspect", "all", "toggle", "settings"};

    private SettingsPanel() {
    }

    public static Component tr(String id, Object... args) {
        return Txt.translatable("regionlens.ui." + id, args);
    }

    public static Component findConflict(Minecraft minecraft, KeyMapping key) {
        if (key == null || key.isUnbound() || minecraft == null || minecraft.options == null) return null;
        for (KeyMapping other : minecraft.options.keyMappings) {
            if (other != key && !other.getName().startsWith("key.debug.") && other.same(key)) {
                return Txt.translatable(other.getName());
            }
        }
        return null;
    }

    public static Component keyLabel(KeyMapping key) {
        if (key == null || key.isUnbound()) return tr("none");
        Component value = key.getTranslatedKeyMessage();
        String id = key.saveString();
        if (id.matches("key[.]keyboard[.][a-z]")) {
            String latin = id.substring(id.length() - 1).toUpperCase(Locale.ROOT);
            if (!latin.equalsIgnoreCase(value.getString())) {
                value = Txt.literal(latin + " · ").append(value);
            }
        }
        return value;
    }

    public static void paintPanel(UiCanvas g, Component title, int x, int y, int editing, boolean saveFailed) {
        g.fill(x + 2, y + 3, x + W + 2, y + H + 3, 0x7704060C);
        g.fill(x, y, x + W, y + H, 0xFC101824);
        g.outline(x, y, W, H, 0xFF37485A);
        g.fill(x + 1, y + 1, x + W - 1, y + 26, 0xFF192635);
        g.fill(x + 1, y + 1, x + 3, y + 26, MINT);
        g.outline(x + 12, y + 10, 10, 10, 0xFFB19AFF);
        g.outline(x + 16, y + 6, 10, 10, MINT);
        g.fill(x + 17, y + 11, x + 21, y + 15, 0xFFFFC45B);
        Component heading = title.copy().withStyle(ChatFormatting.BOLD);
        if (g.width(heading) > W - 44) heading = title;
        g.text(heading, x + 32, y + 9, WHITE);
        Component tag = tr("client");
        if (g.width(heading) + g.width(tag) <= W - 52) {
            g.text(tag, x + W - 12 - g.width(tag), y + 9, MINT);
        }
        g.text(tr("keys"), x + 12, y + 31, DIM);
        for (int i = 0; i < ACTIONS.length; i++) {
            int row = y + 44 + 23 * i;
            g.text(tr(ACTIONS[i]), x + 12, row + 5, i == editing ? MINT : WHITE);
        }
        g.fill(x + 12, y + 137, x + W - 12, y + 138, 0xFF2C3949);
        Component hint = saveFailed ? Txt.translatable("regionlens.saveError")
                : tr(editing < 0 ? "hint" : "capture");
        g.centeredText(hint, x + W / 2, y + 190, saveFailed ? WARN : editing < 0 ? DIM : MINT);
    }

    public static void paintButton(UiCanvas g, int x, int y, int w, int h,
                                   boolean active, boolean hot, boolean primary,
                                   int tint, Boolean checked, String value) {
        int bg = primary ? (hot ? 0xFF80FFE1 : MINT) : hot ? 0xFF2D4253 : active ? 0xFF202F40 : 0xFF16212D;
        g.fill(x, y, x + w, y + h, bg);
        g.outline(x, y, w, h, hot ? MINT : primary ? 0xFF41CFAF : active ? 0xFF3B4D62 : 0xFF263444);
        int color = primary ? 0xFF0D2526 : active ? tint : 0xFF77879A;
        if (checked != null) {
            g.text(value, x + 7, y + 6, color);
            int sx = x + w - 29;
            g.fill(sx, y + 5, sx + 22, y + 14, checked ? 0xFF258675 : 0xFF506076);
            int thumb = sx + (checked ? 13 : 2);
            g.fill(thumb, y + 6, thumb + 7, y + 13, checked ? MINT : DIM);
        } else {
            if (g.width(value) > w - 6) value = g.plainSubstr(value, w - 13) + "...";
            g.text(value, x + (w - g.width(value)) / 2, y + 6, color);
        }
    }
}
