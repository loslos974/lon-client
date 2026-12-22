package com.example.examplemod.client.donut;

import com.example.examplemod.client.HudLayout;
import com.example.examplemod.client.StudioUi;
import com.example.examplemod.client.module.ModuleManager;
import java.util.ArrayList;
import java.util.List;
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
    private static final String[] SHORT_NAMES = {"EU C", "EU W", "EU", "NA W", "NA E", "Asia", "OCE"};
    private static final float LABEL_SCALE = 0.75F;
    private static final float NUMBER_RANGE = 18.0F;
    private static final int[] ARROW_ROWS = {0, 1, 1, 2, 2, 3};
    private static final String[] NUMBERS = new String[100];
    private static final Edge[] CELL_EDGES = buildEdges(false);
    private static final Edge[] REGION_EDGES = buildEdges(true);
    private static final LabelArea[] LABEL_AREAS = new LabelArea[DonutGoliaths.REGIONS.length];

    static {
        for (int i = 0; i < NUMBERS.length; i++) {
            NUMBERS[i] = Integer.toString(i + 1);
        }
        for (int region = 0; region < LABEL_AREAS.length; region++) {
            LABEL_AREAS[region] = findLabelArea(region);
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
        double u = pos == null ? -1.0D : (pos.x * projection + DonutGoliaths.HALF) / DonutGoliaths.SQUARE;
        double v = pos == null ? -1.0D : (pos.z * projection + DonutGoliaths.HALF) / DonutGoliaths.SQUARE;
        boolean mapped = level != null && (nether || Level.OVERWORLD.equals(level.dimension()));
        boolean marker = mapped && u >= 0 && u < DonutGoliaths.GRID && v >= 0 && v < DonutGoliaths.GRID;
        float markerX = PAD + (float) (u * CELL);
        float markerY = MAP_Y + (float) (v * CELL);
        int here = marker ? DonutGoliaths.square((int) u, (int) v) : -1;
        int activeRegion = regionOf(here);
        int accent = activeRegion < 0 ? 0xFF8CDBEC : ACCENTS[activeRegion];

        HudLayout.plate(graphics, 0, 0, width, height(font), accent);
        graphics.text(font, "REGION ATLAS", PAD, HudLayout.TITLE_Y + 4, HudLayout.textColor(), false);
        String dimension = nether ? "NETHER ×8" : "DONUT SMP";
        graphics.text(font, dimension, width - PAD - font.width(dimension), HudLayout.TITLE_Y + 4, HudLayout.mutedColor(), false);
        graphics.fill(PAD, MAP_Y, PAD + GRID, MAP_Y + GRID, 0xFF111A25);
        graphics.enableScissor(PAD, MAP_Y, PAD + GRID, MAP_Y + GRID);
        drawRegions(graphics, activeRegion);
        if (here >= 0) {
            int[] cell = DonutGoliaths.CELLS[activeRegion][here % 1000];
            int x = PAD + cell[0] * CELL;
            int y = MAP_Y + cell[1] * CELL;
            int w = (cell[2] - cell[0]) * CELL;
            int h = (cell[3] - cell[1]) * CELL;
            graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, tint(accent, 0x58));
            graphics.outline(x, y, w, h, accent);
        }
        drawLabels(graphics, font, here, map.showsNumbers(), marker, markerX, markerY);
        if (marker) {
            drawPin(graphics, markerX, markerY, player.getYRot(partialTick), accent);
        }
        graphics.disableScissor();
        graphics.outline(PAD - 1, MAP_Y - 1, GRID + 2, GRID + 2, 0xFF3B4B61);

        drawLocation(graphics, font, client, width, here, mapped, accent);
        if (map.showsLegend()) {
            drawLegend(graphics, font, width, activeRegion);
        }
    }

    private static void drawRegions(GuiGraphicsExtractor graphics, int activeRegion) {
        for (int region = 0; region < DonutGoliaths.CELLS.length; region++) {
            for (int[] cell : DonutGoliaths.CELLS[region]) {
                int left = PAD + cell[0] * CELL;
                int top = MAP_Y + cell[1] * CELL;
                int right = PAD + cell[2] * CELL;
                int bottom = MAP_Y + cell[3] * CELL;
                graphics.fill(left, top, right, bottom, INKS[region]);
                if (region == activeRegion) {
                    graphics.fill(left, top, right, bottom, tint(ACCENTS[region], 0x32));
                }
            }
        }
        graphics.fillGradient(PAD, MAP_Y, PAD + GRID, MAP_Y + GRID, 0x12FFFFFF, 0x39071322);
        for (Edge edge : CELL_EDGES) {
            edge.draw(graphics, 0, edge.sides.before == activeRegion ? 0x58091320 : 0x38091320);
        }
        for (Edge edge : REGION_EDGES) {
            int before = edge.sides.before;
            int after = edge.sides.after;
            if (before >= 0) {
                edge.draw(graphics, -1, tint(ACCENTS[before], before == activeRegion ? 0xDA : 0x70));
            }
            if (after >= 0) {
                edge.draw(graphics, 0, tint(ACCENTS[after], after == activeRegion ? 0xDA : 0x70));
            }
        }
    }

    private static void drawLocation(GuiGraphicsExtractor graphics, Font font, Minecraft client, int width,
                                     int here, boolean mapped, int accent) {
        StudioUi.round(graphics, PAD, INFO_Y + 1, 6, 6, 2, accent);
        if (here >= 0) {
            int region = regionOf(here);
            graphics.text(font, DonutGoliaths.REGIONS[region], PAD + 11, INFO_Y, HudLayout.textColor(), false);
            String goliath = "Goliath " + NUMBERS[here % 1000];
            int badgeWidth = font.width(goliath) + 10;
            int badgeX = width - PAD - badgeWidth;
            StudioUi.round(graphics, badgeX, INFO_Y - 2, badgeWidth, font.lineHeight + 3, 3, tint(accent, 0x32));
            graphics.text(font, goliath, badgeX + 5, INFO_Y, accent, false);
        } else {
            graphics.text(font, mapped ? "Outside mapped regions" : "Overworld / Nether map",
                PAD + 11, INFO_Y, HudLayout.textColor(), false);
        }
        graphics.text(font, coordinates(client), PAD, INFO_Y + font.lineHeight + 2, HudLayout.mutedColor(), false);
    }

    private static void drawLegend(GuiGraphicsExtractor graphics, Font font, int width, int activeRegion) {
        int line = font.lineHeight + 2;
        int legendY = INFO_Y + line * 2 + 6;
        graphics.fill(PAD, legendY - 4, width - PAD, legendY - 3, 0xFF344358);
        int columnWidth = (width - PAD * 2) / 2;
        for (int index = 0; index < LEGEND.length; index++) {
            int regionIndex = LEGEND[index];
            int column = index % 2;
            int row = index / 2;
            int x = PAD + column * columnWidth;
            int y = legendY + row * line;
            if (regionIndex == activeRegion) {
                StudioUi.round(graphics, x - 2, y - 1, columnWidth - 2, line, 2, tint(ACCENTS[regionIndex], 0x2C));
            }
            StudioUi.round(graphics, x, y + 1, 6, 6, 2, ACCENTS[regionIndex]);
            graphics.text(font, DonutGoliaths.REGIONS[regionIndex], x + 10, y,
                regionIndex == activeRegion ? HudLayout.textColor() : HudLayout.mutedColor(), false);
        }
    }

    private static void drawLabels(GuiGraphicsExtractor graphics, Font font, int here, boolean numbers,
                                   boolean marker, float markerX, float markerY) {
        int activeRegion = regionOf(here);
        int badgeHeight = (int) Math.ceil(font.lineHeight * LABEL_SCALE) + 4;
        for (int region = 0; region < LABEL_AREAS.length; region++) {
            LabelArea area = LABEL_AREAS[region];
            String title = DonutGoliaths.REGIONS[region];
            int badgeWidth = (int) Math.ceil(font.width(title) * LABEL_SCALE) + 6;
            if (badgeWidth > area.width - 2) {
                title = SHORT_NAMES[region];
                badgeWidth = (int) Math.ceil(font.width(title) * LABEL_SCALE) + 6;
            }
            int x = area.x - badgeWidth / 2;
            int y = area.y - badgeHeight / 2;
            boolean fits = badgeWidth <= area.width - 2 && badgeHeight <= area.height - 2;
            float opacity = marker ? clearOfPin(markerX, markerY, x, y, x + badgeWidth, y + badgeHeight) : 1.0F;
            boolean showBadge = fits && opacity >= 0.04F;
            if (numbers && region == activeRegion) {
                drawNearbyNumbers(graphics, font, region, here % 1000, markerX, markerY,
                    x, y, badgeWidth, badgeHeight, showBadge ? opacity : 0.0F);
            }
            if (showBadge) {
                boolean active = region == activeRegion;
                StudioUi.round(graphics, x, y, badgeWidth, badgeHeight, 3, tint(0x101822, (int) (0xDA * opacity)));
                drawScaledText(graphics, font, title, area.x, area.y, LABEL_SCALE,
                    tint(active ? HudLayout.textColor() : ACCENTS[region], (int) ((active ? 0xFF : 0xE8) * opacity)));
            }
        }
    }

    private static void drawNearbyNumbers(GuiGraphicsExtractor graphics, Font font, int region, int current,
                                          float markerX, float markerY, int x, int y, int width, int height,
                                          float badgeOpacity) {
        int[][] cells = DonutGoliaths.CELLS[region];
        for (int index = 0; index < cells.length; index++) {
            if (index == current) {
                continue; // The current Goliath is always identified in the location badge.
            }
            int[] cell = cells[index];
            float centerX = PAD + (cell[0] + cell[2]) * CELL * 0.5F;
            float centerY = MAP_Y + (cell[1] + cell[3]) * CELL * 0.5F;
            float dx = markerX - centerX;
            float dy = markerY - centerY;
            if (dx * dx + dy * dy >= NUMBER_RANGE * NUMBER_RANGE) {
                continue;
            }
            String text = NUMBERS[index];
            int textWidth = font.width(text);
            float scale = Math.min(0.72F, Math.min(((cell[2] - cell[0]) * CELL - 2) / (float) textWidth,
                ((cell[3] - cell[1]) * CELL - 2) / (float) font.lineHeight));
            if (scale < 0.62F) {
                continue;
            }
            float halfW = textWidth * scale / 2.0F;
            float halfH = font.lineHeight * scale / 2.0F;
            boolean overlapsBadge = centerX + halfW + 1 > x && centerX - halfW - 1 < x + width
                && centerY + halfH + 1 > y && centerY - halfH - 1 < y + height;
            float labelFade = overlapsBadge ? 1.0F - badgeOpacity : 1.0F;
            float pinFade = clearOfPin(markerX, markerY, centerX - halfW, centerY - halfH,
                centerX + halfW, centerY + halfH);
            float rangeFade = Math.min(1.0F, (NUMBER_RANGE - (float) Math.sqrt(dx * dx + dy * dy)) / 5.0F);
            int alpha = (int) (0xBB * Math.min(pinFade, rangeFade) * labelFade);
            if (alpha >= 8) {
                drawScaledText(graphics, font, text, centerX, centerY, scale, tint(HudLayout.textColor(), alpha));
            }
        }
    }

    private static float clearOfPin(float pinX, float pinY, float left, float top, float right, float bottom) {
        float dx = Math.max(0.0F, Math.max(left - pinX, pinX - right));
        float dy = Math.max(0.0F, Math.max(top - pinY, pinY - bottom));
        return Math.clamp(((float) Math.sqrt(dx * dx + dy * dy) - 7.0F) / 4.0F, 0.0F, 1.0F);
    }

    private static void drawScaledText(GuiGraphicsExtractor graphics, Font font, String text, float x, float y,
                                       float scale, int color) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x - font.width(text) * scale / 2.0F, y - font.lineHeight * scale / 2.0F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    private static void drawPin(GuiGraphicsExtractor graphics, float x, float y, float yaw, int accent) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        StudioUi.round(graphics, -6, -6, 12, 12, 6, tint(accent, 0x70));
        StudioUi.round(graphics, -5, -5, 10, 10, 5, 0xE9111A25);
        graphics.pose().rotate((float) Math.toRadians(yaw + 180.0F));
        graphics.pose().translate(-0.5F, 0.0F);
        for (int row = 0; row < ARROW_ROWS.length; row++) {
            int halfWidth = ARROW_ROWS[row];
            graphics.fill(-halfWidth, row - 4, halfWidth + 1, row - 3, row < 4 ? HudLayout.textColor() : accent);
        }
        graphics.fill(-3, 2, -1, 3, accent);
        graphics.fill(2, 2, 4, 3, accent);
        graphics.pose().popMatrix();
    }

    private static int tint(int color, int alpha) {
        return alpha << 24 | (color & 0xFFFFFF);
    }

    private static int regionOf(int square) {
        return square < 0 ? -1 : square / 1000;
    }

    private static Edge[] buildEdges(boolean regional) {
        List<Edge> result = new ArrayList<>();
        int size = DonutGoliaths.GRID;
        for (int axis = 0; axis < 2; axis++) {
            boolean vertical = axis == 0;
            for (int line = 1; line < size; line++) {
                for (int start = 0; start < size; ) {
                    Sides sides = edgeAt(vertical, line, start, regional);
                    int end = start + 1;
                    if (sides != null) {
                        while (end < size && sides.equals(edgeAt(vertical, line, end, regional))) {
                            end++;
                        }
                        result.add(new Edge(vertical, PAD + (vertical ? line : start) * CELL,
                            MAP_Y + (vertical ? start : line) * CELL, (end - start) * CELL, sides));
                    }
                    start = end;
                }
            }
        }
        return result.toArray(Edge[]::new);
    }

    private static Sides edgeAt(boolean vertical, int line, int offset, boolean regional) {
        int before = vertical ? DonutGoliaths.square(line - 1, offset) : DonutGoliaths.square(offset, line - 1);
        int after = vertical ? DonutGoliaths.square(line, offset) : DonutGoliaths.square(offset, line);
        int beforeRegion = regionOf(before);
        int afterRegion = regionOf(after);
        return before != after && (beforeRegion != afterRegion) == regional ? new Sides(beforeRegion, afterRegion) : null;
    }

    // Find a contiguous rectangle inside each region; fragmented regions can rely on the legend and location badge.
    private static LabelArea findLabelArea(int region) {
        LabelArea best = new LabelArea(0, 0, 0, 0);
        int size = DonutGoliaths.GRID;
        for (int top = 0; top < size; top++) {
            // Intersect the occupied columns across each consecutive span of rows.
            long columns = (1L << size) - 1;
            for (int bottom = top; bottom < size && columns != 0; bottom++) {
                for (int u = 0; u < size; u++) {
                    if (regionOf(DonutGoliaths.square(u, bottom)) != region) {
                        columns &= ~(1L << u);
                    }
                }
                int height = (bottom - top + 1) * CELL;
                for (int left = 0; left < size; ) {
                    int right = left;
                    while (right < size && (columns & (1L << right)) != 0) {
                        right++;
                    }
                    int width = (right - left) * CELL;
                    if (width * height > best.width * best.height
                        || (width * height == best.width * best.height && width > best.width)) {
                        best = new LabelArea(PAD + left * CELL + width / 2, MAP_Y + top * CELL + height / 2, width, height);
                    }
                    left = right + 1;
                }
            }
        }
        return best;
    }

    private record LabelArea(int x, int y, int width, int height) {
    }

    private record Sides(int before, int after) {
    }

    private record Edge(boolean vertical, int x, int y, int length, Sides sides) {
        private void draw(GuiGraphicsExtractor graphics, int offset, int color) {
            if (vertical) {
                graphics.fill(x + offset, y, x + offset + 1, y + length, color);
            } else {
                graphics.fill(x, y + offset, x + length, y + offset + 1, color);
            }
        }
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
