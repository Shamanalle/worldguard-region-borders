package io.github.shamanalle.regionlens;

import net.minecraft.network.chat.Component;

/** Minimal 2D canvas abstraction so the settings panel renders identically from MC 1.16.5 through 26.4.1. */
public interface UiCanvas {
    void fill(int x1, int y1, int x2, int y2, int argb);
    void text(Component text, int x, int y, int argb);
    void text(String text, int x, int y, int argb);
    void centeredText(Component text, int centerX, int y, int argb);
    int width(Component text);
    int width(String text);
    String plainSubstr(String text, int maxWidth);

    default void outline(int x, int y, int w, int h, int argb) {
        fill(x, y, x + w, y + 1, argb);
        fill(x, y + h - 1, x + w, y + h, argb);
        fill(x, y + 1, x + 1, y + h - 1, argb);
        fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
    }
}
