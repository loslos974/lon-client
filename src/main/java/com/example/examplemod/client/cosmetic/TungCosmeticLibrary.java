package com.example.examplemod.client.cosmetic;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Built-in Tung Tung Tung Sahur capes and shields. Every design is painted procedurally in
 * "model pixel" units (10x16 for the cape front, 12x22 for the shield face) and rasterised at
 * {@link #SCALE} texels per unit, so no image assets are required.
 */
public final class TungCosmeticLibrary {

    /** Texels per model pixel: capes become 256x128 and shields 256x256. */
    public static final int SCALE = 4;
    public static final int CAPE_WIDTH = 64 * SCALE;
    public static final int CAPE_HEIGHT = 32 * SCALE;
    public static final int SHIELD_SIZE = 64 * SCALE;
    public static final int CAPE_FACE_WIDTH = 10;
    public static final int CAPE_FACE_HEIGHT = 16;
    public static final int SHIELD_FACE_WIDTH = 12;
    public static final int SHIELD_FACE_HEIGHT = 22;

    private static final int INK = 0xFF24160C;
    private static final int EYE_WHITE = 0xFFF7F2E6;
    private static final int PUPIL = 0xFF110B07;
    private static final int IRON = 0xFF6A7077;
    private static final int IRON_LIGHT = 0xFFA3AAB1;
    private static final int IRON_DARK = 0xFF41464C;
    private static final int HANDLE = 0xFF4A3220;
    private static final int[] BLINK_DELAYS = {2600, 70, 120, 70};
    private static final double[] BLINK_CLOSURE = {0.0, 0.55, 1.0, 0.55};
    private static final double[][] RIVETS = {
        {0.4, 0.4}, {SHIELD_FACE_WIDTH - 0.4, 0.4}, {0.4, SHIELD_FACE_HEIGHT - 0.4},
        {SHIELD_FACE_WIDTH - 0.4, SHIELD_FACE_HEIGHT - 0.4}, {SHIELD_FACE_WIDTH / 2.0, 0.4},
        {SHIELD_FACE_WIDTH / 2.0, SHIELD_FACE_HEIGHT - 0.4}, {0.4, SHIELD_FACE_HEIGHT / 2.0},
        {SHIELD_FACE_WIDTH - 0.4, SHIELD_FACE_HEIGHT / 2.0}
    };

    public static final List<Design> CAPES = List.of(
        new Design("CLASSIC TUNG", new int[]{100}, TungCosmeticLibrary::classicTungCape, 0xFF5B3A1E, 0xFF3D2614),
        new Design("MIDNIGHT SAHUR", repeat(6, 260), TungCosmeticLibrary::midnightSahurCape, 0xFF14123A, 0xFF0B0A24),
        new Design("BATTER UP", new int[]{100}, TungCosmeticLibrary::batterUpCape, 0xFF4A1014, 0xFF2E0A0D),
        new Design("TUNG TUNG TUNG", new int[]{300, 300, 300, 600}, TungCosmeticLibrary::tungTungTungCape,
            0xFF6E1A17, 0xFF4A1210),
        new Design("DAWN PATROL", new int[]{100}, TungCosmeticLibrary::dawnPatrolCape, 0xFF3A1F3F, 0xFF22122A),
        new Design("KENTONGAN", repeat(4, 150), TungCosmeticLibrary::kentonganCape, 0xFF3D2814, 0xFF0A1E22),
        new Design("LANTERN NIGHT", repeat(4, 200), TungCosmeticLibrary::lanternNightCape, 0xFF1B2450, 0xFF0D1330),
        new Design("BARK CAMO", new int[]{100}, TungCosmeticLibrary::barkCamoCape, 0xFF2A1C10, 0xFF1F160C),
        new Design("GOLDEN LOG", repeat(4, 220), TungCosmeticLibrary::goldenLogCape, 0xFFB07A18, 0xFF7A520E),
        new Design("NIGHT WATCHER", BLINK_DELAYS, TungCosmeticLibrary::nightWatcherCape, 0xFF1A120B, 0xFF0D0906),
        new Design("LON CORE", new int[]{100}, TungCosmeticLibrary::lonCoreCape, 0xFF0A1C33, 0xFF061018),
        new Design("LON ORBIT", new int[]{100}, TungCosmeticLibrary::lonOrbitCape, 0xFF0A1C33, 0xFF061018),
        new Design("LON ATOM", repeat(8, 140), TungCosmeticLibrary::lonAtomCape, 0xFF0A1C33, 0xFF061018),
        new Design("STAR NAVY", new int[]{100}, TungCosmeticLibrary::lonStarCape, 0xFF0A1C33, 0xFF061018),
        new Design("HORIZON", new int[]{100}, TungCosmeticLibrary::lonHorizonCape, 0xFF0A1C33, 0xFF061018),
        new Design("LON MARK", new int[]{100}, TungCosmeticLibrary::lonMarkCape, 0xFF0A1C33, 0xFF061018),
        new Design("PULSE", repeat(6, 160), TungCosmeticLibrary::lonPulseCape, 0xFF0A1C33, 0xFF061018),
        new Design("TWIN CORES", new int[]{100}, TungCosmeticLibrary::lonTwinCape, 0xFF0A1C33, 0xFF061018),
        new Design("LATTICE", new int[]{100}, TungCosmeticLibrary::lonLatticeCape, 0xFF0A1C33, 0xFF061018),
        new Design("ECLIPSE", new int[]{100}, TungCosmeticLibrary::lonEclipseCape, 0xFF0A1C33, 0xFF061018)
    );

    public static final List<Design> SHIELDS = List.of(
        new Design("LOG FACE", new int[]{100}, TungCosmeticLibrary::logFaceShield, IRON, IRON),
        new Design("CRESCENT GUARD", repeat(6, 260), TungCosmeticLibrary::crescentGuardShield, IRON, IRON),
        new Design("CROSSED BATS", new int[]{100}, TungCosmeticLibrary::crossedBatsShield, IRON, IRON),
        new Design("DRUM BEAT", repeat(4, 160), TungCosmeticLibrary::drumBeatShield, IRON, IRON),
        new Design("SAHUR SUNRISE", new int[]{100}, TungCosmeticLibrary::sahurSunriseShield, IRON, IRON),
        new Design("BAMBOO KENTONGAN", new int[]{100}, TungCosmeticLibrary::bambooShield, IRON, IRON),
        new Design("LANTERN WARD", repeat(4, 200), TungCosmeticLibrary::lanternWardShield, IRON, IRON),
        new Design("TUNG SIGIL", new int[]{100}, TungCosmeticLibrary::tungSigilShield, IRON, IRON),
        new Design("GOLDEN TUNG", repeat(4, 220), TungCosmeticLibrary::goldenTungShield, IRON, IRON),
        new Design("NIGHT WATCH", BLINK_DELAYS, TungCosmeticLibrary::nightWatchShield, IRON, IRON),
        new Design("NUCLEUS", new int[]{100}, TungCosmeticLibrary::lonNucleusShield, 0xFF16324A, 0xFF16324A),
        new Design("ORBIT GUARD", new int[]{100}, TungCosmeticLibrary::lonOrbitShield, 0xFF16324A, 0xFF16324A),
        new Design("ATOM SIGIL", repeat(8, 140), TungCosmeticLibrary::lonAtomShield, 0xFF16324A, 0xFF16324A),
        new Design("RING WARD", new int[]{100}, TungCosmeticLibrary::lonRingShield, 0xFF16324A, 0xFF16324A),
        new Design("LON CHEVRON", new int[]{100}, TungCosmeticLibrary::lonChevronShield, 0xFF16324A, 0xFF16324A),
        new Design("PULSE PLATE", repeat(6, 160), TungCosmeticLibrary::lonPulseShield, 0xFF16324A, 0xFF16324A),
        new Design("STAR PLATE", new int[]{100}, TungCosmeticLibrary::lonStarShield, 0xFF16324A, 0xFF16324A),
        new Design("ECLIPSE WARD", new int[]{100}, TungCosmeticLibrary::lonEclipseShield, 0xFF16324A, 0xFF16324A),
        new Design("DOUBLE ORBIT", new int[]{100}, TungCosmeticLibrary::lonDoubleShield, 0xFF16324A, 0xFF16324A),
        new Design("CORE LATTICE", new int[]{100}, TungCosmeticLibrary::lonLatticeShield, 0xFF16324A, 0xFF16324A)
    );

    private static final Map<String, int[]> PREVIEWS = new HashMap<>();

    private TungCosmeticLibrary() {
    }

    /** One cosmetic: a painter for its visible face, per-frame delays and the colors for its other faces. */
    public record Design(String name, int[] delays, Painter painter, int trim, int lining) {
        public int frames() {
            return this.delays.length;
        }
    }

    @FunctionalInterface
    public interface Painter {
        /** Returns an opaque ARGB color for the face point (x, y), measured in model pixels. */
        int paint(Pen pen, double x, double y);
    }

    /** Rasterisation context: resolution for anti-aliasing and the animation frame being painted. */
    public static final class Pen {
        private final double pixelsPerUnit;
        private final int frame;
        private final int frames;

        Pen(double pixelsPerUnit, int frame, int frames) {
            this.pixelsPerUnit = pixelsPerUnit;
            this.frame = frame;
            this.frames = frames;
        }

        /** Coverage of a signed distance (negative inside), anti-aliased over one output pixel. */
        double cover(double distance) {
            return clamp(0.5 - distance * this.pixelsPerUnit, 0.0, 1.0);
        }

        double phase() {
            return this.frames <= 1 ? 0.0 : (double) this.frame / this.frames;
        }

        int frame() {
            return this.frame;
        }
    }

    // ------------------------------------------------------------------ texture assembly

    /** Builds every animation frame of a 64x32-layout cape texture. */
    public static int[][] buildCape(Design design) {
        int[][] frames = new int[design.frames()][];
        for (int frame = 0; frame < frames.length; frame++) {
            int[] pixels = new int[CAPE_WIDTH * CAPE_HEIGHT];
            Arrays.fill(pixels, design.lining());
            fillUnits(pixels, CAPE_WIDTH, 0, 1, 1, 17, design.trim());
            fillUnits(pixels, CAPE_WIDTH, 11, 1, 12, 17, design.trim());
            fillUnits(pixels, CAPE_WIDTH, 1, 0, 21, 1, design.trim());
            paintLining(pixels, CAPE_WIDTH, 12, 1, CAPE_FACE_WIDTH, CAPE_FACE_HEIGHT, design.lining());
            paintFace(pixels, CAPE_WIDTH, 1, 1, CAPE_FACE_WIDTH, CAPE_FACE_HEIGHT, design.painter(),
                new Pen(SCALE, frame, frames.length), false);
            frames[frame] = pixels;
        }
        return frames;
    }

    /** Builds every animation frame of a 64x64-layout shield texture (plate and handle). */
    public static int[][] buildShield(Design design) {
        int[][] frames = new int[design.frames()][];
        for (int frame = 0; frame < frames.length; frame++) {
            int[] pixels = new int[SHIELD_SIZE * SHIELD_SIZE];
            Arrays.fill(pixels, IRON);
            paintPlanks(pixels, SHIELD_SIZE, 14, 1, SHIELD_FACE_WIDTH, SHIELD_FACE_HEIGHT);
            fillUnits(pixels, SHIELD_SIZE, 26, 0, 42, 12, HANDLE);
            paintFace(pixels, SHIELD_SIZE, 1, 1, SHIELD_FACE_WIDTH, SHIELD_FACE_HEIGHT, design.painter(),
                new Pen(SCALE, frame, frames.length), true);
            frames[frame] = pixels;
        }
        return frames;
    }

    /** First-frame preview of the visible face, rasterised at the given GUI pixels per model pixel. */
    public static synchronized int[] preview(boolean shield, int index, int pixelsPerUnit) {
        String key = (shield ? "shield:" : "cape:") + index + "@" + pixelsPerUnit;
        return PREVIEWS.computeIfAbsent(key, ignored -> {
            Design design = (shield ? SHIELDS : CAPES).get(index);
            int unitWidth = shield ? SHIELD_FACE_WIDTH : CAPE_FACE_WIDTH;
            int unitHeight = shield ? SHIELD_FACE_HEIGHT : CAPE_FACE_HEIGHT;
            int width = unitWidth * pixelsPerUnit;
            int height = unitHeight * pixelsPerUnit;
            int[] pixels = new int[width * height];
            Pen pen = new Pen(pixelsPerUnit, 0, design.frames());
            for (int py = 0; py < height; py++) {
                double y = (py + 0.5) / pixelsPerUnit;
                for (int px = 0; px < width; px++) {
                    double x = (px + 0.5) / pixelsPerUnit;
                    int color = design.painter().paint(pen, x, y);
                    if (shield) {
                        color = shieldRim(pen, x, y, unitWidth, unitHeight, color);
                    }
                    pixels[py * width + px] = color | 0xFF000000;
                }
            }
            return pixels;
        });
    }

    private static void paintFace(int[] pixels, int stride, int unitX, int unitY, int unitWidth, int unitHeight,
                                  Painter painter, Pen pen, boolean shieldRim) {
        int originX = unitX * SCALE;
        int originY = unitY * SCALE;
        for (int ty = 0; ty < unitHeight * SCALE; ty++) {
            double y = (ty + 0.5) / SCALE;
            for (int tx = 0; tx < unitWidth * SCALE; tx++) {
                double x = (tx + 0.5) / SCALE;
                int color = painter.paint(pen, x, y);
                if (shieldRim) {
                    color = shieldRim(pen, x, y, unitWidth, unitHeight, color);
                }
                pixels[(originY + ty) * stride + originX + tx] = color | 0xFF000000;
            }
        }
    }

    private static void fillUnits(int[] pixels, int stride, int x0, int y0, int x1, int y1, int color) {
        for (int y = y0 * SCALE; y < y1 * SCALE; y++) {
            Arrays.fill(pixels, y * stride + x0 * SCALE, y * stride + x1 * SCALE, color);
        }
    }

    private static void paintLining(int[] pixels, int stride, int unitX, int unitY, int unitWidth, int unitHeight,
                                    int lining) {
        int height = unitHeight * SCALE;
        for (int ty = 0; ty < height; ty++) {
            int row = mix(lining, shade(lining, 0.72), ty / (double) height);
            for (int tx = 0; tx < unitWidth * SCALE; tx++) {
                int color = shade(row, 0.94 + 0.1 * hash(tx / 2, ty / 2, 5));
                pixels[(unitY * SCALE + ty) * stride + unitX * SCALE + tx] = color | 0xFF000000;
            }
        }
    }

    private static void paintPlanks(int[] pixels, int stride, int unitX, int unitY, int unitWidth, int unitHeight) {
        for (int ty = 0; ty < unitHeight * SCALE; ty++) {
            double y = (ty + 0.5) / SCALE;
            for (int tx = 0; tx < unitWidth * SCALE; tx++) {
                double x = (tx + 0.5) / SCALE;
                int plank = (int) (x / 3.0);
                int base = mix(0xFF8C6239, 0xFF6E4A28, hash(plank, 0, 41));
                int color = wood(x * 1.4 + plank * 7.0, y, 43, shade(base, 1.12), shade(base, 0.78));
                if (x % 3.0 < 0.22) {
                    color = 0xFF3B2715;
                }
                if (Math.abs(y - 4.0) < 0.45 || Math.abs(y - 18.0) < 0.45) {
                    color = IRON_DARK;
                }
                pixels[(unitY * SCALE + ty) * stride + unitX * SCALE + tx] = color | 0xFF000000;
            }
        }
    }

    /** Iron rim, inner shadow and rivets around the shield face. */
    private static int shieldRim(Pen pen, double x, double y, double width, double height, int color) {
        double left = x;
        double top = y;
        double right = width - x;
        double bottom = height - y;
        double edge = Math.min(Math.min(left, right), Math.min(top, bottom));
        double rim = 0.8;
        if (edge < rim + 0.35) {
            color = over(color, 0xFF000000, clamp((rim + 0.35 - edge) / 0.35, 0.0, 1.0) * 0.35);
        }
        if (edge < rim) {
            boolean lit = Math.min(left, top) <= Math.min(right, bottom);
            color = mix(IRON, lit ? IRON_LIGHT : IRON_DARK, 0.55);
            if (edge < 0.2) {
                color = shade(color, lit ? 1.15 : 0.8);
            }
        }
        for (double[] rivet : RIVETS) {
            double distance = circle(x, y, rivet[0], rivet[1], 0.27);
            if (distance < 0.5) {
                color = over(color, 0xFF2A2D31, pen.cover(circle(x - 0.06, y - 0.08, rivet[0], rivet[1], 0.27)));
                color = over(color, 0xFFD4D9DE, pen.cover(distance));
            }
        }
        return color;
    }

    // ------------------------------------------------------------------ cape designs (10 x 16)

    private static int classicTungCape(Pen p, double x, double y) {
        int c = wood(x, y, 11, 0xFFC08A50, 0xFF7E4E28);
        c = knot(p, x, y, c, 8.1, 13.4, 0.5);
        c = knot(p, x, y, c, 1.9, 2.0, 0.35);
        c = face(p, x, y, c, 5.0, 5.2, 1.0, 0.0, 0);
        return bat(p, x, y, c, 1.5, 14.9, 8.6, 9.6, 0.3, 0.72);
    }

    private static int midnightSahurCape(Pen p, double x, double y) {
        int c = mix(0xFF0A0F2E, 0xFF2E2160, y / 16.0);
        c = stars(p, x, y, c, 0.5, 21, 0xFFFFF6D8);
        c = moon(p, x, y, c, 6.6, 3.7, 2.0, 0xFFFFE08A);
        double hill = 13.5 + Math.sin(x * 0.85 + 1.2) * 0.45;
        c = over(c, 0xFF080716, p.cover(hill - y));
        return tungSilhouette(p, x, y, c, 2.9, 14.2, 3.4, 0xFF080716, 0xFFFFE9A8);
    }

    private static int batterUpCape(Pen p, double x, double y) {
        int c = 0xFF7C1F24;
        if (((x + y) * 0.5) % 1.0 < 0.14) {
            c = shade(c, 1.18);
        }
        c = over(c, 0xFF000000, 0.25 * clamp(Math.abs(x - 5.0) / 5.0, 0.0, 1.0));
        c = bat(p, x, y, c, 1.7, 14.8, 8.5, 4.2, 0.3, 0.7);
        c = bat(p, x, y, c, 8.3, 14.8, 1.5, 4.2, 0.3, 0.7);
        return ball(p, x, y, c, 5.0, 2.4, 1.15);
    }

    private static int tungTungTungCape(Pen p, double x, double y) {
        int c = mix(0xFFFF8C3F, 0xFFA92B27, y / 16.0);
        for (int k = 0; k < 3; k++) {
            double top = 1.2 + k * 5.0;
            double glyph = tGlyph(x, y, 5.0, top, 6.6, 4.1, 1.35, 1.8);
            double shadow = tGlyph(x - 0.3, y - 0.35, 5.0, top, 6.6, 4.1, 1.35, 1.8);
            boolean lit = p.frame() == k;
            c = over(c, 0xFF000000, 0.35 * p.cover(shadow));
            if (lit) {
                c = over(c, 0xFFFFE066, 0.45 * Math.exp(-Math.max(0.0, glyph) * 1.6));
            }
            c = over(c, lit ? 0xFFFFE45C : 0xFFFFF1D6, p.cover(glyph));
        }
        return c;
    }

    private static int dawnPatrolCape(Pen p, double x, double y) {
        int c = dawnSky(y / 11.6);
        c = over(c, 0xFFFFD2E0, 0.22 * p.cover(Math.abs(y - 4.3 - Math.sin(x * 0.7) * 0.3) - 0.16));
        c = over(c, 0xFFFFD2E0, 0.16 * p.cover(Math.abs(y - 6.1 - Math.sin(x * 0.5 + 2.0) * 0.25) - 0.12));
        c = sun(p, x, y, c, 4.4, 11.8, 2.4);
        c = over(c, 0xFF22140D, p.cover(11.8 + Math.sin(x * 1.1) * 0.12 - y));
        return tungSilhouette(p, x, y, c, 7.3, 12.2, 3.6, 0xFF22140D, 0xFFFFE1A0);
    }

    private static int kentonganCape(Pen p, double x, double y) {
        int c = mix(0xFF0E2B31, 0xFF194750, y / 16.0);
        for (int k = 0; k < 4; k++) {
            double radius = 2.7 + (k + p.phase()) * 1.35;
            double fade = clamp(1.0 - (radius - 2.7) / 5.4, 0.0, 1.0);
            double sides = clamp((Math.abs(x - 5.0) - 2.0) * 2.0, 0.0, 1.0);
            double wave = Math.abs(circle(x, y, 5.0, 7.8, radius)) - 0.14;
            c = over(c, 0xFFFFD27A, p.cover(wave) * fade * sides);
        }
        c = over(c, 0xFF7A5A33, p.cover(segment(x, y, 5.0, -1.0, 5.0, 1.9, 0.11)));
        c = slitDrum(p, x, y, c, 5.0, 8.0, 1.85, 6.1, 31);
        return c;
    }

    private static int lanternNightCape(Pen p, double x, double y) {
        int c = mix(0xFF0E1736, 0xFF1D2D62, y / 16.0);
        c = stars(p, x, y, c, 0.32, 77, 0xFFFFF6D8);
        double phase = p.phase() * Math.PI * 2.0;
        c = lantern(p, x, y, c, 2.3, 5.0, 0.8, 0.85 + 0.15 * Math.sin(phase));
        c = lantern(p, x, y, c, 7.7, 5.0, 0.8, 0.85 + 0.15 * Math.sin(phase + 2.1));
        c = lantern(p, x, y, c, 5.0, 8.4, 1.05, 0.85 + 0.15 * Math.sin(phase + 4.2));
        return moon(p, x, y, c, 4.6, 13.5, 1.1, 0xFFFFE08A);
    }

    private static int barkCamoCape(Pen p, double x, double y) {
        double n = fbm(x * 0.42, y * 0.28, 91);
        double m = fbm(x * 0.9 + 13.0, y * 0.6, 92);
        int c = n < 0.4 ? 0xFF3C2816 : n < 0.5 ? 0xFF6A4A2A : n < 0.6 ? 0xFF9A7046 : 0xFF33421F;
        if (m > 0.66) {
            c = 0xFF22170C;
        }
        c = shade(c, 0.92 + 0.16 * noise(x * 3.0, y * 3.0, 93));
        double patch = box(x, y, 5.0, 3.0, 1.55, 1.25, 0.35);
        c = over(c, 0xFF1E140B, p.cover(patch));
        c = over(c, 0xFFD8B36A, p.cover(Math.abs(patch) - 0.1));
        return over(c, 0xFFD8B36A, p.cover(tGlyph(x, y, 5.0, 2.15, 1.9, 1.75, 0.5, 0.6)));
    }

    private static int goldenLogCape(Pen p, double x, double y) {
        int c = wood(x, y, 51, 0xFFFFDC74, 0xFFC08A1F);
        c = over(c, 0xFFFFFFFF, 0.22 * p.cover(Math.abs(x - y * 0.45 - 2.0) - 0.45));
        c = face(p, x, y, c, 5.0, 6.0, 1.0, 0.0, 0xFF6B3A12);
        return stars(p, x, y, c, 0.22, 55, 0xFFFFFFFF);
    }

    private static int nightWatcherCape(Pen p, double x, double y) {
        int c = wood(x, y, 61, 0xFF22180F, 0xFF0D0906);
        double closure = BLINK_CLOSURE[p.frame() % BLINK_CLOSURE.length];
        c = eye(p, x, y, c, 2.85, 6.4, 1.85, closure, 0xFFE3A12F, 0xFF3A2A1C);
        c = eye(p, x, y, c, 7.15, 6.4, 1.85, closure, 0xFFE3A12F, 0xFF3A2A1C);
        double grin = Math.max(Math.abs(circle(x, y, 5.0, 7.0, 3.6)) - 0.13, 9.9 - y);
        return over(c, 0xFFF2EEE4, 0.85 * p.cover(grin));
    }

    // ------------------------------------------------------------------ shield designs (12 x 22)

    private static int logFaceShield(Pen p, double x, double y) {
        int c = wood(x, y, 111, 0xFFC08A50, 0xFF7E4E28);
        c = knot(p, x, y, c, 9.3, 16.8, 0.5);
        c = face(p, x, y, c, 6.0, 7.6, 1.3, 0.0, 0);
        return bat(p, x, y, c, 2.6, 20.0, 9.4, 13.6, 0.36, 0.85);
    }

    private static int crescentGuardShield(Pen p, double x, double y) {
        int c = mix(0xFF0B1132, 0xFF27205A, y / 22.0);
        c = stars(p, x, y, c, 0.45, 222, 0xFFFFF6D8);
        c = moon(p, x, y, c, 6.4, 9.0, 3.5, 0xFFFFE08A);
        double twinkle = 0.7 + 0.3 * Math.sin(p.phase() * Math.PI * 2.0);
        return sparkle(p, x, y, c, 8.7, 15.8, 0.75 * twinkle, 0xFFFFF1C2, 1.0);
    }

    private static int crossedBatsShield(Pen p, double x, double y) {
        int c = wood(x, y, 333, 0xFF7A4B28, 0xFF4F2E16);
        c = over(c, 0xFF000000, 0.3 * clamp(length(x - 6.0, (y - 11.0) * 0.55) / 7.0, 0.0, 1.0));
        c = bat(p, x, y, c, 2.3, 20.2, 9.9, 3.2, 0.36, 0.85);
        c = bat(p, x, y, c, 9.7, 20.2, 2.1, 3.2, 0.36, 0.85);
        return ball(p, x, y, c, 6.0, 11.4, 1.5);
    }

    private static int drumBeatShield(Pen p, double x, double y) {
        double distance = length(x - 6.0, y - 11.0);
        int c = mix(0xFFD8452F, 0xFF6A1616, clamp(distance / 11.0, 0.0, 1.0));
        for (int k = 0; k < 4; k++) {
            double radius = 2.4 + (k + p.phase()) * 2.0;
            double fade = clamp(1.0 - (radius - 2.4) / 8.0, 0.0, 1.0);
            c = over(c, 0xFFFFE7C2, p.cover(Math.abs(distance - radius) - 0.28) * fade);
        }
        c = over(c, 0xFF2A180C, p.cover(distance - 2.05));
        c = over(c, wood(x * 1.2, y * 1.2, 444, 0xFFC9925A, 0xFF8E5D30), p.cover(distance - 1.85));
        return over(c, 0xFFFFF1D6, p.cover(tGlyph(x, y, 6.0, 9.75, 2.4, 2.6, 0.75, 0.85)));
    }

    private static int sahurSunriseShield(Pen p, double x, double y) {
        double t = clamp(y / 15.5, 0.0, 1.0);
        int c = dawnSky(t);
        c = mix(c, stars(p, x, y, c, 0.3, 515, 0xFFFFF6D8), clamp(1.0 - t * 1.8, 0.0, 1.0));
        if (y < 15.5) {
            double angle = Math.atan2(y - 15.5, x - 6.0);
            c = over(c, 0xFFFFE6A8, 0.16 * clamp((Math.sin(angle * 14.0) - 0.2) * 3.0, 0.0, 1.0));
        }
        c = sun(p, x, y, c, 6.0, 15.5, 3.6);
        c = over(c, 0xFF22140D, p.cover(15.5 + Math.sin(x * 0.9) * 0.15 - y));
        return tungSilhouette(p, x, y, c, 9.4, 15.6, 3.8, 0xFF22140D, 0xFFFFE1A0);
    }

    private static int bambooShield(Pen p, double x, double y) {
        double local = x % 4.0;
        int tube = (int) (x / 4.0);
        double across = (local - 2.0) / 2.0;
        int c = shade(mix(0xFFC9C46E, 0xFF9BA348, hash(tube, 0, 66)), 1.08 - 0.38 * across * across);
        c = shade(c, 0.94 + 0.1 * noise(x * 4.0, y * 0.4, 67));
        double node = (y + tube * 1.6) % 5.5;
        c = over(c, 0xFF66702C, p.cover(Math.min(node, 5.5 - node) - 0.22));
        c = over(c, 0xFF2E2A12, p.cover(Math.min(local, 4.0 - local) - 0.12));
        c = over(c, 0xFF1A160A, p.cover(box(x, y, 6.0, 11.0, 0.42, 4.6, 0.42)));
        for (int band = 0; band < 2; band++) {
            double bandY = band == 0 ? 3.2 : 18.8;
            int rope = ((x * 2.0 + y * 2.0) % 1.0) < 0.5 ? 0xFF6A4524 : 0xFF462C15;
            c = over(c, rope, p.cover(Math.abs(y - bandY) - 0.45));
        }
        return c;
    }

    private static int lanternWardShield(Pen p, double x, double y) {
        int c = mix(0xFF0F3036, 0xFF06161A, y / 22.0);
        c = stars(p, x, y, c, 0.28, 777, 0xFFBFF3FF);
        return lantern(p, x, y, c, 6.0, 11.0, 2.3, 0.85 + 0.15 * Math.sin(p.phase() * Math.PI * 2.0));
    }

    private static int tungSigilShield(Pen p, double x, double y) {
        int c = x < 6.0 ? 0xFFE8742E : 0xFF8E1E1E;
        c = shade(c, 0.92 + 0.12 * noise(x * 2.0, y * 2.0, 88));
        double glyph = tGlyph(x, y, 6.0, 3.2, 9.0, 11.5, 2.6, 3.0);
        c = over(c, 0xFF000000, 0.35 * p.cover(tGlyph(x - 0.35, y - 0.4, 6.0, 3.2, 9.0, 11.5, 2.6, 3.0)));
        c = over(c, 0xFF2A0E0A, p.cover(glyph - 0.2));
        c = over(c, 0xFFFFF1D6, p.cover(glyph));
        for (int dot = -1; dot <= 1; dot++) {
            double distance = circle(x, y, 6.0 + dot * 2.4, 18.2, 0.8);
            c = over(c, 0xFF2A0E0A, p.cover(distance - 0.2));
            c = over(c, 0xFFFFF1D6, p.cover(distance));
        }
        return c;
    }

    private static int goldenTungShield(Pen p, double x, double y) {
        int c = wood(x, y, 999, 0xFFFFDC74, 0xFFC08A1F);
        c = over(c, 0xFFFFFFFF, 0.2 * p.cover(Math.abs(x - y * 0.5 - 1.5) - 0.6));
        c = face(p, x, y, c, 6.0, 9.0, 1.3, 0.0, 0xFF6B3A12);
        return stars(p, x, y, c, 0.2, 919, 0xFFFFFFFF);
    }

    private static int nightWatchShield(Pen p, double x, double y) {
        int c = wood(x, y, 1010, 0xFF22180F, 0xFF0D0906);
        double closure = BLINK_CLOSURE[p.frame() % BLINK_CLOSURE.length];
        c = eye(p, x, y, c, 3.6, 9.4, 2.0, closure, 0xFFE3A12F, 0xFF3A2A1C);
        c = eye(p, x, y, c, 8.4, 9.4, 2.0, closure, 0xFFE3A12F, 0xFF3A2A1C);
        double grin = Math.max(Math.abs(circle(x, y, 6.0, 10.0, 4.4)) - 0.15, 13.6 - y);
        return over(c, 0xFFF2EEE4, 0.85 * p.cover(grin));
    }

    private static final int LON_DEEP = 0xFF04101C;
    private static final int LON_NAVY = 0xFF0C2744;
    private static final int LON_ICE = 0xFFB8F4FF;
    private static final int LON_GLOW = 0xFF7ED8FF;
    private static final int LON_CORE = 0xFFF7FCFF;

    private static int lonField(double y, double height) {
        return mix(LON_DEEP, LON_NAVY, clamp(y / height, 0.0, 1.0));
    }

    private static int lonCore(Pen p, double x, double y, int color, double cx, double cy, double radius) {
        color = over(color, LON_GLOW, 0.55 * p.cover(circle(x, y, cx, cy, radius * 2.4)));
        color = over(color, LON_ICE, p.cover(circle(x, y, cx, cy, radius * 1.35)));
        return over(color, LON_CORE, p.cover(circle(x, y, cx, cy, radius)));
    }

    private static int lonRing(Pen p, double x, double y, int color, double cx, double cy,
                               double rx, double ry, double tilt, int tint) {
        double dx = x - cx;
        double dy = y - cy;
        double c = Math.cos(tilt);
        double s = Math.sin(tilt);
        double lx = dx * c + dy * s;
        double ly = -dx * s + dy * c;
        double norm = Math.sqrt((lx * lx) / (rx * rx) + (ly * ly) / (ry * ry));
        double distance = Math.abs(norm - 1.0) * Math.min(rx, ry);
        return over(color, tint, p.cover(distance - 0.11));
    }

    private static int lonElectron(Pen p, double x, double y, int color, double cx, double cy,
                                   double rx, double ry, double tilt, double spin) {
        double angle = tilt + spin;
        double ex = cx + Math.cos(angle) * rx;
        double ey = cy + Math.sin(angle) * ry;
        return over(color, LON_CORE, p.cover(circle(x, y, ex, ey, 0.28)));
    }

    private static int lonCoreCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        c = stars(p, x, y, c, 0.35, 17, LON_ICE);
        return lonCore(p, x, y, c, 5.0, 7.2, 1.15);
    }

    private static int lonOrbitCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        c = lonRing(p, x, y, c, 5.0, 8.0, 3.4, 5.6, -0.5, LON_GLOW);
        return lonCore(p, x, y, c, 5.0, 8.0, 0.7);
    }

    private static int lonAtomCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        double spin = p.phase() * Math.PI * 2.0;
        c = lonRing(p, x, y, c, 5.0, 8.0, 3.6, 5.8, -0.7, LON_GLOW);
        c = lonRing(p, x, y, c, 5.0, 8.0, 3.6, 5.8, 0.55, LON_ICE);
        c = lonRing(p, x, y, c, 5.0, 8.0, 4.2, 1.5, 0.15, LON_GLOW);
        c = lonElectron(p, x, y, c, 5.0, 8.0, 3.6, 5.8, -0.7, spin);
        c = lonElectron(p, x, y, c, 5.0, 8.0, 3.6, 5.8, 0.55, spin + 2.1);
        c = lonElectron(p, x, y, c, 5.0, 8.0, 4.2, 1.5, 0.15, -spin);
        return lonCore(p, x, y, c, 5.0, 8.0, 0.72);
    }

    private static int lonStarCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        c = stars(p, x, y, c, 0.7, 41, LON_ICE);
        return lonCore(p, x, y, c, 5.0, 6.0, 0.55);
    }

    private static int lonHorizonCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        c = over(c, LON_GLOW, p.cover(Math.abs(y - 12.4) - 0.35) * 0.85);
        c = over(c, LON_ICE, p.cover(12.2 - y) * 0.55);
        return stars(p, x, y, c, 0.25, 53, LON_CORE);
    }

    private static int lonMarkCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        c = over(c, LON_ICE, p.cover(segment(x, y, 3.2, 3.4, 3.2, 12.6, 0.28)));
        return over(c, LON_ICE, p.cover(segment(x, y, 3.2, 12.6, 7.4, 12.6, 0.28)));
    }

    private static int lonPulseCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        double radius = 1.2 + p.phase() * 4.2;
        c = over(c, LON_GLOW, p.cover(Math.abs(circle(x, y, 5.0, 8.0, radius)) - 0.12) * (1.0 - p.phase()));
        return lonCore(p, x, y, c, 5.0, 8.0, 0.7);
    }

    private static int lonTwinCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        c = lonRing(p, x, y, c, 5.0, 8.0, 3.2, 2.1, 0.4, LON_GLOW);
        c = lonCore(p, x, y, c, 3.4, 8.0, 0.62);
        return lonCore(p, x, y, c, 6.6, 8.0, 0.62);
    }

    private static int lonLatticeCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        double line = Math.min(Math.abs((x % 2.5) - 1.25), Math.abs((y % 2.5) - 1.25));
        c = over(c, LON_GLOW, p.cover(line - 1.12) * 0.55);
        return lonCore(p, x, y, c, 5.0, 8.0, 0.7);
    }

    private static int lonEclipseCape(Pen p, double x, double y) {
        int c = lonField(y, 16.0);
        c = over(c, LON_ICE, 0.7 * p.cover(circle(x, y, 5.0, 7.4, 3.1)));
        c = over(c, LON_GLOW, p.cover(Math.abs(circle(x, y, 5.0, 7.4, 3.1)) - 0.16));
        return over(c, LON_DEEP, p.cover(circle(x, y, 5.6, 7.2, 2.35)));
    }

    private static int lonNucleusShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        c = stars(p, x, y, c, 0.3, 19, LON_ICE);
        return lonCore(p, x, y, c, 6.0, 11.0, 1.5);
    }

    private static int lonOrbitShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        c = lonRing(p, x, y, c, 6.0, 11.0, 4.2, 7.4, -0.45, LON_GLOW);
        return lonCore(p, x, y, c, 6.0, 11.0, 0.85);
    }

    private static int lonAtomShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        double spin = p.phase() * Math.PI * 2.0;
        c = lonRing(p, x, y, c, 6.0, 11.0, 4.4, 8.0, -0.65, LON_GLOW);
        c = lonRing(p, x, y, c, 6.0, 11.0, 4.4, 8.0, 0.6, LON_ICE);
        c = lonRing(p, x, y, c, 6.0, 11.0, 5.0, 2.0, 0.1, LON_GLOW);
        c = lonElectron(p, x, y, c, 6.0, 11.0, 4.4, 8.0, -0.65, spin);
        c = lonElectron(p, x, y, c, 6.0, 11.0, 4.4, 8.0, 0.6, spin + 2.0);
        c = lonElectron(p, x, y, c, 6.0, 11.0, 5.0, 2.0, 0.1, -spin);
        return lonCore(p, x, y, c, 6.0, 11.0, 0.9);
    }

    private static int lonRingShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        c = lonRing(p, x, y, c, 6.0, 11.0, 3.2, 3.2, 0.0, LON_ICE);
        c = lonRing(p, x, y, c, 6.0, 11.0, 4.6, 4.6, 0.0, LON_GLOW);
        return lonCore(p, x, y, c, 6.0, 11.0, 0.7);
    }

    private static int lonChevronShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        c = over(c, LON_ICE, p.cover(segment(x, y, 2.4, 7.0, 6.0, 15.0, 0.32)));
        return over(c, LON_ICE, p.cover(segment(x, y, 9.6, 7.0, 6.0, 15.0, 0.32)));
    }

    private static int lonPulseShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        double radius = 1.4 + p.phase() * 5.0;
        c = over(c, LON_GLOW, p.cover(Math.abs(circle(x, y, 6.0, 11.0, radius)) - 0.14) * (1.0 - p.phase()));
        return lonCore(p, x, y, c, 6.0, 11.0, 0.85);
    }

    private static int lonStarShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        c = stars(p, x, y, c, 0.65, 71, LON_ICE);
        return lonCore(p, x, y, c, 6.0, 8.5, 0.7);
    }

    private static int lonEclipseShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        c = over(c, LON_ICE, 0.65 * p.cover(circle(x, y, 6.0, 11.0, 4.2)));
        c = over(c, LON_GLOW, p.cover(Math.abs(circle(x, y, 6.0, 11.0, 4.2)) - 0.18));
        return over(c, LON_DEEP, p.cover(circle(x, y, 6.7, 10.7, 3.2)));
    }

    private static int lonDoubleShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        c = lonRing(p, x, y, c, 6.0, 8.0, 3.6, 2.4, -0.4, LON_GLOW);
        c = lonRing(p, x, y, c, 6.0, 14.5, 3.6, 2.4, 0.4, LON_ICE);
        c = lonCore(p, x, y, c, 6.0, 8.0, 0.6);
        return lonCore(p, x, y, c, 6.0, 14.5, 0.6);
    }

    private static int lonLatticeShield(Pen p, double x, double y) {
        int c = lonField(y, 22.0);
        double line = Math.min(Math.abs((x % 2.4) - 1.2), Math.abs((y % 2.4) - 1.2));
        c = over(c, LON_GLOW, p.cover(line - 1.05) * 0.6);
        return lonCore(p, x, y, c, 6.0, 11.0, 0.85);
    }

    // ------------------------------------------------------------------ motifs

    /** The Tung Tung Sahur face: wide eyes, heavy brows and an open grin. */
    private static int face(Pen p, double x, double y, int color, double cx, double cy, double s,
                            double closure, int iris) {
        if (Math.abs(x - cx) > 3.2 * s || y < cy - 2.4 * s || y > cy + 3.2 * s) {
            return color;
        }
        int lid = shade(color, 0.8);
        color = over(color, 0xFF000000, 0.22 * p.cover(circle(x, y, cx, cy + 0.95 * s, 0.34 * s)));
        for (int side = -1; side <= 1; side += 2) {
            double eyeX = cx + side * 1.55 * s;
            color = eye(p, x, y, color, eyeX, cy, 1.05 * s, closure, iris, lid);
            double outerX = eyeX + side * 0.95 * s;
            double innerX = eyeX - side * 0.75 * s;
            color = over(color, INK, p.cover(segment(x, y, outerX, cy - 1.78 * s, innerX, cy - 1.38 * s, 0.21 * s)));
        }
        double mouth = box(x, y, cx, cy + 2.25 * s, 1.45 * s, 0.52 * s, 0.5 * s);
        color = over(color, INK, p.cover(mouth - 0.14 * s));
        color = over(color, 0xFF2B0E09, p.cover(mouth));
        color = over(color, 0xFFEFE8D8, p.cover(Math.max(mouth, y - (cy + 2.02 * s))));
        return over(color, 0xFFB8463F, p.cover(Math.max(mouth, circle(x, y, cx, cy + 2.95 * s, 0.8 * s))));
    }

    private static int eye(Pen p, double x, double y, int color, double eyeX, double eyeY, double r,
                           double closure, int iris, int lid) {
        double eye = circle(x, y, eyeX, eyeY, r);
        if (eye > r * 0.15 + 0.5) {
            return color;
        }
        color = over(color, INK, p.cover(eye - r * 0.15));
        color = over(color, EYE_WHITE, p.cover(eye));
        double pupilY = eyeY + r * 0.1;
        if (iris != 0) {
            color = over(color, iris, p.cover(Math.max(circle(x, y, eyeX, pupilY, r * 0.62), eye)));
        }
        color = over(color, PUPIL, p.cover(Math.max(circle(x, y, eyeX, pupilY, r * (iris != 0 ? 0.34 : 0.48)), eye)));
        color = over(color, 0xFFFFFFFF, p.cover(circle(x, y, eyeX - r * 0.17, pupilY - r * 0.2, r * 0.14)));
        if (closure > 0.0) {
            double lidLine = eyeY - r + 2.0 * r * closure;
            color = over(color, lid, p.cover(Math.max(eye + 0.02, y - lidLine)));
            color = over(color, INK, p.cover(Math.max(Math.abs(y - lidLine) - r * 0.07, eye)));
        }
        return color;
    }

    /** A baseball bat from the handle (a) to the barrel (b), with grip tape and a knob. */
    private static int bat(Pen p, double x, double y, int color, double ax, double ay, double bx, double by,
                           double handleRadius, double barrelRadius) {
        double vx = bx - ax;
        double vy = by - ay;
        double spanSquared = vx * vx + vy * vy;
        double span = Math.sqrt(spanSquared);
        double t = clamp(((x - ax) * vx + (y - ay) * vy) / spanSquared, 0.0, 1.0);
        double radius = handleRadius + (barrelRadius - handleRadius) * smooth(0.22, 0.95, t);
        double px = ax + vx * t;
        double py = ay + vy * t;
        double distance = length(x - px, y - py);
        double body = distance - radius;
        double knob = circle(x, y, ax - vx / span * handleRadius * 0.6, ay - vy / span * handleRadius * 0.6,
            handleRadius * 1.55);
        double shape = Math.min(body, knob);
        if (shape > 0.6) {
            return color;
        }
        color = over(color, 0xFF3A2414, p.cover(shape - 0.14));
        double across = clamp(distance / Math.max(radius, 1.0e-3), 0.0, 1.0);
        double side = ((x - px) * -vy + (y - py) * vx) / span / Math.max(radius, 1.0e-3);
        int surface;
        if (t < 0.26 || knob < body) {
            surface = Math.sin(t * span * 9.0 + side * 2.0) > 0.0 ? 0xFF2B2320 : 0xFF4A3D37;
        } else {
            surface = mix(0xFFE8BE84, 0xFFB98549, across * across);
            if (side < -0.2 && side > -0.65) {
                surface = mix(surface, 0xFFFFF0D2, 0.35);
            }
        }
        return over(color, surface, p.cover(shape));
    }

    private static int ball(Pen p, double x, double y, int color, double cx, double cy, double r) {
        double distance = circle(x, y, cx, cy, r);
        if (distance > 0.6) {
            return color;
        }
        color = over(color, 0xFF3A2414, p.cover(distance - 0.12));
        double shadeAmount = clamp(length(x - cx + 0.3 * r, y - cy + 0.3 * r) / (r * 1.6), 0.0, 1.0);
        color = over(color, mix(0xFFFBF8F0, 0xFFCFC6B4, shadeAmount), p.cover(distance));
        for (int side = -1; side <= 1; side += 2) {
            double seam = Math.max(Math.abs(circle(x, y, cx + side * 1.3 * r, cy, 0.95 * r)) - 0.1, distance + 0.08);
            color = over(color, 0xFFD23A3A, p.cover(seam));
        }
        return color;
    }

    private static int moon(Pen p, double x, double y, int color, double cx, double cy, double r, int tint) {
        double outer = circle(x, y, cx, cy, r);
        color = over(color, tint, 0.35 * Math.exp(-Math.max(0.0, outer) * 1.1));
        double bite = circle(x, y, cx + r * 0.48, cy - r * 0.22, r * 0.86);
        int body = mix(tint, shade(tint, 0.82), clamp((x - cx + r) / (2.0 * r), 0.0, 1.0));
        return over(color, body, p.cover(Math.max(outer, -bite)));
    }

    private static int sun(Pen p, double x, double y, int color, double cx, double cy, double r) {
        double distance = circle(x, y, cx, cy, r);
        color = over(color, 0xFFFFD27A, 0.6 * Math.exp(-Math.max(0.0, distance) * 0.5));
        int disk = mix(0xFFFFF4C2, 0xFFFFC65A, clamp((y - (cy - r)) / (2.0 * r), 0.0, 1.0));
        return over(color, disk, p.cover(distance));
    }

    private static int dawnSky(double t) {
        t = clamp(t, 0.0, 1.0);
        return t < 0.55 ? mix(0xFF281A4C, 0xFFB5466B, t / 0.55) : mix(0xFFB5466B, 0xFFFFA04A, (t - 0.55) / 0.45);
    }

    /** Backlit Tung Tung Sahur standing on the horizon with his bat raised. */
    private static int tungSilhouette(Pen p, double x, double y, int color, double cx, double baseY, double h,
                                      int ink, int eyes) {
        double body = box(x, y, cx, baseY - h * 0.5, h * 0.22, h * 0.5, h * 0.1);
        double handle = segment(x, y, cx + h * 0.2, baseY - h * 0.35, cx + h * 0.55, baseY - h * 0.95, h * 0.045);
        double barrel = segment(x, y, cx + h * 0.4, baseY - h * 0.7, cx + h * 0.55, baseY - h * 0.95, h * 0.075);
        color = over(color, ink, p.cover(Math.min(body, Math.min(handle, barrel))));
        for (int side = -1; side <= 1; side += 2) {
            color = over(color, eyes, p.cover(circle(x, y, cx + side * h * 0.085, baseY - h * 0.76, h * 0.045)));
        }
        return color;
    }

    /** A kentongan: an upright slit drum with rope bindings. */
    private static int slitDrum(Pen p, double x, double y, int color, double cx, double cy, double halfWidth,
                                double halfHeight, int seed) {
        double drum = box(x, y, cx, cy, halfWidth, halfHeight, halfWidth * 0.48);
        if (drum > 0.6) {
            return color;
        }
        double across = clamp((x - cx) / halfWidth, -1.0, 1.0);
        int surface = shade(wood(x * 1.3, y, seed, 0xFFC9925A, 0xFF8E5D30), 1.05 - 0.4 * across * across - 0.12 * across);
        color = over(color, 0xFF2A180C, p.cover(drum - 0.14));
        color = over(color, surface, p.cover(drum));
        for (int band = -1; band <= 1; band += 2) {
            double bandY = cy + band * halfHeight * 0.82;
            int rope = ((x * 2.0 + y * 2.0) % 1.0) < 0.5 ? 0xFF5A3A20 : 0xFF3E2714;
            color = over(color, rope, p.cover(Math.max(Math.abs(y - bandY) - 0.34, drum)));
        }
        return over(color, 0xFF160B05, p.cover(box(x, y, cx, cy, 0.32, halfHeight * 0.5, 0.32)));
    }

    /** A Ramadan lantern with a warm, flickering glow. */
    private static int lantern(Pen p, double x, double y, int color, double cx, double cy, double s, double glow) {
        color = over(color, 0xFF9C7A3C, p.cover(segment(x, y, cx, -1.0, cx, cy - 1.75 * s, 0.05)));
        double body = box(x, y, cx, cy, 1.0 * s, 1.35 * s, 0.45 * s);
        color = over(color, 0xFFFFB347, 0.38 * glow * Math.exp(-Math.max(0.0, body) * 1.25 / s));
        color = over(color, 0xFFD39A35, p.cover(box(x, y, cx, cy - 1.55 * s, 0.62 * s, 0.24 * s, 0.12 * s)));
        color = over(color, 0xFFD39A35, p.cover(box(x, y, cx, cy + 1.5 * s, 0.55 * s, 0.18 * s, 0.1 * s)));
        double falloff = clamp(length((x - cx) / (1.0 * s), (y - cy) / (1.35 * s)), 0.0, 1.0);
        int lit = mix(0xFFFFF2B8, 0xFFFF9F3A, falloff);
        color = over(color, mix(shade(lit, 0.75), lit, glow), p.cover(body));
        color = over(color, 0xFFB07A26, p.cover(Math.abs(body) - 0.1 * s));
        for (int side = -1; side <= 1; side += 2) {
            color = over(color, 0xCCB07A26, p.cover(Math.max(Math.abs(x - (cx + side * 0.48 * s)) - 0.05 * s, body)));
        }
        return over(color, 0xFFC0392B, p.cover(segment(x, y, cx, cy + 1.65 * s, cx, cy + 2.35 * s, 0.1 * s)));
    }

    private static int knot(Pen p, double x, double y, int color, double cx, double cy, double r) {
        double dx = (x - cx) / r;
        double dy = (y - cy) / (r * 1.6);
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance > 1.6) {
            return color;
        }
        double rings = 0.5 + 0.5 * Math.sin(distance * 9.0);
        color = mix(color, shade(color, 0.6), (1.0 - distance / 1.6) * (0.4 + 0.4 * rings));
        return over(color, 0xFF3A2312, p.cover((distance - 0.35) * r));
    }

    private static int stars(Pen p, double x, double y, int color, double density, int seed, int tint) {
        double cell = 1.8;
        int cellX = (int) Math.floor(x / cell);
        int cellY = (int) Math.floor(y / cell);
        for (int gy = cellY - 1; gy <= cellY + 1; gy++) {
            for (int gx = cellX - 1; gx <= cellX + 1; gx++) {
                if (hash(gx, gy, seed) > density) {
                    continue;
                }
                double starX = (gx + 0.15 + 0.7 * hash(gx, gy, seed + 1)) * cell;
                double starY = (gy + 0.15 + 0.7 * hash(gx, gy, seed + 2)) * cell;
                double twinkle = 0.5 + 0.5 * Math.sin((p.phase() + hash(gx, gy, seed + 4)) * Math.PI * 2.0);
                double size = (0.12 + 0.16 * hash(gx, gy, seed + 3)) * (0.7 + 0.5 * twinkle);
                color = sparkle(p, x, y, color, starX, starY, size, tint, 0.45 + 0.55 * twinkle);
            }
        }
        return color;
    }

    private static int sparkle(Pen p, double x, double y, int color, double sx, double sy, double size, int tint,
                               double strength) {
        double dx = Math.abs(x - sx);
        double dy = Math.abs(y - sy);
        if (dx > size * 4.0 || dy > size * 4.0) {
            return color;
        }
        double rays = Math.min(dx * 0.3 + dy, dx + dy * 0.3) - size;
        double core = length(dx, dy) - size * 0.8;
        return over(color, tint, p.cover(Math.min(rays, core)) * strength);
    }

    // ------------------------------------------------------------------ shapes, noise and color math

    private static double tGlyph(double x, double y, double cx, double top, double width, double height,
                                 double bar, double stem) {
        double barShape = box(x, y, cx, top + bar / 2.0, width / 2.0, bar / 2.0, 0.15);
        double stemShape = box(x, y, cx, top + height / 2.0, stem / 2.0, height / 2.0, 0.15);
        return Math.min(barShape, stemShape);
    }

    private static double circle(double x, double y, double cx, double cy, double r) {
        return length(x - cx, y - cy) - r;
    }

    private static double box(double x, double y, double cx, double cy, double halfWidth, double halfHeight,
                              double radius) {
        double qx = Math.abs(x - cx) - halfWidth + radius;
        double qy = Math.abs(y - cy) - halfHeight + radius;
        return length(Math.max(qx, 0.0), Math.max(qy, 0.0)) + Math.min(Math.max(qx, qy), 0.0) - radius;
    }

    private static double segment(double x, double y, double ax, double ay, double bx, double by, double radius) {
        double vx = bx - ax;
        double vy = by - ay;
        double t = clamp(((x - ax) * vx + (y - ay) * vy) / (vx * vx + vy * vy), 0.0, 1.0);
        return length(x - ax - vx * t, y - ay - vy * t) - radius;
    }

    private static int wood(double x, double y, int seed, int light, int dark) {
        double warp = fbm(x * 0.32, y * 0.07, seed) * 3.2;
        double rings = 0.5 + 0.5 * Math.sin((x + warp) * 2.7);
        double streak = noise(x * 2.6, y * 0.45, seed + 3);
        double t = clamp(rings * 0.7 + streak * 0.45 - 0.12, 0.0, 1.0);
        return mix(light, dark, t * t * (3.0 - 2.0 * t));
    }

    private static double hash(int x, int y, int seed) {
        int h = x * 0x27D4EB2D ^ y * 0x165667B1 ^ seed * 0x9E3779B9;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        h ^= h >>> 16;
        return (h >>> 8) / (double) (1 << 24);
    }

    private static double noise(double x, double y, int seed) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        double fx = x - xi;
        double fy = y - yi;
        double sx = fx * fx * (3.0 - 2.0 * fx);
        double sy = fy * fy * (3.0 - 2.0 * fy);
        double top = lerp(hash(xi, yi, seed), hash(xi + 1, yi, seed), sx);
        double bottom = lerp(hash(xi, yi + 1, seed), hash(xi + 1, yi + 1, seed), sx);
        return lerp(top, bottom, sy);
    }

    private static double fbm(double x, double y, int seed) {
        return noise(x, y, seed) * 0.5 + noise(x * 2.03, y * 2.03, seed + 1) * 0.3
            + noise(x * 4.1, y * 4.1, seed + 2) * 0.2;
    }

    private static double length(double x, double y) {
        return Math.sqrt(x * x + y * y);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double smooth(double edge0, double edge1, double value) {
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : value > max ? max : value;
    }

    private static int mix(int a, int b, double t) {
        t = clamp(t, 0.0, 1.0);
        int alpha = (int) Math.round((a >>> 24) + ((b >>> 24) - (a >>> 24)) * t);
        int red = (int) Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int green = (int) Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int blue = (int) Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    /** Paints {@code color} over an opaque base with the given coverage, honoring the color's own alpha. */
    private static int over(int base, int color, double amount) {
        double alpha = clamp(amount, 0.0, 1.0) * ((color >>> 24) / 255.0);
        if (alpha <= 0.0) {
            return base;
        }
        return (base & 0xFF000000) | (mix(base, color, alpha) & 0x00FFFFFF);
    }

    private static int shade(int color, double factor) {
        int red = (int) clamp(((color >> 16) & 0xFF) * factor, 0.0, 255.0);
        int green = (int) clamp(((color >> 8) & 0xFF) * factor, 0.0, 255.0);
        int blue = (int) clamp((color & 0xFF) * factor, 0.0, 255.0);
        return (color & 0xFF000000) | (red << 16) | (green << 8) | blue;
    }

    private static int[] repeat(int frames, int delay) {
        int[] delays = new int[frames];
        Arrays.fill(delays, delay);
        return delays;
    }
}
