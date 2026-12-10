package com.example.examplemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared graphite surfaces for the default client theme. */
public final class StudioUi {
    static final int ACCENT = 0xFF8CDBEC;
    static final int TEXT = 0xFFF0F4FA;
    static final int MUTED = 0xFFA8B6C8;
    private static final int EDGE = 0xFF344052;

    private StudioUi() {
    }

    static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean window) {
        int radius = window ? 12 : 8;
        if (window) {
            round(graphics, x - 2, y + 3, width + 4, height + 3, radius + 2, 0x42000000);
        }
        surface(graphics, x, y, width, height, radius,
            window ? 0xF0171F2B : 0xF0111721, window ? EDGE : 0xFF273241);
    }

    static void control(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                        float active, float hover, boolean selected) {
        int idle = GuiMotion.lerpArgb(0xFF1B2431, 0xFF253345, hover);
        int lit = GuiMotion.lerpArgb(0xFF203D49, 0xFF2D505D, hover);
        int body = GuiMotion.lerpArgb(idle, lit, active);
        int edge = GuiMotion.lerpArgb(0xFF2C394A, 0xFF619DAC, active * 0.72F + hover * 0.28F);
        surface(graphics, x, y, width, height, 6, body, selected ? 0xFF7194AB : edge);
    }

    public static void hud(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent) {
        hud(graphics, x, y, width, height, accent, 1.0F);
    }

    static void hud(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent, float opacity) {
        if (width <= 0 || height <= 0 || opacity <= 0.0F) {
            return;
        }
        int radius = Math.max(2, Math.min(5, height / 3));
        surface(graphics, x, y, width, height, radius,
            fade(0xE818202C, opacity), fade(0xF02E3C4F, opacity));
        if (width > 12 && height > 9) {
            graphics.fill(x + 2, y + radius, x + 3, y + height - radius, fade(accent, opacity));
        }
    }

    private static int fade(int color, float opacity) {
        return (Math.round((color >>> 24) * opacity) << 24) | (color & 0xFFFFFF);
    }

    private static void surface(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                int radius, int body, int border) {
        // Draw the edge and the interior without stacking translucent colors.
        if (width <= 0 || height <= 0) {
            return;
        }
        radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        if (width < 3 || height < 3) {
            graphics.fill(x, y, x + width, y + height, body);
            return;
        }
        for (int row = 0; row < radius; ) {
            int outer = inset(radius, row);
            int inner = row == 0 ? width / 2 : 1 + inset(radius - 1, row - 1);
            int end = row + 1;
            while (row != 0 && end < radius && inset(radius, end) == outer && 1 + inset(radius - 1, end - 1) == inner) {
                end++;
            }
            edgeBand(graphics, x, y + row, y + end, width, outer, inner, body, border, row == 0);
            edgeBand(graphics, x, y + height - end, y + height - row, width, outer, inner, body, border, row == 0);
            row = end;
        }
        if (height > radius * 2) {
            int top = y + radius;
            int bottom = y + height - radius;
            graphics.fill(x, top, x + 1, bottom, border);
            graphics.fill(x + 1, top, x + width - 1, bottom, body);
            graphics.fill(x + width - 1, top, x + width, bottom, border);
        }
    }

    private static void edgeBand(GuiGraphicsExtractor graphics, int x, int top, int bottom, int width, int outer,
                                 int inner, int body, int border, boolean cap) {
        if (cap || inner * 2 >= width) {
            graphics.fill(x + outer, top, x + width - outer, bottom, border);
            return;
        }
        if (inner > outer) {
            graphics.fill(x + outer, top, x + inner, bottom, border);
            graphics.fill(x + width - inner, top, x + width - outer, bottom, border);
        }
        graphics.fill(x + inner, top, x + width - inner, bottom, body);
    }

    public static void round(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        for (int row = 0; row < radius; ) {
            int inset = inset(radius, row);
            int end = row + 1;
            while (end < radius && inset(radius, end) == inset) {
                end++;
            }
            graphics.fill(x + inset, y + row, x + width - inset, y + end, color);
            graphics.fill(x + inset, y + height - end, x + width - inset, y + height - row, color);
            row = end;
        }
        if (height > radius * 2) {
            graphics.fill(x, y + radius, x + width, y + height - radius, color);
        }
    }

    private static int inset(int radius, int row) {
        double dy = radius - row - 0.5;
        return Math.max(0, (int) Math.round(radius - Math.sqrt(radius * radius - dy * dy)));
    }
}
