package com.example.examplemod.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashMap;

/**
 * Shared graphite surfaces and widgets for the default client theme.
 *
 * <p>Every menu screen draws its chrome through here so window radius, title bar, section headers,
 * control height (20) and spacing (multiples of 4) stay identical. When another click-GUI style is
 * selected the window/row/button helpers fall back to that style's plates, so themes still work.
 */
public final class StudioUi {
    // ---- palette -------------------------------------------------------------------------------
    static int ACCENT = 0xFF8CDBEC;
    static int TEXT = 0xFFF0F4FA;
    static int MUTED = 0xFFA8B6C8;
    /** Hints, disabled text, placeholder copy. */
    static final int DIM = 0xFF74839A;
    /** Window titles. */
    static int TITLE = 0xFFFFFFFF;
    /** Section headers. */
    static int SECTION = 0xFF7FB6C6;
    static final int DANGER = 0xFFFF8A7A;
    static final int OK = 0xFF7FE0A8;
    static final int WARN = 0xFFFFC96F;
    /** RGB of the dim layer drawn behind menu windows. */
    static final int SCRIM = 0x0C121A;
    private static final int EDGE = 0xFF344052;
    private static final int WINDOW_BODY = 0xF0171F2B;
    private static final int PANEL_BODY = 0xF0111721;
    private static final int PANEL_EDGE = 0xFF273241;
    private static final int RULE = 0xFF2A3647;

    // ---- metrics (all multiples of 4 except the 20px control and 28px title bar) -----------------
    static final int CONTROL_H = 20;
    static final int GAP = 4;
    static final int PAD = 8;
    static final int TITLE_H = 28;
    static int RADIUS_WINDOW = 8;
    static int RADIUS_PANEL = 6;
    static int RADIUS_CONTROL = 4;

    private static final HashMap<String, Fit> FITS = new HashMap<>();
    private static final Corner[] CORNERS = new Corner[129];
    private static final Round[] ROUNDS = new Round[129];

    private StudioUi() {
    }

    // ---- theme awareness -------------------------------------------------------------------------

    /** True while the default graphite theme is selected. */
    static boolean studio() {
        return ClickGuiScreen.styleIndex() == 0;
    }

    static int titleInk() {
        return studio() ? TITLE : ClickGuiScreen.menuInk(true);
    }

    static int sectionInk() {
        return studio() ? SECTION : muted();
    }

    static int bodyInk() {
        return studio() ? TEXT : ClickGuiScreen.hudTextColor();
    }

    static int muted() {
        if (studio()) {
            return MUTED;
        }
        int style = ClickGuiScreen.styleIndex();
        return style == 5 || style == 7 ? 0xFF5C5C5C : 0xFF9FB1C2;
    }

    static int dim() {
        if (studio()) {
            return DIM;
        }
        int style = ClickGuiScreen.styleIndex();
        return style == 5 || style == 7 ? 0xFF7A7A7A : 0xFF7F93A6;
    }

    static int danger() {
        int style = ClickGuiScreen.styleIndex();
        return style == 5 || style == 7 ? 0xFFB3261E : DANGER;
    }

    // ---- frames ----------------------------------------------------------------------------------

    static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean window) {
        if (window) {
            surfaceWindow(graphics, x, y, width, height, 1.0F);
        } else {
            surface(graphics, x, y, width, height, RADIUS_PANEL, 0xf0000000 | StudioTheme.colors[4], StudioTheme.color(5));
        }
    }

    private static void surfaceWindow(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float alpha) {
        round(graphics, x - 2, y + 3, width + 4, height + 3, RADIUS_WINDOW + 2, fade(0x42000000, alpha));
        surface(graphics, x, y, width, height, RADIUS_WINDOW, fade(0xf0000000 | StudioTheme.colors[3], alpha), fade(StudioTheme.color(5), alpha));
        if (StudioTheme.colors[3]!=StudioTheme.colors[6] && height>2*RADIUS_WINDOW) {
            int top = y+RADIUS_WINDOW, bottom=y+height-RADIUS_WINDOW;
            for (int row=top;row<bottom;row+=3) {
                int color=GuiMotion.lerpArgb(StudioTheme.color(3),StudioTheme.color(6),(row-top)/(float)(bottom-top));
                graphics.fill(x+1,row,x+width-1,Math.min(bottom,row+3),fade(color,alpha));
            }
        }
    }

    /** Dim layer behind a menu window. {@code shown} is 0..1 for the open animation. */
    static void scrim(GuiGraphicsExtractor graphics, int width, int height, float shown) {
        int alpha = Math.round(0xD8 * Math.max(0.0F, Math.min(1.0F, shown)));
        if (alpha > 0) {
            graphics.fill(0, 0, width, height, (alpha << 24) | SCRIM);
        }
    }

    /** Menu window: shadow, rounded body, border. Falls back to the selected click-GUI plate. */
    static void window(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float alpha) {
        if (!studio()) {
            ClickGuiScreen.paintMenuPlate(graphics, x, y, width, height, true);
            return;
        }
        surfaceWindow(graphics, x, y, width, height, alpha);
    }

    /** Inset content panel inside a window. */
    static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (!studio()) {
            ClickGuiScreen.paintMenuPlate(graphics, x, y, width, height, false, false);
            return;
        }
        frame(graphics, x, y, width, height, false);
    }

    /** Selectable list row / tile. */
    static void row(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean selected, float hover) {
        if (!studio()) {
            ClickGuiScreen.paintMenuPlate(graphics, x, y, width, height, selected);
            return;
        }
        control(graphics, x, y, width, height, selected ? 1.0F : 0.0F, hover, false);
    }

    /** Header rule under a title bar. */
    static void rule(GuiGraphicsExtractor graphics, int x1, int x2, int y) {
        if (x2 > x1) {
            graphics.horizontalLine(x1, x2 - 1, y, ruleColor());
        }
    }

    private static int ruleColor() {
        return studio() ? RULE : (muted() & 0xFFFFFF) | 0x66000000;
    }

    static void control(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                        float active, float hover, boolean selected) {
        control(graphics, x, y, width, height, active, hover, selected, 1.0F);
    }

    static void control(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                        float active, float hover, boolean selected, float alpha) {
        int idle = GuiMotion.lerpArgb(StudioTheme.color(9), 0xFF253345, hover);
        int lit = GuiMotion.lerpArgb(StudioTheme.color(10), 0xFF2D505D, hover);
        int body = GuiMotion.lerpArgb(idle, lit, active);
        int edge = GuiMotion.lerpArgb(0xFF2C394A, 0xFF619DAC, active * 0.72F + hover * 0.28F);
        surface(graphics, x, y, width, height, RADIUS_CONTROL, fade(body, alpha),
            fade(selected ? 0xFF7194AB : edge, alpha));
    }

    public static void hud(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent) {
        hud(graphics, x, y, width, height, accent, 1.0F);
    }

    static void hud(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int accent, float opacity) {
        if (width <= 0 || height <= 0 || opacity <= 0.0F) {
            return;
        }
        int radius = Math.min(7, height / 2);
        surface(graphics, x, y, width, height, radius,
            fade(0xE818202C, opacity), fade(0xF02E3C4F, opacity));
        if (width > 12 && height > 9) {
            graphics.fill(x + 2, y + radius, x + 3, y + height - radius, fade(accent, opacity));
        }
    }

    static int fade(int color, float opacity) {
        if (opacity >= 1.0F) {
            return color;
        }
        return (Math.round((color >>> 24) * Math.max(0.0F, opacity)) << 24) | (color & 0xFFFFFF);
    }

    // ---- text ------------------------------------------------------------------------------------

    /** Cached text width. */
    static int width(Font font, String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return fitEntry(font, text).full;
    }

    /** Text shortened with an ellipsis so it never exceeds {@code maxWidth}. No allocation on cache hits. */
    public static String fit(Font font, String text, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return "";
        }
        Fit fit = fitEntry(font, text);
        if (fit.full <= maxWidth) {
            return text;
        }
        if (fit.limit != maxWidth) {
            fit.limit = maxWidth;
            int room = maxWidth - font.width("\u2026");
            fit.shown = room <= 0 ? "" : font.plainSubstrByWidth(text, room) + "\u2026";
        }
        return fit.shown;
    }

    private static Fit fitEntry(Font font, String text) {
        Fit fit = FITS.get(text);
        if (fit == null) {
            if (FITS.size() > 2048) {
                FITS.clear();
            }
            fit = new Fit();
            fit.full = font.width(text);
            FITS.put(text, fit);
        }
        return fit;
    }

    /** Drop measured widths (font or language changed, or a screen was resized). */
    static void clearTextCache() {
        FITS.clear();
    }

    static void label(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int maxWidth, int color) {
        String label=fit(font,text,maxWidth);
        if (StudioTheme.type==0) graphics.text(font,label,x,y,color,false);
        else graphics.text(font,StudioTheme.text(font.plainSubstrByWidth(label, Math.max(0,maxWidth-label.length()))),x,y,color,false);
    }

    static void labelCentered(GuiGraphicsExtractor graphics, Font font, String text, int centerX, int y,
                              int maxWidth, int color) {
        String shown = fit(font, text, maxWidth);
        graphics.text(font, shown, centerX - width(font, shown) / 2, y, color, false);
    }

    /** Window title (with shadow). */
    static void title(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int maxWidth) {
        graphics.text(font, fit(font, text, maxWidth), x, y, titleInk(), true);
    }

    /** Section header: small caps label with a hairline running to the edge. */
    static void section(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int width) {
        String shown = fit(font, text, Math.max(8, width));
        int textWidth = width(font, shown);
        graphics.text(font, shown, x, y, sectionInk(), false);
        if (x + textWidth + 8 < x + width) {
            graphics.horizontalLine(x + textWidth + 6, x + width - 1, y + 4, ruleColor());
        }
    }

    /** Small rounded tag. Returns its width. */
    static int chip(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color) {
        int textWidth = width(font, text);
        int chipWidth = textWidth + 8;
        round(graphics, x, y, chipWidth, 12, 3, (color & 0xFFFFFF) | 0x38000000);
        graphics.text(font, text, x + 4, y + 2, color, false);
        return chipWidth;
    }

    // ---- widgets ---------------------------------------------------------------------------------

    /** Immediate-mode button. For real widgets use {@link StudioButton}. */
    static void button(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height,
                       String label, float active, float hover, boolean enabled) {
        if (!studio()) {
            ClickGuiScreen.drawMenuButton(graphics, font, x, y, width, height, fit(font, label, width - 8), active > 0.5F);
            return;
        }
        control(graphics, x, y, width, height, enabled ? active : 0.0F, enabled ? hover : 0.0F, false);
        labelCentered(graphics, font, label, x + width / 2, y + (height - 8) / 2, width - 8, enabled ? TEXT : DIM);
    }

    /** Switch row: label on the left, pill on the right. {@code on} is a 0..1 blend. */
    static void toggle(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height,
                       String label, float on, float hover) {
        if (!studio()) {
            ClickGuiScreen.drawMenuButton(graphics, font, x, y, width, height, fit(font, label, width - 8), on > 0.5F);
            return;
        }
        control(graphics, x, y, width, height, 0.0F, hover, false);
        int pillW = 18;
        int pillH = 8;
        int pillX = x + width - PAD - pillW;
        int pillY = y + (height - pillH) / 2;
        round(graphics, pillX, pillY, pillW, pillH, 4, GuiMotion.lerpArgb(0xFF2C394A, 0xFF3F8FA0, on));
        int knob = pillX + 1 + Math.round((pillW - pillH) * on);
        round(graphics, knob, pillY + 1, pillH - 2, pillH - 2, 3, GuiMotion.lerpArgb(0xFF8796AB, TEXT, on));
        label(graphics, font, label, x + PAD, y + (height - 8) / 2, Math.max(8, width - PAD * 3 - pillW), TEXT);
    }

    /** Horizontal slider. {@code value} is 0..1. */
    static void slider(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float value, float hover) {
        value = GuiMotion.clamp01(value);
        int trackY = y + (height - 4) / 2;
        round(graphics, x, trackY, width, 4, 2, 0xFF1B2431);
        int filled = Math.max(4, Math.round(width * value));
        round(graphics, x, trackY, Math.min(width, filled), 4, 2, GuiMotion.lerpArgb(0xFF4C9BAE, ACCENT, hover));
        int knobX = x + Math.round((width - 6) * value);
        round(graphics, knobX, y + (height - 10) / 2, 6, 10, 2, GuiMotion.lerpArgb(0xFFD6E2EE, 0xFFFFFFFF, hover));
    }

    /** Background for a text field. The {@link StudioField} widget draws the text on top. */
    static void textField(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float focus) {
        if (!studio()) {
            return;
        }
        surface(graphics, x, y, width, height, RADIUS_CONTROL,
            GuiMotion.lerpArgb(0xFF0F151D, 0xFF131C27, focus), GuiMotion.lerpArgb(0xFF2C394A, 0xFF619DAC, focus));
    }

    /** Thin vertical scrollbar. {@code scroll} is in pixels. Does nothing when everything fits. */
    static void scrollbar(GuiGraphicsExtractor graphics, int x, int y, int height, int contentHeight,
                          int viewHeight, float scroll) {
        if (contentHeight <= viewHeight || height < 8) {
            return;
        }
        int thumb = Math.max(12, Math.round(height * (viewHeight / (float) contentHeight)));
        thumb = Math.min(thumb, height);
        float maxScroll = contentHeight - viewHeight;
        int thumbY = y + Math.round((height - thumb) * GuiMotion.clamp01(scroll / maxScroll));
        round(graphics, x, y, 3, height, 1, 0x40000000);
        round(graphics, x, thumbY, 3, thumb, 1, studio() ? 0xFF4C6578 : muted());
    }

    /** Tooltip clamped inside the screen. Draw it last. */
    static void tooltip(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY,
                        int screenWidth, int screenHeight, String... lines) {
        if (lines == null || lines.length == 0) {
            return;
        }
        int textWidth = 0;
        for (String line : lines) {
            textWidth = Math.max(textWidth, width(font, line));
        }
        int maxWidth = Math.max(40, screenWidth - 8);
        textWidth = Math.min(textWidth, maxWidth - 12);
        int tipWidth = textWidth + 12;
        int tipHeight = lines.length * 10 + 6;
        int tipX = mouseX + 10;
        if (tipX + tipWidth > screenWidth - 4) {
            tipX = mouseX - tipWidth - 8;
        }
        tipX = Math.max(4, Math.min(tipX, screenWidth - tipWidth - 4));
        int tipY = mouseY + 12;
        if (tipY + tipHeight > screenHeight - 4) {
            tipY = mouseY - tipHeight - 6;
        }
        tipY = Math.max(4, Math.min(tipY, screenHeight - tipHeight - 4));
        if (studio()) {
            hud(graphics, tipX, tipY, tipWidth, tipHeight, ACCENT);
        } else {
            ClickGuiScreen.drawStyledPlate(graphics, tipX, tipY, tipWidth, tipHeight, ClickGuiScreen.styleAccent());
        }
        int ink = bodyInk();
        for (int index = 0; index < lines.length; index++) {
            graphics.text(font, fit(font, lines[index], textWidth), tipX + 6, tipY + 4 + index * 10, ink, false);
        }
    }

    static void clip(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.enableScissor(x, y, x + Math.max(0, width), y + Math.max(0, height));
    }

    static void unclip(GuiGraphicsExtractor graphics) {
        graphics.disableScissor();
    }

    static boolean inside(double px, double py, int x, int y, int width, int height) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

    // ---- rounded rectangles ----------------------------------------------------------------------

    /**
     * Body plus a 1px border without stacking translucent colors. Corner geometry is cached per
     * radius, trailing rows that equal the straight edge are folded into the middle strip, and a
     * border that matches the body collapses to a plain {@link #round}.
     */
    private static void surface(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                int radius, int body, int border) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (border == body) {
            round(graphics, x, y, width, height, radius, body);
            return;
        }
        if (width < 3 || height < 3) {
            graphics.fill(x, y, x + width, y + height, body);
            return;
        }
        radius = Math.max(1, Math.min(radius, Math.min(width, height) / 2));
        Corner corner = corner(radius);
        int row = 0;
        for (int band = 0; band < corner.bands; band++) {
            int end = corner.end[band];
            int outer = corner.outer[band];
            int inner = corner.inner[band];
            edgeBand(graphics, x, y + row, y + end, width, outer, inner, body, border);
            edgeBand(graphics, x, y + height - end, y + height - row, width, outer, inner, body, border);
            row = end;
        }
        if (height > corner.rows * 2) {
            int top = y + corner.rows;
            int bottom = y + height - corner.rows;
            graphics.fill(x, top, x + 1, bottom, border);
            graphics.fill(x + 1, top, x + width - 1, bottom, body);
            graphics.fill(x + width - 1, top, x + width, bottom, border);
        }
    }

    private static void edgeBand(GuiGraphicsExtractor graphics, int x, int top, int bottom, int width, int outer,
                                 int inner, int body, int border) {
        if (inner < 0 || inner * 2 >= width) {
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
        if (radius == 0) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }
        Round shape = round(radius);
        int row = 0;
        for (int band = 0; band < shape.bands; band++) {
            int end = shape.end[band];
            int inset = shape.inset[band];
            graphics.fill(x + inset, y + row, x + width - inset, y + end, color);
            graphics.fill(x + inset, y + height - end, x + width - inset, y + height - row, color);
            row = end;
        }
        if (height > shape.rows * 2) {
            graphics.fill(x, y + shape.rows, x + width, y + height - shape.rows, color);
        }
    }

    private static int inset(int radius, int row) {
        double dy = radius - row - 0.5;
        return Math.max(0, (int) Math.round(radius - Math.sqrt(radius * radius - dy * dy)));
    }

    private static Corner corner(int radius) {
        Corner cached = radius < CORNERS.length ? CORNERS[radius] : null;
        if (cached != null) {
            return cached;
        }
        int[] outerRows = new int[radius];
        int[] innerRows = new int[radius];
        for (int row = 0; row < radius; row++) {
            outerRows[row] = inset(radius, row);
            innerRows[row] = row == 0 ? -1 : 1 + inset(radius - 1, row - 1);
        }
        int rows = radius;
        while (rows > 1 && outerRows[rows - 1] == 0 && innerRows[rows - 1] == 1) {
            rows--;
        }
        Corner corner = new Corner();
        corner.rows = rows;
        int[] outer = new int[rows];
        int[] inner = new int[rows];
        int[] end = new int[rows];
        int bands = 0;
        for (int row = 0; row < rows; row++) {
            if (bands > 0 && row > 0 && outer[bands - 1] == outerRows[row] && inner[bands - 1] == innerRows[row]) {
                end[bands - 1] = row + 1;
            } else {
                outer[bands] = outerRows[row];
                inner[bands] = innerRows[row];
                end[bands] = row + 1;
                bands++;
            }
        }
        corner.outer = outer;
        corner.inner = inner;
        corner.end = end;
        corner.bands = bands;
        if (radius < CORNERS.length) {
            CORNERS[radius] = corner;
        }
        return corner;
    }

    private static Round round(int radius) {
        Round cached = radius < ROUNDS.length ? ROUNDS[radius] : null;
        if (cached != null) {
            return cached;
        }
        int[] insets = new int[radius];
        for (int row = 0; row < radius; row++) {
            insets[row] = inset(radius, row);
        }
        int rows = radius;
        while (rows > 0 && insets[rows - 1] == 0) {
            rows--;
        }
        Round shape = new Round();
        shape.rows = rows;
        int[] bandInset = new int[Math.max(1, rows)];
        int[] bandEnd = new int[Math.max(1, rows)];
        int bands = 0;
        for (int row = 0; row < rows; row++) {
            if (bands > 0 && bandInset[bands - 1] == insets[row]) {
                bandEnd[bands - 1] = row + 1;
            } else {
                bandInset[bands] = insets[row];
                bandEnd[bands] = row + 1;
                bands++;
            }
        }
        shape.inset = bandInset;
        shape.end = bandEnd;
        shape.bands = bands;
        if (radius < ROUNDS.length) {
            ROUNDS[radius] = shape;
        }
        return shape;
    }

    private static final class Corner {
        private int rows;
        private int bands;
        private int[] outer;
        private int[] inner;
        private int[] end;
    }

    private static final class Round {
        private int rows;
        private int bands;
        private int[] inset;
        private int[] end;
    }

    private static final class Fit {
        private int full;
        private int limit = -1;
        private String shown = "";
    }
}
