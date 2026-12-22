package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A screen-space hacker grade: the world light is retinted, then scanlines, a vignette,
 * and a few glitch slices are drawn over the view. It does not change gameplay.
 */
public final class HackerShaderModule extends Module {

    private static final String[] STYLES = {"MATRIX", "AMBER", "CYAN", "GLITCH"};
    private int style = readStyle();

    public HackerShaderModule() {
        super("HACKER SHADERS", -1, Category.AMBIENCE);
    }

    public String getStyleName() {
        return STYLES[this.style];
    }

    public void cycleStyle() {
        this.style = (this.style + 1) % STYLES.length;
        saveSetting("hacker_shader_style", Integer.toString(this.style));
    }

    public void reloadStyle() {
        this.style = readStyle();
    }

    public Vector3fc tint(Vector3fc color) {
        float[] scale = switch (this.style) {
            case 1 -> new float[] {1.25F, 0.82F, 0.38F};
            case 2 -> new float[] {0.42F, 1.05F, 1.28F};
            case 3 -> new float[] {1.18F, 0.48F, 1.22F};
            default -> new float[] {0.38F, 1.28F, 0.52F};
        };
        float flicker = this.style == 3 ? 0.85F + 0.15F * (float) Math.sin(System.nanoTime() / 40_000_000.0) : 1.0F;
        float red = (color == null ? 1.0F : color.x()) * scale[0] * flicker;
        float green = (color == null ? 1.0F : color.y()) * scale[1] * flicker;
        float blue = (color == null ? 1.0F : color.z()) * scale[2] * flicker;
        return new Vector3f(clamp(red), clamp(green), clamp(blue));
    }

    public float brightnessScale() {
        return this.style == 0 ? 0.92F : 1.0F;
    }

    public void renderOverlay(GuiGraphicsExtractor graphics) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.gui.screen() != null || client.getWindow() == null) {
            return;
        }
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        int ink = this.ink();
        long time = System.currentTimeMillis();
        graphics.fill(0, 0, width, height, (0x22 << 24) | ink);
        for (int row = 0; row < height; row += 2) {
            graphics.fill(0, row, width, row + 1, row % 4 == 0 ? 0x30000000 : 0x14000000);
        }
        this.drawVignette(graphics, width, height);
        this.drawBrackets(graphics, width, height, ink);
        this.drawTears(graphics, width, height, time, ink);
        this.drawRain(graphics, client, width, height, time, ink);
        this.drawTerminal(graphics, client, height, time, ink);
    }

    private void drawVignette(GuiGraphicsExtractor graphics, int width, int height) {
        for (int band = 0; band < 18; band++) {
            int alpha = 8 + band * 4;
            int color = (Math.min(150, alpha) << 24);
            graphics.fill(band, band, width - band, band + 1, color);
            graphics.fill(band, height - band - 1, width - band, height - band, color);
            graphics.fill(band, band, band + 1, height - band, color);
            graphics.fill(width - band - 1, band, width - band, height - band, color);
        }
    }

    private void drawBrackets(GuiGraphicsExtractor graphics, int width, int height, int ink) {
        int color = 0xFF000000 | ink;
        int arm = 18;
        int inset = 8;
        graphics.fill(inset, inset, inset + arm, inset + 2, color);
        graphics.fill(inset, inset, inset + 2, inset + arm, color);
        graphics.fill(width - inset - arm, inset, width - inset, inset + 2, color);
        graphics.fill(width - inset - 2, inset, width - inset, inset + arm, color);
        graphics.fill(inset, height - inset - 2, inset + arm, height - inset, color);
        graphics.fill(inset, height - inset - arm, inset + 2, height - inset, color);
        graphics.fill(width - inset - arm, height - inset - 2, width - inset, height - inset, color);
        graphics.fill(width - inset - 2, height - inset - arm, width - inset, height - inset, color);
    }

    private void drawTears(GuiGraphicsExtractor graphics, int width, int height, long time, int ink) {
        for (int slice = 0; slice < 4; slice++) {
            int y = (int) ((time / 7 + slice * 97) % Math.max(1, height));
            int sliceHeight = 1 + (int) ((time / 50 + slice) % 4);
            int shift = (int) ((time / 30 + slice * 13) % 7) - 3;
            graphics.fill(Math.max(0, shift), y, Math.min(width, width + shift), Math.min(height, y + sliceHeight),
                (0x55 << 24) | ink);
        }
    }

    private void drawRain(GuiGraphicsExtractor graphics, Minecraft client, int width, int height, long time, int ink) {
        String glyphs = this.style == 1 ? "01#$%&" : "01<>{}#/\\";
        int columns = Math.max(6, width / 28);
        for (int column = 0; column < columns; column++) {
            if (column % 2 == 1 && column > 3 && column < columns - 4) {
                continue;
            }
            int x = 6 + column * 14;
            int length = 7 + (column % 4);
            int head = (int) ((time / 18 + column * 37) % (height + length * 12));
            for (int row = 0; row < length; row++) {
                int y = head - row * 11;
                if (y < 0 || y > height - 10) {
                    continue;
                }
                int index = (int) ((time / 140 + column * 3 + row) % glyphs.length());
                int alpha = row == 0 ? 230 : Math.max(30, 180 - row * 24);
                int color = row == 0 ? 0xFFFFFF : ink;
                graphics.text(client.font, glyphs.substring(index, index + 1), x, y,
                    (alpha << 24) | color, false);
            }
        }
    }

    private void drawTerminal(GuiGraphicsExtractor graphics, Minecraft client, int height, long time, int ink) {
        int x = 14;
        int y = height - 36;
        int boxWidth = Math.min(250, client.getWindow().getGuiScaledWidth() - 28);
        graphics.fill(x, y, x + boxWidth, y + 22, 0xD0041208);
        graphics.outline(x, y, boxWidth, 22, 0xFF000000 | ink);
        boolean cursor = (time / 450) % 2 == 0;
        String line = "root@lon:~$ apt install opsec" + (cursor ? "_" : "");
        graphics.text(client.font, line, x + 6, y + 7, 0xFF000000 | ink, false);
    }

    private int ink() {
        return switch (this.style) {
            case 1 -> 0xFFBF3A;
            case 2 -> 0x3DFFF2;
            case 3 -> 0xFF4FD8;
            default -> 0x39FF6A;
        };
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(4.0F, value));
    }

    private static int readStyle() {
        try {
            String value = getSavedSetting("hacker_shader_style");
            return value == null ? 0 : Math.max(0, Math.min(STYLES.length - 1, Integer.parseInt(value)));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }
}
