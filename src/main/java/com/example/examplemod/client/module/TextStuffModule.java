package com.example.examplemod.client.module;

import com.example.examplemod.client.ClickGuiScreen;
import com.example.examplemod.client.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * On-screen lines for a stream: custom text, a color per line, and emoji.
 * Inline codes: {@code &0}–{@code &f} and {@code &l &n &m &r}, plus {@code &#RRGGBB}.
 * Shortcodes such as {@code :heart:} become the matching symbol.
 */
public final class TextStuffModule extends Module {

    public static final int MAX_LINES = 8;
    public static final int MAX_TEXT = 96;
    public static final String[] EMOJIS = {
        "★", "♥", "☺", "☠", "⚡", "✦", "◆", "●", "▲", "✓", "✕", "☀"
    };
    public static final int[] PALETTE = {
        0xFFFFFFFF, 0xFFAAAAAA, 0xFF555555, 0xFF000000,
        0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55,
        0xFF55FFFF, 0xFF5555FF, 0xFFFF55FF, 0xFFE8D5A3
    };

    private static final String[][] SHORTCODES = {
        {":star:", "★"}, {":heart:", "♥"}, {":smile:", "☺"}, {":skull:", "☠"},
        {":bolt:", "⚡"}, {":spark:", "✦"}, {":diamond:", "◆"}, {":dot:", "●"},
        {":up:", "▲"}, {":check:", "✓"}, {":cross:", "✕"}, {":sun:", "☀"}
    };
    private static final int[] FORMAT_COLORS = {
        0xFF000000, 0xFF0000AA, 0xFF00AA00, 0xFF00AAAA,
        0xFFAA0000, 0xFFAA00AA, 0xFFFFAA00, 0xFFAAAAAA,
        0xFF555555, 0xFF5555FF, 0xFF55FF55, 0xFF55FFFF,
        0xFFFF5555, 0xFFFF55FF, 0xFFFFFF55, 0xFFFFFFFF
    };

    private final List<Line> lines = new ArrayList<>();
    private int selected;
    private static final int LEGACY_DEFAULT_X = 14;
    private static final int LEGACY_DEFAULT_Y = 14;

    private int x = readInt("text_stuff_x", -1);
    private int y = readInt("text_stuff_y", -1);
    private float scale = readFloat("text_stuff_scale", 1.0F);
    private boolean shadow = readBoolean("text_stuff_shadow", true);
    private boolean plate = readBoolean("text_stuff_plate", true);
    private boolean placed = resolvePlaced();

    public TextStuffModule() {
        super("TEXT&STUFF", -1, Category.STREAMING);
        int count = readInt("text_stuff_count", 0);
        for (int index = 0; index < count && this.lines.size() < MAX_LINES; index++) {
            String text = getSavedSetting("text_stuff_line_" + index);
            this.lines.add(new Line(text == null ? "" : text, readInt("text_stuff_color_" + index, 0xFFFFFFFF)));
        }
        if (this.lines.isEmpty()) {
            this.lines.add(new Line("★ LIVE", 0xFFFF5555));
        }
        this.selected = 0;
    }

    public int getLineCount() {
        return this.lines.size();
    }

    public int getSelected() {
        return this.selected;
    }

    public void select(int index) {
        this.selected = Math.max(0, Math.min(index, this.lines.size() - 1));
    }

    public String getText() {
        return this.lines.get(this.selected).text;
    }

    public void setText(String value) {
        String next = value == null ? "" : value.replace("\r", "").replace("\n", "");
        if (next.length() > MAX_TEXT) {
            next = next.substring(0, MAX_TEXT);
        }
        this.lines.get(this.selected).text = next;
        saveSetting("text_stuff_count", Integer.toString(this.lines.size()));
        saveSetting("text_stuff_line_" + this.selected, next);
    }

    public int getColor() {
        return this.lines.get(this.selected).color;
    }

    public void setColor(int color) {
        this.lines.get(this.selected).color = 0xFF000000 | (color & 0x00FFFFFF);
        saveSetting("text_stuff_color_" + this.selected, Integer.toString(this.lines.get(this.selected).color));
    }

    public void addLine() {
        if (this.lines.size() >= MAX_LINES) {
            return;
        }
        this.lines.add(new Line("NEW LINE", 0xFFFFFFFF));
        this.selected = this.lines.size() - 1;
        this.saveLines();
    }

    public void removeLine() {
        if (this.lines.size() <= 1) {
            this.lines.get(0).text = "";
        } else {
            this.lines.remove(this.selected);
            this.selected = Math.max(0, Math.min(this.selected, this.lines.size() - 1));
        }
        this.saveLines();
    }

    public boolean hasShadow() {
        return this.shadow;
    }

    public boolean hasPlate() {
        return this.plate;
    }

    public void toggleShadow() {
        this.shadow = !this.shadow;
        saveSetting("text_stuff_shadow", Boolean.toString(this.shadow));
    }

    public void togglePlate() {
        this.plate = !this.plate;
        saveSetting("text_stuff_plate", Boolean.toString(this.plate));
    }

    public float getScale() {
        return this.scale;
    }

    public int getX() {
        return this.placed ? this.x : Math.max(0, this.x < 0 ? HudLayout.MARGIN : this.x);
    }

    public int getY() {
        return this.placed ? this.y : Math.max(0, this.y < 0 ? HudLayout.MARGIN : this.y);
    }

    public void setPosition(int x, int y) {
        this.x = Math.max(0, x);
        this.y = Math.max(0, y);
        this.placed = true;
    }

    private boolean atDefault() {
        return !this.placed;
    }

    private boolean resolvePlaced() {
        String flag = getSavedSetting("text_stuff_placed");
        if (flag != null) {
            return Boolean.parseBoolean(flag);
        }
        // Legacy saves that still sit on the old hard-coded corner stay auto-anchored.
        return this.x >= 0 && this.y >= 0
            && !(this.x == LEGACY_DEFAULT_X && this.y == LEGACY_DEFAULT_Y);
    }

    public void setScale(float scale) {
        this.scale = Math.max(0.5F, Math.min(4.0F, scale));
    }

    public void saveLayout() {
        saveSetting("text_stuff_x", Integer.toString(this.x));
        saveSetting("text_stuff_y", Integer.toString(this.y));
        saveSetting("text_stuff_scale", Float.toString(this.scale));
        saveSetting("text_stuff_placed", Boolean.toString(this.placed));
    }

    public int getScaledWidth(Font font) {
        return Math.max(1, Math.round(this.layoutWidth(font) * this.scale));
    }

    public int getScaledHeight(Font font) {
        return Math.max(1, Math.round(this.layoutHeight(font) * this.scale));
    }

    public void render(GuiGraphicsExtractor graphics) {
        this.render(graphics, false);
    }

    /** The editor preview is drawn even while the module is off so it can be placed. */
    public void render(GuiGraphicsExtractor graphics, boolean editorPreview) {
        Minecraft client = Minecraft.getInstance();
        if (!editorPreview && !this.isEnabled()) {
            return;
        }
        if (!editorPreview && client.gui.screen() instanceof ClickGuiScreen) {
            return;
        }
        Font font = client.font;
        int drawX;
        int drawY;
        int scaledW = this.getScaledWidth(font);
        int scaledH = this.getScaledHeight(font);
        if (this.atDefault() && !editorPreview) {
            if (!HudLayout.claim(HudLayout.TEXT_STUFF, scaledW, scaledH)) {
                return;
            }
            drawX = HudLayout.x(HudLayout.TEXT_STUFF);
            drawY = HudLayout.y(HudLayout.TEXT_STUFF);
        } else {
            drawX = this.getX();
            drawY = this.getY();
            if (!editorPreview && this.placed) {
                HudLayout.obstacle(drawX, drawY, scaledW, scaledH);
            }
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(this.scale, this.scale);
        this.drawBlock(graphics, font, 0, 0);
        graphics.pose().popMatrix();
    }

    /** Unscaled preview of every line, used inside the module settings. */
    public void drawPreview(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        this.drawBlock(graphics, font, x, y);
    }

    private void drawBlock(GuiGraphicsExtractor graphics, Font font, int originX, int originY) {
        int width = this.layoutWidth(font);
        int height = this.layoutHeight(font);
        int textX = originX + (this.plate ? 4 : 0);
        int textY = originY + (this.plate ? 3 : 0);
        if (this.plate) {
            HudLayout.plate(graphics, originX, originY, width, height, this.getColor());
        }
        int cursorY = textY;
        boolean any = false;
        for (Line line : this.lines) {
            String expanded = expand(line.text);
            if (stripCodes(expanded).isEmpty()) {
                continue;
            }
            any = true;
            this.walk(graphics, font, expanded, textX, cursorY, line.color, this.shadow, true);
            cursorY += font.lineHeight + 2;
        }
        if (!any) {
            graphics.text(font, "TEXT", textX, textY, 0xFFFFFFFF, true);
        }
    }

    private int layoutWidth(Font font) {
        int max = 0;
        boolean any = false;
        for (Line line : this.lines) {
            String expanded = expand(line.text);
            if (stripCodes(expanded).isEmpty()) {
                continue;
            }
            any = true;
            max = Math.max(max, this.walk(null, font, expanded, 0, 0, line.color, false, false));
        }
        if (!any) {
            max = font.width("TEXT");
        }
        return max + (this.plate ? 8 : 0);
    }

    private int layoutHeight(Font font) {
        int rows = 0;
        for (Line line : this.lines) {
            if (!stripCodes(expand(line.text)).isEmpty()) {
                rows++;
            }
        }
        if (rows == 0) {
            rows = 1;
        }
        int block = rows * font.lineHeight + (rows - 1) * 2;
        return block + (this.plate ? 6 : 0);
    }

    private void saveLines() {
        saveSetting("text_stuff_count", Integer.toString(this.lines.size()));
        for (int index = 0; index < MAX_LINES; index++) {
            if (index < this.lines.size()) {
                saveSetting("text_stuff_line_" + index, this.lines.get(index).text);
                saveSetting("text_stuff_color_" + index, Integer.toString(this.lines.get(index).color));
            } else {
                saveSetting("text_stuff_line_" + index, "");
            }
        }
    }

    private static String expand(String text) {
        String expanded = text;
        for (String[] pair : SHORTCODES) {
            if (expanded.toLowerCase(java.util.Locale.ROOT).contains(pair[0])) {
                expanded = expanded.replaceAll("(?i)" + java.util.regex.Pattern.quote(pair[0]), pair[1]);
            }
        }
        return expanded;
    }

    private static String stripCodes(String text) {
        StringBuilder plain = new StringBuilder();
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if ((current == '&' || current == '§') && index + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(index + 1));
                if (code == '#' && index + 7 < text.length() && isHex(text, index + 2, 6)) {
                    index += 7;
                    continue;
                }
                if (formatIndex(code) >= 0 || code == 'l' || code == 'n' || code == 'm' || code == 'r' || code == 'o') {
                    index++;
                    continue;
                }
            }
            plain.append(current);
        }
        return plain.toString().trim();
    }

    /** Returns the drawn width. When {@code draw} is false, nothing is painted. */
    private int walk(GuiGraphicsExtractor graphics, Font font, String text, int x, int y,
                     int baseColor, boolean shadow, boolean draw) {
        int color = baseColor;
        boolean bold = false;
        boolean underline = false;
        boolean strike = false;
        int cursor = x;
        StringBuilder run = new StringBuilder();
        for (int index = 0; index < text.length(); index++) {
            char current = text.charAt(index);
            if ((current == '&' || current == '§') && index + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(index + 1));
                if (code == '#' && index + 7 < text.length() && isHex(text, index + 2, 6)) {
                    cursor = this.flush(graphics, font, run, cursor, y, color, bold, underline, strike, shadow, draw);
                    color = 0xFF000000 | Integer.parseInt(text.substring(index + 2, index + 8), 16);
                    bold = false;
                    underline = false;
                    strike = false;
                    index += 7;
                    continue;
                }
                int format = formatIndex(code);
                if (format >= 0 || code == 'l' || code == 'n' || code == 'm' || code == 'r' || code == 'o') {
                    cursor = this.flush(graphics, font, run, cursor, y, color, bold, underline, strike, shadow, draw);
                    if (format >= 0) {
                        color = FORMAT_COLORS[format];
                        bold = false;
                        underline = false;
                        strike = false;
                    } else if (code == 'l') {
                        bold = true;
                    } else if (code == 'n') {
                        underline = true;
                    } else if (code == 'm') {
                        strike = true;
                    } else if (code == 'r') {
                        color = baseColor;
                        bold = false;
                        underline = false;
                        strike = false;
                    }
                    index++;
                    continue;
                }
            }
            run.append(current);
        }
        return this.flush(graphics, font, run, cursor, y, color, bold, underline, strike, shadow, draw) - x;
    }

    private int flush(GuiGraphicsExtractor graphics, Font font, StringBuilder run, int cursor, int y,
                      int color, boolean bold, boolean underline, boolean strike, boolean shadow, boolean draw) {
        if (run.isEmpty()) {
            return cursor;
        }
        String piece = run.toString();
        run.setLength(0);
        int width = font.width(piece) + (bold ? 1 : 0);
        if (draw) {
            graphics.text(font, piece, cursor, y, color, shadow);
            if (bold) {
                graphics.text(font, piece, cursor + 1, y, color, false);
            }
            if (underline) {
                graphics.horizontalLine(cursor, cursor + width - 1, y + font.lineHeight - 1, color);
            }
            if (strike) {
                graphics.horizontalLine(cursor, cursor + width - 1, y + font.lineHeight / 2, color);
            }
        }
        return cursor + width;
    }

    private static int formatIndex(char code) {
        if (code >= '0' && code <= '9') {
            return code - '0';
        }
        if (code >= 'a' && code <= 'f') {
            return code - 'a' + 10;
        }
        return -1;
    }

    private static boolean isHex(String text, int start, int length) {
        for (int index = start; index < start + length; index++) {
            char current = text.charAt(index);
            boolean digit = current >= '0' && current <= '9';
            boolean lower = current >= 'a' && current <= 'f';
            boolean upper = current >= 'A' && current <= 'F';
            if (!digit && !lower && !upper) {
                return false;
            }
        }
        return true;
    }

    private static boolean readBoolean(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int readInt(String key, int fallback) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static float readFloat(String key, float fallback) {
        try {
            String value = getSavedSetting(key);
            return value == null ? fallback : Float.parseFloat(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static final class Line {
        private String text;
        private int color;

        private Line(String text, int color) {
            this.text = text;
            this.color = color;
        }
    }
}
