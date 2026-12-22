package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Central HUD layout. Panels that the user has not dragged somewhere explicit are stacked in columns by anchor,
 * using their measured size, so they never sit on top of each other. Positions glide toward their targets.
 *
 * <p>Usage from a panel: call {@link #claim(int, int, int)} every frame it is visible. When it returns true,
 * draw the panel at {@link #x(int)}, {@link #y(int)}. Panels that the user positioned explicitly are not claimed,
 * they report their rectangle with {@link #obstacle(int, int, int, int)} so that stacked panels step around them.
 *
 * <p>The layout is solved once per frame in {@link #beginFrame(int, int)} from the sizes claimed during the previous
 * frame, so panels may be drawn in any order. All state lives in fixed arrays, nothing allocates per frame.
 */
public final class HudLayout {

    // ---- Shared metrics so every HUD panel looks the same ----
    public static final int PAD = 8;
    /** Title baseline for panels that have a title row followed by lines. */
    public static final int TITLE_Y = 4;
    /** Text baseline for single-row panels (plate height is lineHeight + 10). */
    public static final int SINGLE_Y = 5;
    public static final int LINE_H = 11;
    /** First line below a title. */
    public static final int ROW_Y = 16;
    public static final int GAP = 6;
    public static final int MARGIN = 6;

    // ---- Anchors ----
    public static final int NONE = -1;
    public static final int TOP_LEFT = 0;
    public static final int TOP_CENTER = 1;
    public static final int TOP_RIGHT = 2;
    public static final int BOTTOM_CENTER = 3;
    public static final int BOTTOM_RIGHT = 4;

    // ---- Panel ids. 0..18 are the HudModule elements (same numbering as HudModule.PING ... ITEM_COUNTER). ----
    public static final int HUD_ELEMENTS = 19;
    public static final int STAFF = 19;
    public static final int VANISH = 20;
    public static final int PERFORMANCE = 21;
    public static final int NOTICES = 22;
    public static final int BANNERS = 23;
    public static final int MEDAL = 24;
    public static final int SHIELD = 25;
    public static final int TEXT_STUFF = 26;
    private static final int COUNT = 27;

    // Element ids that HudModule shares with this table.
    private static final int E_PING = 0, E_TPS = 1, E_ARMOR = 2, E_FPS = 3, E_FOOD = 4, E_KEYS = 5, E_POTIONS = 6,
        E_MODULES = 7, E_SLOT = 8, E_REACH = 9, E_MACRO = 10, E_HOTKEYS = 11, E_ROTATION = 12, E_COMPASS = 13,
        E_INVENTORY = 14, E_REGION = 15, E_VITALS = 16, E_CLOCK = 17, E_ITEMS = 18;

    // Stack order inside each anchor. First entry is placed first (top for top anchors, nearest the edge for bottom).
    private static final int[] LEFT = {TEXT_STUFF, E_PING, E_TPS, E_FPS, E_CLOCK, E_ROTATION, E_ARMOR, E_KEYS,
        E_POTIONS, E_INVENTORY, E_MODULES, E_MACRO, E_HOTKEYS};
    private static final int[] CENTER_TOP = {MEDAL, E_COMPASS, E_REACH, BANNERS};
    private static final int[] RIGHT = {STAFF, VANISH, NOTICES, E_REGION};
    private static final int[] CENTER_BOTTOM = {E_VITALS, E_FOOD, SHIELD};
    private static final int[] RIGHT_BOTTOM = {PERFORMANCE, E_ITEMS};

    private static final int[] ANCHOR = new int[COUNT];

    static {
        java.util.Arrays.fill(ANCHOR, NONE);
        tag(LEFT, TOP_LEFT);
        tag(CENTER_TOP, TOP_CENTER);
        tag(RIGHT, TOP_RIGHT);
        tag(CENTER_BOTTOM, BOTTOM_CENTER);
        tag(RIGHT_BOTTOM, BOTTOM_RIGHT);
    }

    private static final int BOTTOM_CENTER_BASE = 64;
    private static final int LEFT_BOTTOM_LIMIT = 50;
    private static final long REINTRO_NANOS = 400_000_000L;
    private static final float GLIDE_SECONDS = 0.028F;
    private static final int INTRO_SLIDE = 8;
    private static final int MAX_OBSTACLES = 24;
    private static final int BOSS_ROW = 19;

    private static final int[] width = new int[COUNT];
    private static final int[] height = new int[COUNT];
    private static final int[] seen = new int[COUNT];
    private static final boolean[] alive = new boolean[COUNT];
    private static final boolean[] solved = new boolean[COUNT];
    private static final long[] lastAlive = new long[COUNT];
    private static final float[] targetX = new float[COUNT];
    private static final float[] targetY = new float[COUNT];
    private static final float[] currentX = new float[COUNT];
    private static final float[] currentY = new float[COUNT];

    private static final int[] obsX = new int[MAX_OBSTACLES];
    private static final int[] obsY = new int[MAX_OBSTACLES];
    private static final int[] obsW = new int[MAX_OBSTACLES];
    private static final int[] obsH = new int[MAX_OBSTACLES];
    private static int obsCount;
    private static final int[] nextX = new int[MAX_OBSTACLES];
    private static final int[] nextY = new int[MAX_OBSTACLES];
    private static final int[] nextW = new int[MAX_OBSTACLES];
    private static final int[] nextH = new int[MAX_OBSTACLES];
    private static int nextCount;

    private static int frame;
    private static long lastNanos;
    private static float dt;
    private static int screenW = 854;
    private static int screenH = 480;
    private static boolean glide = true;
    private static boolean intro = true;
    private static int topRightStart = MARGIN;
    private static int topCenterStart = MARGIN;

    private static Field bossEvents;
    private static boolean bossLookupFailed;

    static {
        java.util.Arrays.fill(seen, -10);
    }

    private HudLayout() {
    }

    private static void tag(int[] ids, int anchor) {
        for (int id : ids) {
            ANCHOR[id] = anchor;
        }
    }

    // =====================================================================================================
    // Shared drawing helpers
    // =====================================================================================================

    /** The single plate every HUD panel is drawn on. Follows the selected GUI style. */
    public static void plate(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent) {
        ClickGuiScreen.drawStyledPlate(graphics, x, y, width, height, accent);
    }

    public static int textColor() {
        return ClickGuiScreen.hudTextColor();
    }

    private static boolean darkText() {
        return ClickGuiScreen.hudTextColor() == 0xFF1D1D1D;
    }

    /** Secondary text that stays readable on both dark and light styles. */
    public static int mutedColor() {
        return darkText() ? 0xFF4A4A4A : StudioUi.MUTED;
    }

    /** Warning / problem text that stays readable on both dark and light styles. */
    public static int warnColor() {
        return darkText() ? 0xFFB02A2A : 0xFFFF8D8D;
    }

    /** Fill color for bars' empty track. */
    public static int trackColor() {
        return darkText() ? 0x36000000 : 0x607786A0;
    }

    public static int accentColor() {
        return ClickGuiScreen.styleAccent();
    }

    /** Plate width for a panel whose widest text is {@code textWidth}. */
    public static int panelWidth(int textWidth) {
        return textWidth + PAD * 2;
    }

    /** Plate height for a titled panel with {@code rows} lines. */
    public static int titledHeight(int rows) {
        return ROW_Y + rows * LINE_H;
    }

    /** Plate height for a one-line panel. */
    public static int singleHeight(Font font) {
        return font.lineHeight + 10;
    }

    /** Draws a plate with a title row. Lines are then drawn with {@link #line}. */
    public static void titledPlate(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height,
                                   String title, int accent) {
        plate(graphics, x, y, width, height, accent);
        graphics.text(font, title, x + PAD, y + TITLE_Y, textColor(), true);
    }

    /** Draws line {@code row} (0 based) of a titled panel. */
    public static void line(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int row, int color) {
        graphics.text(font, text, x + PAD, y + ROW_Y + row * LINE_H, color, false);
    }

    /** One text row panel (used by stat plates). */
    public static void singleLine(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int width,
                                  int accent) {
        plate(graphics, x, y, width, singleHeight(font), accent);
        graphics.text(font, text, x + PAD, y + SINGLE_Y, textColor(), true);
    }

    // =====================================================================================================
    // Frame protocol
    // =====================================================================================================

    public static int frame() {
        return frame;
    }

    /** True when layout glides (position easing) are enabled in the animation preferences. */
    public static boolean animated() {
        return glide;
    }

    /** Seconds since the previous frame, clamped. Only valid after {@link #beginFrame}. */
    public static float deltaSeconds() {
        return dt;
    }

    /** Called once per rendered frame, before any panel is drawn (HudModule.render does this). */
    public static void beginFrame(int guiWidth, int guiHeight) {
        frame++;
        long now = System.nanoTime();
        dt = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1_000_000_000.0F);
        lastNanos = now;
        screenW = Math.max(1, guiWidth);
        screenH = Math.max(1, guiHeight);
        glide = ClientPreferences.anim("blend");
        intro = ClientPreferences.anim("fade");

        // Obstacles registered during the last frame become the active set.
        obsCount = nextCount;
        System.arraycopy(nextX, 0, obsX, 0, nextCount);
        System.arraycopy(nextY, 0, obsY, 0, nextCount);
        System.arraycopy(nextW, 0, obsW, 0, nextCount);
        System.arraycopy(nextH, 0, obsH, 0, nextCount);
        nextCount = 0;

        Minecraft client = Minecraft.getInstance();
        topRightStart = effectReserve(client);
        topCenterStart = bossReserve(client);

        for (int id = 0; id < COUNT; id++) {
            alive[id] = ANCHOR[id] != NONE && seen[id] == frame - 1;
        }
        flowLeft();
        flowTopCenter();
        flowRight();
        flowBottomCenter();
        flowBottomRight();
        for (int id = 0; id < COUNT; id++) {
            if (!alive[id]) {
                continue;
            }
            boolean fresh = !solved[id] || now - lastAlive[id] > REINTRO_NANOS;
            lastAlive[id] = now;
            if (fresh) {
                currentX[id] = targetX[id] + (intro ? introOffsetX(ANCHOR[id]) : 0.0F);
                currentY[id] = targetY[id] + (intro ? introOffsetY(ANCHOR[id]) : 0.0F);
                solved[id] = true;
            } else if (glide) {
                currentX[id] = approach(currentX[id], targetX[id]);
                currentY[id] = approach(currentY[id], targetY[id]);
            } else {
                currentX[id] = targetX[id];
                currentY[id] = targetY[id];
            }
        }
    }

    /**
     * Reports a panel for this frame. Returns true when the panel already has a solved position
     * (it is false for the very first frame a panel shows up, draw nothing in that case).
     */
    public static boolean claim(int id, int panelWidth, int panelHeight) {
        width[id] = Math.max(1, panelWidth);
        height[id] = Math.max(1, panelHeight);
        seen[id] = frame;
        return alive[id] && solved[id];
    }

    /** Left edge of a claimed panel, fully on screen. */
    public static int x(int id) {
        float ref = currentX[id];
        float left = switch (ANCHOR[id]) {
            case TOP_RIGHT, BOTTOM_RIGHT -> ref - width[id];
            case TOP_CENTER, BOTTOM_CENTER -> ref - width[id] / 2.0F;
            default -> ref;
        };
        return Math.max(0, Math.min(Math.round(left), Math.max(0, screenW - width[id])));
    }

    /** Top edge of a claimed panel, fully on screen. */
    public static int y(int id) {
        float ref = currentY[id];
        float top = ANCHOR[id] == BOTTOM_CENTER || ANCHOR[id] == BOTTOM_RIGHT ? ref - height[id] : ref;
        return Math.max(0, Math.min(Math.round(top), Math.max(0, screenH - height[id])));
    }

    /** Registers a rectangle the user placed by hand so stacked panels move around it next frame. */
    public static void obstacle(int x, int y, int w, int h) {
        if (nextCount < MAX_OBSTACLES && w > 0 && h > 0) {
            nextX[nextCount] = x;
            nextY[nextCount] = y;
            nextW[nextCount] = w;
            nextH[nextCount] = h;
            nextCount++;
        }
    }

    public static int screenWidth() {
        return screenW;
    }

    public static int screenHeight() {
        return screenH;
    }

    /** First free y under vanilla boss bars in the top-center column. */
    public static int topCenterStart() {
        return topCenterStart;
    }

    // =====================================================================================================
    // Solver
    // =====================================================================================================

    private static void flowLeft() {
        int limit = screenH - LEFT_BOTTOM_LIMIT;
        float colX = MARGIN;
        float y = MARGIN;
        int colW = 0;
        for (int id : LEFT) {
            if (!alive[id]) {
                continue;
            }
            int w = width[id];
            int h = height[id];
            if (y > MARGIN && y + h > limit) {
                colX += colW + GAP;
                colW = 0;
                y = MARGIN;
            }
            y = avoidDown(colX, y, w, h);
            targetX[id] = colX;
            targetY[id] = y;
            y += h + GAP;
            colW = Math.max(colW, w);
        }
    }

    private static void flowTopCenter() {
        float y = topCenterStart;
        float center = screenW / 2.0F;
        for (int id : CENTER_TOP) {
            if (!alive[id]) {
                continue;
            }
            int w = width[id];
            int h = height[id];
            y = avoidDown(center - w / 2.0F, y, w, h);
            targetX[id] = center;
            targetY[id] = y;
            y += h + GAP;
        }
    }

    private static void flowRight() {
        int limit = screenH - LEFT_BOTTOM_LIMIT;
        float edge = screenW - MARGIN;
        float y = topRightStart;
        int colW = 0;
        for (int id : RIGHT) {
            if (!alive[id]) {
                continue;
            }
            int w = width[id];
            int h = height[id];
            if (y > MARGIN && y + h > limit && colW > 0) {
                edge -= colW + GAP;
                colW = 0;
                y = MARGIN;
            }
            y = avoidDown(edge - w, y, w, h);
            targetX[id] = edge;
            targetY[id] = y;
            y += h + GAP;
            colW = Math.max(colW, w);
        }
    }

    private static void flowBottomCenter() {
        float bottom = screenH - BOTTOM_CENTER_BASE;
        float center = screenW / 2.0F;
        for (int id : CENTER_BOTTOM) {
            if (!alive[id]) {
                continue;
            }
            int w = width[id];
            int h = height[id];
            float top = avoidUp(center - w / 2.0F, bottom - h, w, h);
            targetX[id] = center;
            targetY[id] = top + h;
            bottom = top - GAP;
        }
    }

    private static void flowBottomRight() {
        float bottom = screenH - MARGIN;
        float edge = screenW - MARGIN;
        for (int id : RIGHT_BOTTOM) {
            if (!alive[id]) {
                continue;
            }
            int w = width[id];
            int h = height[id];
            float top = avoidUp(edge - w, bottom - h, w, h);
            targetX[id] = edge;
            targetY[id] = top + h;
            bottom = top - GAP;
        }
    }

    /** Pushes a rectangle down until it clears every hand placed panel. */
    private static float avoidDown(float x, float y, int w, int h) {
        for (int pass = 0; pass <= obsCount; pass++) {
            boolean moved = false;
            for (int index = 0; index < obsCount; index++) {
                if (overlaps(x, y, w, h, index)) {
                    y = obsY[index] + obsH[index] + GAP;
                    moved = true;
                }
            }
            if (!moved) {
                break;
            }
        }
        return y;
    }

    /** Pushes a rectangle up until it clears every hand placed panel. */
    private static float avoidUp(float x, float y, int w, int h) {
        for (int pass = 0; pass <= obsCount; pass++) {
            boolean moved = false;
            for (int index = 0; index < obsCount; index++) {
                if (overlaps(x, y, w, h, index)) {
                    y = obsY[index] - h - GAP;
                    moved = true;
                }
            }
            if (!moved) {
                break;
            }
        }
        return y;
    }

    private static boolean overlaps(float x, float y, int w, int h, int obstacle) {
        return x < obsX[obstacle] + obsW[obstacle] && x + w > obsX[obstacle]
            && y < obsY[obstacle] + obsH[obstacle] && y + h > obsY[obstacle];
    }

    private static float approach(float current, float target) {
        float next = GuiMotion.damp(current, target, dt, GLIDE_SECONDS);
        return Math.abs(next - target) < 0.2F ? target : next;
    }

    private static float introOffsetX(int anchor) {
        return switch (anchor) {
            case TOP_LEFT -> -INTRO_SLIDE;
            case TOP_RIGHT, BOTTOM_RIGHT -> INTRO_SLIDE;
            default -> 0.0F;
        };
    }

    private static float introOffsetY(int anchor) {
        return switch (anchor) {
            case TOP_CENTER -> -INTRO_SLIDE * 0.6F;
            case BOTTOM_CENTER -> INTRO_SLIDE * 0.6F;
            default -> 0.0F;
        };
    }

    // =====================================================================================================
    // Vanilla HUD pieces the stacks must stay clear of
    // =====================================================================================================

    /** Top of the top-right column. Vanilla draws status effect icons in the top-right corner. */
    private static int effectReserve(Minecraft client) {
        Player player = client.player;
        if (player == null) {
            return MARGIN;
        }
        var effects = player.getActiveEffects();
        if (effects.isEmpty()) {
            return MARGIN;
        }
        boolean beneficial = false;
        boolean harmful = false;
        for (MobEffectInstance effect : effects) {
            if (!effect.showIcon()) {
                continue;
            }
            if (effect.getEffect().value().isBeneficial()) {
                beneficial = true;
            } else {
                harmful = true;
            }
        }
        if (harmful) {
            return 54;
        }
        return beneficial ? 28 : MARGIN;
    }

    /** Top of the top-center column. Vanilla boss bars start at y=12 and are 19px apart. */
    private static int bossReserve(Minecraft client) {
        int bars = bossBarCount(client);
        if (bars <= 0) {
            return MARGIN;
        }
        return Math.min(12 + bars * BOSS_ROW, Math.max(MARGIN, screenH / 3)) + 2;
    }

    private static int bossBarCount(Minecraft client) {
        if (client.gui == null || client.gui.hud == null) {
            return 0;
        }
        var overlay = client.gui.hud.getBossOverlay();
        if (overlay == null) {
            return 0;
        }
        if (!bossLookupFailed) {
            try {
                if (bossEvents == null) {
                    bossEvents = BossHealthOverlay.class.getDeclaredField("events");
                    bossEvents.setAccessible(true);
                }
                Object value = bossEvents.get(overlay);
                return value instanceof Map<?, ?> map ? map.size() : 0;
            } catch (ReflectiveOperationException | RuntimeException e) {
                bossLookupFailed = true;
            }
        }
        // Reflection is unavailable: reserve roughly one boss bar whenever a boss is darkening the screen.
        return overlay.shouldDarkenScreen() ? 1 : 0;
    }
}
