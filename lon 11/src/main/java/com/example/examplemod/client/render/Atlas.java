package com.example.examplemod.client.render;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.LoggerFactory;

/** Rasterize the vector art once. Only the GPU mask and the glyph metrics survive startup. */
public final class Atlas {
    public static final int WIDTH = 2048, HEIGHT = 1024;
    private static final int[] SIZES = {11, 15, 21, 30, 44};
    private static final String EXTRA = "°·×–—…♥→←↑↓✓•∞";
    private final Face[][] faces = new Face[2][SIZES.length];
    final EnumMap<Icon, Region> icons = new EnumMap<>(Icon.class);
    final Region solid, rounded, shadow;
    private int penX = 2, penY = 2, rowHeight;
    private BufferedImage pixels = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
    private final Graphics2D g = pixels.createGraphics();

    record Region(int x, int y, int w, int h) {}
    record Glyph(Region area, float dx, float dy, float advance) {}

    static final class Face {
        final int size;
        final float baseline;
        final Glyph[] latin = new Glyph[256];
        final Map<Character, Glyph> extra = new HashMap<>();
        Face(int size, float baseline) { this.size = size; this.baseline = baseline; }
        Glyph glyph(char c) {
            Glyph glyph = c < 256 ? latin[c] : extra.get(c);
            return glyph == null ? latin['?'] : glyph;
        }
    }

    public Atlas() {
        g.setColor(Color.WHITE);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        solid = allocate(4, 4);
        g.fillRect(solid.x, solid.y, 4, 4);
        rounded = allocate(68, 68);
        shadow = allocate(96, 96);
        for (int y = 0; y < 68; y++) for (int x = 0; x < 68; x++) {
            double dx = Math.max(0, Math.abs(x - 33.5) - 2), dy = Math.max(0, Math.abs(y - 33.5) - 2);
            mask(rounded, x, y, Math.clamp((32 - Math.hypot(dx, dy)) / 4 + .5, 0, 1));
        }
        for (int y = 0; y < 96; y++) for (int x = 0; x < 96; x++) {
            double dx = Math.max(0, Math.abs(x - 47.5) - 2), dy = Math.max(0, Math.abs(y - 47.5) - 2);
            double d = Math.max(0, Math.hypot(dx, dy) - 12);
            mask(shadow, x, y, Math.exp(-d * d / 290));
        }
        for (Icon icon : Icon.values()) {
            Region r = allocate(48, 48);
            Graphics2D child = (Graphics2D) g.create(r.x, r.y, 48, 48);
            if (!paintResource(child, icon)) {
                child.scale(2, 2);
                icon.paint(child);
            }
            child.dispose();
            icons.put(icon, r);
        }
        Font[] base = {font("medium", Font.PLAIN), font("semibold", Font.BOLD)};
        for (int i = SIZES.length - 1; i >= 0; i--) {
            for (int weight = 0; weight < 2; weight++) {
                Font font = base[weight].deriveFont((float) SIZES[i]);
                var metrics = font.getLineMetrics("Lon 11", g.getFontRenderContext());
                Face face = faces[weight][i] = new Face(SIZES[i], (metrics.getAscent() - metrics.getDescent()) * .5f);
                for (char c = 32; c < 127; c++) addGlyph(font, face, c);
                for (char c : EXTRA.toCharArray()) addGlyph(font, face, c);
                if (i <= 2) for (char c = 161; c <= 255; c++) if (face.latin[c] == null) addGlyph(font, face, c);
            }
        }
        g.dispose();
    }

    int importedIcons;
    private boolean paintResource(Graphics2D target, Icon icon) {
        String file = switch (icon) {
            case SWORD -> "combat";
            case MOVE -> "movement";
            case EYE -> "visual";
            case HUD -> "configs";
            case BOX -> "misc";
            case GEAR -> "settings";
            case STAR -> "star";
            case KEY -> "bind";
            case PERSON -> "socials";
            case SEARCH -> "search";
            case CLOSE -> "cross";
            case CHECK -> "check";
            case NETWORK -> "network";
            case TARGET_MARK -> "target";
            case AIM_MARK -> "aimbot";
            case BLOOM -> "bloom";
            default -> null;
        };
        if (file == null) return false;
        try (InputStream stream = Atlas.class.getResourceAsStream("/assets/lon/corz/" + file + ".png")) {
            if (stream == null) return false;
            var image = javax.imageio.ImageIO.read(stream);
            if (image == null || image.getWidth() > 1024 || image.getWidth() != image.getHeight()) return false;
            while (image.getWidth() > 96) {
                int size = image.getWidth() / 2;
                var half = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                var down = half.createGraphics();
                down.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                down.drawImage(image, 0, 0, size, size, null);
                down.dispose();
                image = half;
            }
            if (icon == Icon.CLOSE) {
                // The white cross sits on an opaque red disc. Use only its white strokes for tinting.
                for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++) {
                    int argb=image.getRGB(x,y);
                    int white=Math.min(argb&255,(argb>>>8)&255);
                    int coverage=Math.clamp((white-120)*2,0,255)*(argb>>>24)/255;
                    image.setRGB(x,y,(coverage<<24)|0xffffff);
                }
            }
            target.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            target.drawImage(image, 0, 0, 48, 48, null);
            target.setComposite(java.awt.AlphaComposite.SrcIn);
            target.setColor(Color.WHITE);
            target.fillRect(0, 0, 48, 48);
            importedIcons++;
            return true;
        } catch (java.io.IOException e) {
            LoggerFactory.getLogger("Lon 11").warn("Using vector fallback for {}", file, e);
            return false;
        }
    }

    private Font font(String name, int fallback) {
        try (InputStream stream = Atlas.class.getResourceAsStream("/assets/lon/fonts/geist-" + name + ".ttf")) {
            return Font.createFont(Font.TRUETYPE_FONT, stream);
        } catch (Exception e) {
            LoggerFactory.getLogger("Lon 11").warn("Using the system font for {}", name, e);
            return new Font(Font.SANS_SERIF, fallback, 16);
        }
    }

    private void mask(Region r, int x, int y, double value) {
        pixels.setRGB(r.x + x, r.y + y, ((int) Math.round(255 * value) << 24) | 0xffffff);
    }

    private void addGlyph(Font font, Face face, char c) {
        GlyphVector vector = font.createGlyphVector(g.getFontRenderContext(), new char[]{c});
        Rectangle b = vector.getPixelBounds(g.getFontRenderContext(), 0, 0);
        Region r = allocate(b.width + 2, b.height + 2);
        g.drawGlyphVector(vector, r.x + 1 - b.x, r.y + 1 - b.y);
        Glyph glyph = new Glyph(r, b.x - 1, b.y - 1, vector.getGlyphMetrics(0).getAdvance());
        if (c < 256) face.latin[c] = glyph;
        else face.extra.put(c, glyph);
    }

    private Region allocate(int w, int h) {
        if (penX + w + 2 > WIDTH) { penX = 2; penY += rowHeight + 3; rowHeight = 0; }
        if (penY + h + 2 > HEIGHT) throw new IllegalStateException("Lon UI atlas full at " + penY);
        Region region = new Region(penX, penY, w, h);
        penX += w + 3;
        rowHeight = Math.max(rowHeight, h);
        return region;
    }

    Face face(float pixels, boolean bold) {
        int i = 0;
        while (i < SIZES.length - 1 && pixels > (SIZES[i] + SIZES[i + 1]) * .5f) i++;
        return faces[bold ? 1 : 0][i];
    }

    BufferedImage takePixels() {
        BufferedImage result = pixels;
        pixels = null;
        return result;
    }
}
