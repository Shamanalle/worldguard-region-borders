package io.github.shamanalle.regionlens.compat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

/** Text component factory for MC 1.19+ (overridden in shared/mc-1.18 for 1.16.5-1.18.2). */
public final class Txt {
    private Txt() {
    }

    public static MutableComponent literal(String text) {
        return Component.literal(text);
    }

    public static MutableComponent translatable(String key, Object... args) {
        return Component.translatable(key, args);
    }

    public static MutableComponent colored(MutableComponent component, int rgb) {
        return component.withStyle(style -> style.withColor(TextColor.fromRgb(rgb & 0xFFFFFF)));
    }
}
