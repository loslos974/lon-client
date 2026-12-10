package com.example.examplemod.client.donut;

import com.example.examplemod.client.StudioUi;
import com.example.examplemod.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.Level;

/** DonutSMP atlas, built from the client's existing goliath grid. */
public final class RegionMapHud {

    private static final int CELL = 4;
    private static final int GRID = DonutGoliaths.GRID * CELL;
    private static final int PAD = 8;
    private static final int MAP_Y = 24;
    private static final int INFO_Y = MAP_Y + GRID + 10;
    private static final int[] LEGEND = {0, 1, 2, 4, 3, 5, 6};
    private static final int[] ACCENTS = {0xFF76D7B5, 0xFFB4CC7E, 0xFFF191C7, 0xFFEC9C73,
        0xFFFFCF85, 0xFF7ADBEE, 0xFF85A6F7};
    private static final int[] INKS = {0xFF266052, 0xFF4D632F, 0xFF753C65, 0xFF723F32,
        0xFF715333, 0xFF2C576C, 0xFF354D83};
    private static final int TEXT = 0xFFF0F4FA;
    private static final int MUTED = 0xFFA8B6C8;
    private static final int[] NORTH = {4, 3, 2, 2, 1, 1, 1};
    private static final String[] NUMBERS = new String[100];

    static {
        for (int i = 0; i < NUMBERS.length; i++) {
            NUMBERS[i] = Integer.toString(i + 1);
        }
    }

    private RegionMapHud() {
    }

    public static int width(Font font) {
        return PAD * 2 + GRID;
    }

    public static int height(Font font) {
        int line = font.lineHeight + 2;
        return INFO_Y + line * 2 + PAD
            + (ModuleManager.REGION_MAP.showsLegend() ? 6 + ((LEGEND.length + 1) / 2) * line : 0);
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, Minecraft client, float partialTick) {
        int width = width(font);
        var map = ModuleManager.REGION_MAP;
        var player = client.player;
        var level = client.level;
        boolean nether = level != null && Level.NETHER.equals(level.dimension());
        double projection = nether ? 8.0D : 1.0D;
        var pos = player == null ? null : player.getPosition(partialTick);
        float u = pos == null ? -1.0F : (float) ((pos.x * projection + DonutGoliaths.HALF) / DonutGoliaths.SQUARE);
        float v = pos == null ? -1.0F : (float) ((pos.z * projection + DonutGoliaths.HALF) / DonutGoliaths.SQUARE);
        boolean mapped = level != null && (nether || Level.OVERWORLD.equals(level.dimension()));
        boolean marker = mapped && u >= 0.0F && u < DonutGoliaths.GRID && v >= 0.0F && v < DonutGoliaths.GRID;
        float markerX = PAD + u * CELL;
        float markerY = MAP_Y + v * CELL;
        int here = marker ? DonutGoliaths.square((int) u, (int) v) : -1;
        int accent = here < 0 ? 0xFF8CDBEC : ACCENTS[here / 1000];

        StudioUi.hud(graphics, 0, 0, width, height(font), accent);
        graphics.text(font, "REGION ATLAS", PAD, 8, TEXT, false);
        String dimension = nether ? "NETHER ×8" : "DONUT SMP";
        graphics.text(font, dimension, width - PAD - font.width(dimension), 8, MUTED, false);
        graphics.fill(PAD, MAP_Y, PAD + GRID, MAP_Y + GRID, 0xFF111A25);
        graphics.enableScissor(PAD, MAP_Y, PAD + GRID, MAP_Y + GRID);
        for (int region = 0; region < DonutGoliaths.CELLS.length; region++) {
            int[][] cells = DonutGoliaths.CELLS[region];
            for (int[] cell : cells) {
                int left = PAD + cell[0] * CELL;
                int top = MAP_Y + cell[1] * CELL;
                int right = PAD + cell[2] * CELL;
                int bottom = MAP_Y + cell[3] * CELL;
                graphics.fill(left, top, right, bottom, INKS[region]);
                graphics.fill(left, top, right, top + 1, 0x44202B3A);
                graphics.fill(left, top + 1, left + 1, bottom, 0x44202B3A);
            }
        }
        if (here >= 0) {
            int[] cell = DonutGoliaths.CELLS[here / 1000][here % 1000];
            int x = PAD + cell[0] * CELL;
            int y = MAP_Y + cell[1] * CELL;
            int w = (cell[2] - cell[0]) * CELL;
            int h = (cell[3] - cell[1]) * CELL;
            graphics.fill(x, y, x + w, y + h, 0x35000000 | (accent & 0xFFFFFF));
            graphics.outline(x, y, w, h, accent);
        }
        if (map.showsNumbers()) {
            for (int region = 0; region < DonutGoliaths.CELLS.length; region++) {
                int[][] cells = DonutGoliaths.CELLS[region];
                for (int index = 0; index < cells.length; index++) {
                    int[] cell = cells[index];
                    float x = PAD + (cell[0] + cell[2]) * CELL * 0.5F;
                    float y = MAP_Y + (cell[1] + cell[3]) * CELL * 0.5F;
                    float dx = markerX - x;
                    float dy = markerY - y;
                    if (marker && dx * dx + dy * dy < 120.0F) {
                        continue;
                    }
                    drawNumber(graphics, font, NUMBERS[index], x, y,
                        (cell[2] - cell[0]) * CELL - 2, (cell[3] - cell[1]) * CELL - 2);
                }
            }
        }
        if (marker) {
            drawPin(graphics, markerX, markerY, player.getYRot(), accent);
        }
        graphics.disableScissor();
        graphics.outline(PAD - 1, MAP_Y - 1, GRID + 2, GRID + 2, 0xFF3B4B61);

        int line = font.lineHeight + 2;
        String region = here < 0 ? (mapped ? "Outside mapped regions" : "Overworld / Nether map")
            : "Goliath " + (here % 1000 + 1) + "  ·  " + DonutGoliaths.REGIONS[here / 1000];
        StudioUi.round(graphics, PAD, INFO_Y + 1, 6, 6, 2, accent);
        graphics.text(font, region, PAD + 11, INFO_Y, TEXT, false);
        graphics.text(font, coordinates(client), PAD, INFO_Y + line, MUTED, false);
        if (!map.showsLegend()) {
            return;
        }
        int legendY = INFO_Y + line * 2 + 6;
        graphics.fill(PAD, legendY - 4, width - PAD, legendY - 3, 0xFF344358);
        int columnWidth = (width - PAD * 2) / 2;
        for (int index = 0; index < LEGEND.length; index++) {
            int regionIndex = LEGEND[index];
            int column = index % 2;
            int row = index / 2;
            int x = PAD + column * columnWidth;
            int y = legendY + row * line;
            StudioUi.round(graphics, x, y + 1, 6, 6, 2, ACCENTS[regionIndex]);
            graphics.text(font, DonutGoliaths.REGIONS[regionIndex], x + 10, y, MUTED, false);
        }
    }

    private static void drawNumber(GuiGraphicsExtractor graphics, Font font, String text, float x, float y,
                                   int width, int height) {
        float scale = Math.min(0.82F, Math.min(width / (float) font.width(text), height / (float) font.lineHeight));
        if (scale < 0.65F) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x - font.width(text) * scale / 2.0F, y - font.lineHeight * scale / 2.0F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, 0xE2F2F6FB, true);
        graphics.pose().popMatrix();
    }

    private static void drawPin(GuiGraphicsExtractor graphics, float x, float y, float yaw, int accent) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().rotate((float) Math.toRadians(yaw + 180.0F));
        for (int row = 0; row < NORTH.length; row++) {
            int halfWidth = NORTH[NORTH.length - row - 1];
            graphics.fill(-halfWidth - 1, row - 6, halfWidth + 2, row - 4, 0xFF101722);
        }
        for (int row = 0; row < NORTH.length; row++) {
            int halfWidth = NORTH[NORTH.length - row - 1];
            graphics.fill(-halfWidth, row - 5, halfWidth + 1, row - 4, row < 5 ? TEXT : accent);
        }
        graphics.pose().popMatrix();
    }

    private static String coordinates(Minecraft client) {
        if (client.player == null) {
            return "X --  Z --";
        }
        return "X " + (int) Math.floor(client.player.getX()) + "  Z " + (int) Math.floor(client.player.getZ());
    }

    public static String regionLabel(Minecraft client) {
        DonutGoliaths.Goliath here = here(client);
        return here == null ? "Region  —" : "Region  " + (here.index() + 1) + "  ·  " + DonutGoliaths.REGIONS[here.region()];
    }

    public static DonutGoliaths.Goliath here(Minecraft client) {
        if (client.player == null || client.level == null || client.level.dimension() == Level.END) {
            return null;
        }
        double scale = client.level.dimension() == Level.NETHER ? 8.0D : 1.0D;
        return DonutGoliaths.at(client.player.getX() * scale, client.player.getZ() * scale);
    }
}
