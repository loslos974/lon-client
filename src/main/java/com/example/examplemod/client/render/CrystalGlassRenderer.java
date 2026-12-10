package com.example.examplemod.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.Color;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Thick, clear glass lit from the top-left. Each rim is shaded per pixel from a depth profile
 * (bright outer edge, chromatic fringe, dark thickness line, refraction bevel, inner caustic lines), so
 * corners stay smooth and highlights follow the curve of every edge. Panels add diagonal sheen bands,
 * frost sparkles and a caustic pool along the bottom edge.
 *
 * <p>Every static shape is rasterised once into a texture keyed by its size and tint, then drawn as a
 * single textured quad. Only the travelling rim glint, twinkling stars, slider liquid and prism line are
 * drawn per frame.
 */
public final class CrystalGlassRenderer {

    private static final double LIGHT_X = -0.6;
    private static final double LIGHT_Y = -0.8;
    private static final double SHEEN_SLOPE = 0.85;
    /** Must stay above the number of distinct shapes drawn in one frame, or a texture could be freed mid-frame. */
    private static final int MAX_CACHED_TEXTURES = 256;

    private static final int PANEL = 0;
    private static final int BUTTON = 1;
    private static final int ROW = 2;
    private static final int TRACK = 3;
    private static final int KNOB = 4;
    private static final int DROPLET = 5;
    private static final int TILE = 6;
    private static final int HUD_PLATE = 7;

    private static final Map<Key, Identifier> CACHE = new LinkedHashMap<>(64, 0.75F, true);
    private static int nextTextureId;

    private CrystalGlassRenderer() {
    }

    /** Glass color for a point {@code depth} GUI pixels inside the outer edge; {@code light} is in [-1, 1]. */
    @FunctionalInterface
    private interface Profile {
        int color(double depth, double light);
    }

    /** Anything rectangles can be filled on: the live GUI or an offscreen canvas. */
    @FunctionalInterface
    private interface Surface {
        void fill(int x0, int y0, int x1, int y1, int color);
    }

    private record Key(int kind, int width, int height, int a, int b) {
    }

    public static void drawPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius,
                                 int body) {
        if (width < 6 || height < 6) {
            return;
        }
        int r = clampRadius(radius, width, height);
        blitCached(graphics, x, y, width, height, new Key(PANEL, width, height, r, body),
            canvas -> paintPanel(canvas, width, height, r, body));
        if (width >= 40 && height >= 40) {
            rimGlint(graphics::fill, x, y, width, r, 7000L, x * 31L + y * 17L);
            star(graphics::fill, x + r + 6, y + 5, 4, twinkle(seed(x, y, 1, 1), 1400.0, 150, 230));
        }
    }

    /** A thick glass button; {@code tint} is the caller's style color and sets the glass hue and strength. */
    public static void drawButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height, String text,
                                  int textColor, int tint) {
        if (width < 4 || height < 4) {
            return;
        }
        blitCached(graphics, x - 2, y - 2, width + 4, height + 4, new Key(BUTTON, width, height, tint, 0),
            canvas -> paintButton(canvas, 2, 2, width, height, tint));
        Font font = Minecraft.getInstance().font;
        int textY = y + (height - 8) / 2;
        graphics.centeredText(font, text, x + width / 2, textY + 1, 0x6A06141C);
        graphics.centeredText(font, text, x + width / 2, textY, textColor);
    }

    /** Module list row; the selected row is drawn brighter, tinted aqua and given a soft glow. */
    public static void drawRow(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean selected) {
        if (width < 4 || height < 4) {
            return;
        }
        blitCached(graphics, x - 1, y - 1, width + 2, height + 2, new Key(ROW, width, height, selected ? 1 : 0, 0),
            canvas -> paintRow(canvas, 1, 1, width, height, selected));
    }

    /** Glass tube track with a bubbling liquid fill, tick marks and a ridged glass knob. */
    public static void drawSlider(GuiGraphicsExtractor graphics, int x, int centerY, int width, float value,
                                  int accent) {
        if (width < 8) {
            return;
        }
        int trackY = centerY - 1;
        int trackHeight = 8;
        blitCached(graphics, x, trackY, width, trackHeight, new Key(TRACK, width, trackHeight, 0, 0),
            canvas -> canvas.slab(0, 0, width, trackHeight, 4, glass(0x241A2C38, 2.5, 4)));
        int filled = Math.max(6, Math.round(width * Math.max(0.0F, Math.min(1.0F, value))));
        LiquidGlassRenderer.roundedFill(graphics, x + 2, trackY + 2, filled - 3, trackHeight - 4, 2,
            (accent & 0x00FFFFFF) | 0xC0000000);
        if (filled > 6) {
            graphics.horizontalLine(x + 3, x + filled - 3, trackY + 2, 0x66FFFFFF);
            graphics.fill(x + 3, trackY + trackHeight - 3, x + filled - 2, trackY + trackHeight - 2, 0x30001018);
            graphics.fill(x + filled - 2, trackY + 2, x + filled - 1, trackY + trackHeight - 2, 0xAAFFFFFF);
            bubbles(graphics::fill, x + 3, trackY + 3, filled - 7, seed(x, centerY, width, 7));
        }
        for (int tick = 1; tick < 10; tick++) {
            int tickX = x + width * tick / 10;
            graphics.fill(tickX, trackY + 1, tickX + 1, trackY + (tick == 5 ? 4 : 3), 0x48FFFFFF);
        }
        int knobX = Math.max(x - 2, Math.min(x + width - 10, x + filled - 6));
        int knobY = centerY - 5;
        blitCached(graphics, knobX - 1, knobY - 1, 14, 18, new Key(KNOB, 14, 18, accent, 0),
            canvas -> paintKnob(canvas, 1, 1, accent));
    }

    /** A water droplet resting on the glass, with a refraction shadow and a caustic under it. */
    public static void drawDroplet(GuiGraphicsExtractor graphics, int centerX, int centerY, int radius) {
        if (radius < 2) {
            if (radius == 1) {
                graphics.fill(centerX, centerY, centerX + 1, centerY + 1, 0x70FFFFFF);
            }
            return;
        }
        blitCached(graphics, centerX - radius, centerY - radius, radius * 2, radius * 2 + 1,
            new Key(DROPLET, radius * 2, radius * 2 + 1, radius, 0), canvas -> paintDroplet(canvas, radius));
    }

    /** Condensation scattered along the frame margins of a panel, so it never covers controls. */
    public static void drawCondensation(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                        int margin) {
        if (width < margin * 4 || height < margin * 4) {
            return;
        }
        long seed = seed(x, y, width, height) ^ 0x5DEECE66DL;
        int count = Math.max(8, (width + height) / 45);
        for (int index = 0; index < count; index++) {
            long hash = mixHash(seed + index * 0x9E3779B97F4A7C15L);
            int radius = (int) ((hash >>> 40) % 4);
            int lane = margin / 2 + (int) ((hash >>> 20) % Math.max(1, margin / 3)) - margin / 6;
            double along = (hash & 0xFFFFF) / (double) 0x100000;
            int px;
            int py;
            switch ((int) ((hash >>> 56) % 3)) {
                case 0 -> {
                    px = x + lane;
                    py = y + 24 + (int) (along * (height - 48));
                }
                case 1 -> {
                    px = x + width - lane;
                    py = y + 24 + (int) (along * (height - 48));
                }
                default -> {
                    px = x + 24 + (int) (along * (width - 48));
                    py = y + height - lane;
                }
            }
            drawDroplet(graphics, px, py, Math.min(radius, Math.max(1, margin / 2 - 2)));
        }
    }

    /** A soft prismatic divider line that splits light into faint rainbow bands. */
    public static void drawPrismLine(GuiGraphicsExtractor graphics, int x0, int x1, int y) {
        int length = x1 - x0;
        if (length <= 8) {
            return;
        }
        int steps = Math.min(32, length / 4);
        double drift = (System.currentTimeMillis() % 12000L) / 12000.0;
        for (int step = 0; step < steps; step++) {
            int a0 = x0 + length * step / steps;
            int a1 = x0 + length * (step + 1) / steps;
            float hue = (float) ((step / (double) steps * 0.8 + drift) % 1.0);
            int rgb = Color.HSBtoRGB(hue, 0.42F, 1.0F) & 0x00FFFFFF;
            int alpha = (int) Math.round(150.0 * Math.sin(Math.PI * (step + 0.5) / steps));
            if (alpha > 0 && a1 > a0) {
                graphics.fill(a0, y, a1, y + 1, (alpha << 24) | rgb);
                graphics.fill(a0, y + 1, a1, y + 2, ((alpha / 4) << 24) | rgb);
            }
        }
    }

    /** A tinted glass tile for option rows and status boxes; {@code tint} is the caller's style color. */
    public static void drawTile(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int tint) {
        if (width < 6 || height < 6) {
            graphics.fill(x, y, x + width, y + height, tint);
            return;
        }
        blitCached(graphics, x, y, width, height, new Key(TILE, width, height, tint, 0),
            canvas -> paintTile(canvas, width, height, tint));
    }

    /** Darker smoked glass for in-game HUD readouts, with an accent bar on the left. */
    public static void drawHudPlate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent) {
        if (width < 6 || height < 6) {
            return;
        }
        blitCached(graphics, x, y, width, height, new Key(HUD_PLATE, width, height, accent, 0),
            canvas -> paintHudPlate(canvas, width, height, accent));
    }

    // ------------------------------------------------------------------ cached shapes

    private static void paintPanel(Canvas canvas, int width, int height, int r, int body) {
        canvas.slab(0, 0, width, height, r, glass(body, Math.min(6.0, Math.min(width, height) / 5.0), r));
        int inset = Math.max(r, 6);
        if (width > inset * 2) {
            canvas.gradient(inset, 3, width - inset, Math.max(6, Math.min(height / 2, 44)), 0x1CFFFFFF, 0x00FFFFFF);
            streak(canvas, r + 2, width / 2, 2, 0xFFFFFF, 0.75);
            streak(canvas, width / 3, width - r - 2, height - 3, 0x9FEFFF, 0.45);
        }
        if (height > inset * 2) {
            canvas.gradient(2, r, 3, height / 2, 0x88FFFFFF, 0x00FFFFFF);
            canvas.gradient(width - 3, height / 2, width - 2, height - r, 0x009FEFFF, 0x559FEFFF);
        }
        if (width < 40 || height < 40) {
            return;
        }
        int pool = Math.min(20, height / 4);
        canvas.gradient(r, height - pool, width - r, height - 3, 0x0047E6FF, 0x1C9FEFFF);
        sheen(canvas, 0, 0, width, height, r, 0.64, Math.max(10, width / 9), 0xFFFFFF, 0.055);
        sheen(canvas, 0, 0, width, height, r, 0.83, 2, 0xFFFFFF, 0.09);
        sparkles(canvas, width, height, r, Math.max(6, width * height / 2600), seed(width, height, r, body));
    }

    private static void paintButton(Canvas canvas, int x, int y, int width, int height, int tint) {
        int r = clampRadius(10, width, height);
        boolean strong = (tint >>> 24) >= 0xA0;
        if (strong) {
            canvas.slab(x - 2, y - 2, width + 4, height + 4, r + 2, halo(tint, 0.38));
        }
        int body = (mix(tint | 0xFF000000, 0xFFFFFFFF, 0.3) & 0x00FFFFFF) | ((strong ? 0x58 : 0x2A) << 24);
        canvas.slab(x, y, width, height, r, glass(body, Math.min(4.0, height / 4.0), r));
        int inset = Math.max(4, r / 2 + 1);
        if (width > inset * 2) {
            canvas.gradient(x + inset, y + 2, x + width - inset, y + Math.max(3, height / 2), 0x38FFFFFF, 0x06FFFFFF);
        }
        streak(canvas, x + r, x + width - r, y + 1, 0xFFFFFF, strong ? 0.85 : 0.5);
        streak(canvas, x + r, x + width - r, y + height - 3, 0x9FEFFF, strong ? 0.55 : 0.3);
        if (width > 18 && height > 12) {
            int spotX = x + r / 2 + 2;
            canvas.fill(spotX, y + 3, spotX + 3, y + 4, 0xB0FFFFFF);
            canvas.fill(spotX, y + 4, spotX + 1, y + 6, 0x70FFFFFF);
            if (strong) {
                sheen(canvas, x, y, width, height, r, 0.7, Math.max(3, height / 3), 0xFFFFFF, 0.08);
            }
        }
    }

    private static void paintRow(Canvas canvas, int x, int y, int width, int height, boolean selected) {
        int r = clampRadius(9, width, height);
        if (selected) {
            canvas.slab(x - 1, y - 1, width + 2, height + 2, r + 1, halo(0xFF52D6C8, 0.3));
        }
        canvas.slab(x, y, width, height, r, glass(selected ? 0x3352D6C8 : 0x10D8EEF8, 3.0, r));
        streak(canvas, x + r, x + width - r, y + 1, 0xFFFFFF, selected ? 0.7 : 0.3);
        streak(canvas, x + r, x + width - r, y + height - 2, 0x9FEFFF, selected ? 0.4 : 0.14);
        if (selected && width > 12) {
            canvas.gradient(x + 6, y + 2, x + width - 6, y + height / 2, 0x26FFFFFF, 0x00FFFFFF);
            sheen(canvas, x, y, width, height, r, 0.75, 6, 0xFFFFFF, 0.1);
            star(canvas, x + width - r - 3, y + 4, 3, 170);
        }
    }

    private static void paintKnob(Canvas canvas, int knobX, int knobY, int accent) {
        canvas.slab(knobX - 1, knobY - 1, 14, 18, 6, halo(accent, 0.35));
        canvas.slab(knobX, knobY, 12, 16, 5, glass(0x40E6F6FF, 3.0, 5));
        canvas.gradient(knobX + 3, knobY + 2, knobX + 9, knobY + 8, 0x40FFFFFF, 0x00FFFFFF);
        canvas.fill(knobX + 5, knobY + 5, knobX + 6, knobY + 11, 0x55FFFFFF);
        canvas.fill(knobX + 6, knobY + 5, knobX + 7, knobY + 11, 0x40112230);
        canvas.fill(knobX + 3, knobY + 3, knobX + 5, knobY + 4, 0xC0FFFFFF);
        canvas.fill(knobX + 4, knobY + 13, knobX + 8, knobY + 14, (accent & 0x00FFFFFF) | 0x50000000);
    }

    private static void paintDroplet(Canvas canvas, int radius) {
        canvas.slab(0, 0, radius * 2, radius * 2, radius, glass(0x0CFFFFFF, radius * 0.8, radius));
        int spot = radius - (radius + 1) / 2;
        canvas.fill(spot, spot, spot + 1, spot + 1, 0xCCFFFFFF);
        canvas.fill(radius + radius / 2 - 1, radius * 2 - 2, radius + radius / 2 + 1, radius * 2 - 1, 0x40061520);
        canvas.fill(radius - radius / 2, radius * 2, radius + radius / 2 + 1, radius * 2 + 1, 0x38BFF6FF);
    }

    private static void paintTile(Canvas canvas, int width, int height, int tint) {
        int r = clampRadius(7, width, height);
        int alpha = Math.max(0x18, Math.min(0x70, (tint >>> 24) / 2 + 0x10));
        int body = (mix(tint | 0xFF000000, 0xFFFFFFFF, 0.22) & 0x00FFFFFF) | (alpha << 24);
        canvas.slab(0, 0, width, height, r, glass(body, Math.min(3.5, height / 4.0), r));
        if (width > r * 2 + 4) {
            canvas.gradient(r, 2, width - r, Math.max(3, height / 2), 0x22FFFFFF, 0x00FFFFFF);
        }
        streak(canvas, r, width - r, 1, 0xFFFFFF, 0.45);
        streak(canvas, r, width - r, height - 2, 0x9FEFFF, 0.28);
    }

    private static void paintHudPlate(Canvas canvas, int width, int height, int accent) {
        int r = clampRadius(7, width, height);
        canvas.slab(0, 0, width, height, r, glass(0x6A0E1A24, 3.0, r));
        if (width > r * 2) {
            canvas.gradient(r, 2, width - r, height / 2, 0x22FFFFFF, 0x00FFFFFF);
            streak(canvas, r, width - r, 1, 0xFFFFFF, 0.55);
            streak(canvas, r, width - r, height - 2, accent & 0x00FFFFFF, 0.3);
        }
        canvas.slab(3, 4, 2, height - 8, 1, (depth, light) -> accent);
        canvas.fill(3, 4, 4, 4 + (height - 8) / 2, 0x66FFFFFF);
    }

    private static void blitCached(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Key key,
                                   Consumer<Canvas> painter) {
        Identifier texture = CACHE.get(key);
        if (texture == null) {
            Canvas canvas = new Canvas(width, height);
            painter.accept(canvas);
            texture = upload(canvas);
            CACHE.put(key, texture);
            if (CACHE.size() > MAX_CACHED_TEXTURES) {
                Iterator<Map.Entry<Key, Identifier>> eldest = CACHE.entrySet().iterator();
                Identifier evicted = eldest.next().getValue();
                eldest.remove();
                Minecraft.getInstance().getTextureManager().release(evicted);
            }
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, width, height, width, height);
    }

    private static Identifier upload(Canvas canvas) {
        NativeImage image = new NativeImage(NativeImage.Format.RGBA, canvas.width, canvas.height, false);
        for (int row = 0; row < canvas.height; row++) {
            for (int column = 0; column < canvas.width; column++) {
                image.setPixel(column, row, canvas.pixels[row * canvas.width + column]);
            }
        }
        Identifier id = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "crystal_glass/" + nextTextureId++);
        DynamicTexture texture = new DynamicTexture(() -> "Triple T crystal glass " + id, image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        texture.upload();
        return id;
    }

    /** An ARGB pixel buffer that composites fills with the same "over" blending the GUI uses. */
    private static final class Canvas implements Surface {
        private final int width;
        private final int height;
        private final int[] pixels;

        private Canvas(int width, int height) {
            this.width = width;
            this.height = height;
            this.pixels = new int[width * height];
        }

        @Override
        public void fill(int x0, int y0, int x1, int y1, int color) {
            if ((color >>> 24) == 0) {
                return;
            }
            int left = Math.max(0, Math.min(x0, x1));
            int right = Math.min(this.width, Math.max(x0, x1));
            int top = Math.max(0, Math.min(y0, y1));
            int bottom = Math.min(this.height, Math.max(y0, y1));
            for (int row = top; row < bottom; row++) {
                for (int column = left; column < right; column++) {
                    this.blend(column, row, color);
                }
            }
        }

        private void blend(int column, int row, int color) {
            int index = row * this.width + column;
            int base = this.pixels[index];
            this.pixels[index] = base == 0 ? color : over(base, color, 1.0);
        }

        private void gradient(int x0, int y0, int x1, int y1, int topColor, int bottomColor) {
            int rows = y1 - y0;
            for (int row = 0; row < rows; row++) {
                this.fill(x0, y0 + row, x1, y0 + row + 1, mix(topColor, bottomColor, (row + 0.5) / rows));
            }
        }

        /** A rounded rectangle shaded per pixel: per-pixel corners, four edge strips and a flat center. */
        private void slab(int x, int y, int width, int height, int radius, Profile profile) {
            int r = clampRadius(radius, width, height);
            int center = profile.color(r + 16.0, 0.0);
            for (int row = 0; row < height; row++) {
                int py = y + row;
                if (py < 0 || py >= this.height) {
                    continue;
                }
                boolean top = row < r;
                boolean bottom = row >= height - r;
                for (int column = 0; column < width; column++) {
                    int px = x + column;
                    if (px < 0 || px >= this.width) {
                        continue;
                    }
                    boolean left = column < r;
                    boolean right = column >= width - r;
                    int color;
                    if ((left || right) && (top || bottom)) {
                        double dx = left ? column + 0.5 - r : column - (width - r) + 0.5;
                        double dy = top ? row + 0.5 - r : row - (height - r) + 0.5;
                        double distance = Math.sqrt(dx * dx + dy * dy);
                        double depth = r - distance;
                        double coverage = clamp(depth + 0.5);
                        if (coverage <= 0.0) {
                            continue;
                        }
                        double light = distance > 1.0e-4 ? (dx * LIGHT_X + dy * LIGHT_Y) / distance : 0.0;
                        color = scaleAlpha(profile.color(Math.max(0.0, depth), light), coverage);
                    } else if (top) {
                        color = profile.color(row + 0.5, -LIGHT_Y);
                    } else if (bottom) {
                        color = profile.color(height - 1 - row + 0.5, LIGHT_Y);
                    } else if (left) {
                        color = profile.color(column + 0.5, -LIGHT_X);
                    } else if (right) {
                        color = profile.color(width - 1 - column + 0.5, LIGHT_X);
                    } else {
                        color = center;
                    }
                    if ((color >>> 24) != 0) {
                        this.blend(px, py, color);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ surface details

    /**
     * A diagonal light band running from the upper right to the lower left, clipped to the rounded
     * interior. {@code start} is the band center on the top row as a fraction of the width.
     */
    private static void sheen(Surface surface, int x, int y, int width, int height, int r,
                              double start, int bandWidth, int rgb, double strength) {
        int half = Math.max(1, bandWidth / 2);
        for (int row = 2; row < height - 2; row += 2) {
            int rows = Math.min(2, height - 2 - row);
            int inset = Math.max(roundedInset(r, row, height), roundedInset(r, row + rows - 1, height)) + 2;
            int left = x + inset;
            int right = x + width - inset;
            if (right <= left) {
                continue;
            }
            int center = (int) Math.round(x + width * start - row * SHEEN_SLOPE);
            double envelope = Math.sin(Math.PI * (row + 0.5) / height);
            int alpha = (int) Math.round(255.0 * strength * envelope);
            if (alpha <= 0) {
                continue;
            }
            int top = y + row;
            clippedFill(surface, center - half * 2, center - half, left, right, top, rows, (alpha / 3) << 24 | rgb);
            clippedFill(surface, center - half, center + half, left, right, top, rows, alpha << 24 | rgb);
            clippedFill(surface, center + half, center + half * 2, left, right, top, rows, (alpha / 3) << 24 | rgb);
        }
    }

    private static void clippedFill(Surface surface, int x0, int x1, int left, int right, int top, int rows,
                                    int color) {
        int a = Math.max(x0, left);
        int b = Math.min(x1, right);
        if (b > a && (color >>> 24) != 0) {
            surface.fill(a, top, b, top + rows, color);
        }
    }

    /** Frost sparkles; a few larger ones get a four-point glint. */
    private static void sparkles(Surface surface, int width, int height, int r, int count, long seed) {
        int spanX = width - r * 2;
        int spanY = height - r * 2;
        if (spanX <= 0 || spanY <= 0) {
            return;
        }
        for (int index = 0; index < count; index++) {
            long hash = mixHash(seed + index * 0x9E3779B97F4A7C15L);
            int px = r + (int) ((hash & 0xFFFF) * spanX / 0x10000);
            int py = r + (int) (((hash >>> 16) & 0xFFFF) * spanY / 0x10000);
            boolean large = ((hash >>> 48) & 7) == 0;
            int alpha = large ? 150 : 40 + (int) ((hash >>> 40) & 0x1F);
            if (large) {
                star(surface, px, py, 2, alpha);
            } else {
                int rgb = ((hash >>> 32) & 3) == 0 ? 0x9FEFFF : 0xFFFFFF;
                surface.fill(px, py, px + 1, py + 1, (alpha << 24) | rgb);
            }
        }
    }

    /** A bright highlight that travels along the top rim every {@code periodMs}. */
    private static void rimGlint(Surface surface, int x, int y, int width, int r, long periodMs, long offsetMs) {
        long now = System.currentTimeMillis() + Math.floorMod(offsetMs, periodMs);
        double travel = (now % periodMs) / (double) periodMs * 1.6 - 0.3;
        int centerX = x + (int) Math.round(width * travel);
        int length = Math.max(14, width / 6);
        int start = Math.max(x + r, centerX - length / 2);
        int end = Math.min(x + width - r, centerX + length / 2);
        streak(surface, start, end, y + 1, 0xFFFFFF, 0.9);
    }

    private static void star(Surface surface, int centerX, int centerY, int arm, int alpha) {
        if (alpha <= 0) {
            return;
        }
        surface.fill(centerX, centerY, centerX + 1, centerY + 1, (Math.min(255, alpha + 30) << 24) | 0xFFFFFF);
        for (int step = 1; step <= arm; step++) {
            int fade = alpha * (arm - step + 1) / (arm + 2);
            int color = (fade << 24) | 0xFFFFFF;
            surface.fill(centerX - step, centerY, centerX - step + 1, centerY + 1, color);
            surface.fill(centerX + step, centerY, centerX + step + 1, centerY + 1, color);
            surface.fill(centerX, centerY - step, centerX + 1, centerY - step + 1, color);
            surface.fill(centerX, centerY + step, centerX + 1, centerY + step + 1, color);
        }
    }

    /** Small rising bubbles inside a slider's liquid fill. */
    private static void bubbles(Surface surface, int x, int y, int length, long seed) {
        if (length <= 4) {
            return;
        }
        int count = Math.max(1, length / 14);
        double time = System.currentTimeMillis() / 6000.0;
        for (int index = 0; index < count; index++) {
            long hash = mixHash(seed + index * 0x9E3779B97F4A7C15L);
            double speed = 0.5 + ((hash >>> 8) & 0xFF) / 255.0;
            double phase = ((hash & 0xFFFF) / 65536.0 + time * speed) % 1.0;
            int bubbleX = x + (int) (phase * length);
            int bubbleY = y + (int) ((hash >>> 24) & 1);
            surface.fill(bubbleX, bubbleY, bubbleX + 1, bubbleY + 1, 0xA0FFFFFF);
        }
    }

    private static void streak(Surface surface, int x0, int x1, int y, int rgb, double strength) {
        int length = x1 - x0;
        if (length <= 4) {
            return;
        }
        int steps = Math.min(16, length / 2);
        for (int step = 0; step < steps; step++) {
            int a0 = x0 + length * step / steps;
            int a1 = x0 + length * (step + 1) / steps;
            int alpha = (int) Math.round(255.0 * strength * Math.sin(Math.PI * (step + 0.5) / steps));
            if (alpha > 0 && a1 > a0) {
                surface.fill(a0, y, a1, y + 1, (alpha << 24) | (rgb & 0x00FFFFFF));
            }
        }
    }

    private static int twinkle(long hash, double periodMs, int min, int max) {
        double phase = ((hash >>> 32) & 0xFFFF) / 65536.0 * Math.PI * 2.0;
        double wave = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / periodMs * Math.PI * 2.0 + phase);
        return (int) Math.round(min + (max - min) * wave * wave);
    }

    private static int roundedInset(int r, int row, int height) {
        int fromEdge = Math.min(row, height - 1 - row);
        if (fromEdge >= r) {
            return 0;
        }
        double dy = r - (fromEdge + 0.5);
        return r - (int) Math.floor(Math.sqrt(Math.max(0.0, (double) r * r - dy * dy)));
    }

    private static long seed(int x, int y, int width, int height) {
        return mixHash(((long) x << 48) ^ ((long) y << 32) ^ ((long) width << 16) ^ height);
    }

    private static long mixHash(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return (value ^ (value >>> 31)) & Long.MAX_VALUE;
    }

    // ------------------------------------------------------------------ profiles

    private static Profile glass(int body, double requestedBevel, int radius) {
        double bevel = Math.max(1.5, Math.min(requestedBevel, radius - 1.5));
        return (depth, light) -> {
            double lit = Math.max(0.0, light);
            double shadow = Math.max(0.0, -light);
            int color = body;
            double band = clamp(1.0 - (depth - 1.0) / Math.max(0.5, bevel - 1.0));
            color = over(color, 0xFFFFFFFF, band * band * (0.12 + 0.30 * lit));
            color = over(color, 0xFF8FEFFF, band * 0.24 * shadow);
            color = over(color, 0xFFFFFFFF, line(depth, bevel + 0.5, 0.8) * (0.05 + 0.32 * shadow));
            color = over(color, 0xFF9FEFFF, line(depth, bevel + 2.5, 0.6) * (0.04 + 0.12 * shadow));
            color = over(color, light >= 0.0 ? 0xFFFFC6E8 : 0xFF7FD0FF, line(depth, 2.4, 0.55) * 0.2 * Math.abs(light));
            color = over(color, 0xFF0B2230, line(depth, 1.5, 0.75) * (0.40 - 0.28 * lit));
            int edge = light >= 0.0 ? mix(0xFFBFE4F3, 0xFFFFFFFF, lit) : mix(0xFFBFE4F3, 0xFF2C5266, shadow);
            return over(color, edge, line(depth, 0.5, 0.75) * (0.6 + 0.38 * lit));
        };
    }

    /** A soft glow ring just outside a shape; transparent inside, so it never tints the shape itself. */
    private static Profile halo(int tint, double strength) {
        int rgb = mix(tint | 0xFF000000, 0xFFFFFFFF, 0.25) & 0x00FFFFFF;
        return (depth, light) -> {
            double amount = clamp(1.0 - depth / 2.6) * strength * (0.75 + 0.25 * Math.max(0.0, light));
            int alpha = (int) Math.round(255.0 * amount);
            return alpha <= 0 ? 0 : (alpha << 24) | rgb;
        };
    }

    // ------------------------------------------------------------------ color math

    private static int clampRadius(int radius, int width, int height) {
        return Math.max(1, Math.min(radius, Math.min(width, height) / 2));
    }

    private static double line(double depth, double center, double halfWidth) {
        return clamp(1.0 - Math.abs(depth - center) / halfWidth);
    }

    private static double clamp(double value) {
        return value < 0.0 ? 0.0 : value > 1.0 ? 1.0 : value;
    }

    private static int scaleAlpha(int color, double factor) {
        return ((int) Math.round((color >>> 24) * factor) << 24) | (color & 0x00FFFFFF);
    }

    private static int mix(int a, int b, double t) {
        t = clamp(t);
        int alpha = (int) Math.round((a >>> 24) + ((b >>> 24) - (a >>> 24)) * t);
        int red = (int) Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int green = (int) Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int blue = (int) Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    /** Porter-Duff "over" of a translucent layer onto a translucent base. */
    private static int over(int base, int layer, double amount) {
        double top = clamp(amount) * ((layer >>> 24) / 255.0);
        if (top <= 0.0) {
            return base;
        }
        double bottom = (base >>> 24) / 255.0;
        double alpha = top + bottom * (1.0 - top);
        if (alpha <= 0.0) {
            return 0;
        }
        double baseWeight = bottom * (1.0 - top);
        int red = (int) Math.round((((layer >> 16) & 0xFF) * top + ((base >> 16) & 0xFF) * baseWeight) / alpha);
        int green = (int) Math.round((((layer >> 8) & 0xFF) * top + ((base >> 8) & 0xFF) * baseWeight) / alpha);
        int blue = (int) Math.round(((layer & 0xFF) * top + (base & 0xFF) * baseWeight) / alpha);
        return ((int) Math.round(alpha * 255.0) << 24) | (red << 16) | (green << 8) | blue;
    }
}
