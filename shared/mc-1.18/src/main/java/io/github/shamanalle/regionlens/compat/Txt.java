package io.github.shamanalle.regionlens.compat;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

/** Text component factory for MC 1.16.5 - 1.18.2 (before Component.literal arrived in 1.19). */
public final class Txt {
    private Txt() {
    }

    public static MutableComponent literal(String text) {
        return new TextComponent(text);
    }

    public static MutableComponent translatable(String key, Object... args) {
        return new TranslatableComponent(key, args);
    }

    public static MutableComponent colored(MutableComponent component, int rgb) {
        return component.withStyle(style -> style.withColor(TextColor.fromRgb(rgb & 0xFFFFFF)));
    }
}
