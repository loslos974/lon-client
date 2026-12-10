package com.example.examplemod.client.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Lightweight glass surfaces drawn into Minecraft's GUI render state. */
public final class LiquidGlassRenderer {

    private LiquidGlassRenderer() {
    }

    public static void drawGlassPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                      int radius, int tint) {
        if (width <= 0 || height <= 0) {
            return;
        }

        roundedFill(graphics, x + 2, y + 3, width, height, radius, 0x25030A13);
        roundedFill(graphics, x, y, width, height, radius, tint);
        roundedFill(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(1, radius - 1), 0x16FFFFFF);
        roundedFill(graphics, x + 3, y + 3, width - 6, height - 6, Math.max(1, radius - 3), 0x17172638);

        graphics.fillGradient(x + radius, y + 1, x + width - radius, y + 2,
            0x83F5FCFF, 0x117BC9E8);
        graphics.fillGradient(x + radius, y + 2, x + width - radius, y + Math.min(34, height / 3),
            0x18FFFFFF, 0x001E394D);
        graphics.horizontalLine(x + radius, x + width - radius, y + height - 2, 0x48EAF8FF);
    }

    public static void drawGlassButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                       String text, int textColor, int fillColor) {
        roundedFill(graphics, x, y + 2, width, height, 8, 0x3B02070C);
        roundedFill(graphics, x, y, width, height, 8, 0x66D6E9F4);
        roundedFill(graphics, x + 1, y + 1, width - 2, height - 2, 7, fillColor);
        graphics.fillGradient(x + 7, y + 2, x + width - 7, y + Math.max(3, height / 2),
            0x2FFFFFFF, 0x02FFFFFF);
        graphics.outline(x + 1, y + 1, width - 2, height - 2, 0x78F4FBFF);
        graphics.centeredText(net.minecraft.client.Minecraft.getInstance().font, text,
            x + width / 2, y + (height - 9) / 2, textColor);
    }

    public static void roundedFill(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                   int requestedRadius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int radius = Math.min(requestedRadius, Math.min(width / 2, height / 2));
        if (radius <= 1) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }
        for (int row = 0; row < radius; row++) {
            int inset = radius - (int) Math.floor(Math.sqrt((double) radius * radius
                - (double) (radius - row) * (radius - row)));
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
            graphics.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, color);
        }
        if (height > radius * 2) {
            graphics.fill(x, y + radius, x + width, y + height - radius, color);
        }
    }
}
