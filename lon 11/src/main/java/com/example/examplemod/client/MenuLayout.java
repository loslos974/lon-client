package com.example.examplemod.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/** Saved title-screen button positions, edited by dragging while EDIT UI is on. */
public final class MenuLayout {
    private static final Map<String, float[]> PLACED = new HashMap<>();
    private static boolean editing;
    private static AbstractWidget dragging;
    private static String draggingId = "";
    private static double grabX;
    private static double grabY;
    private static boolean dirty;

    static {
        load();
    }

    private MenuLayout() {
    }

    public static boolean isEditing() {
        return editing;
    }

    public static void toggleEditing() {
        editing = !editing;
        if (!editing) {
            dragging = null;
            store();
        }
    }

    public static void clear() {
        PLACED.clear();
        dragging = null;
        dirty = false;
        Path path = path();
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    public static void apply(Screen screen) {
        if (screen == null || PLACED.isEmpty()) {
            return;
        }
        int plain = 0;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget widget) || isControl(widget)) {
                continue;
            }
            String id = identity(widget, plain);
            if (unnamed(widget)) {
                plain++;
            }
            float[] at = PLACED.get(id);
            if (at == null) {
                continue;
            }
            place(screen, widget, at[0], at[1]);
        }
    }

    public static boolean onClick(Screen screen, MouseButtonEvent event) {
        if (!editing || event.button() != 0) {
            return false;
        }
        AbstractWidget hit = top(screen, event.x(), event.y());
        if (hit == null || isControl(hit)) {
            return false;
        }
        dragging = hit;
        draggingId = idOf(screen, hit);
        grabX = event.x() - hit.getX();
        grabY = event.y() - hit.getY();
        return true;
    }

    public static boolean onDrag(Screen screen, double mouseX, double mouseY) {
        if (!editing || dragging == null || draggingId.isEmpty()) {
            return false;
        }
        int x = (int) Math.round(mouseX - grabX);
        int y = (int) Math.round(mouseY - grabY);
        int[] snapped = snap(screen, dragging, x, y);
        x = snapped[0];
        y = snapped[1];
        int maxX = Math.max(0, screen.width - dragging.getWidth());
        int maxY = Math.max(0, screen.height - dragging.getHeight());
        if (x < 164 && y < 30) y=30;
        x = Math.max(0, Math.min(maxX, x));
        y = Math.max(0, Math.min(maxY, y));
        dragging.setX(x);
        dragging.setY(y);
        if (screen.width > 0 && screen.height > 0) {
            PLACED.put(draggingId, new float[] {x / (float) screen.width, y / (float) screen.height});
            dirty = true;
        }
        return true;
    }

    public static void onRelease() {
        dragging = null;
        draggingId = "";
        store();
    }

    public static void draw(GuiGraphics graphics, Screen screen, Font font) {
        if (!editing) {
            return;
        }
        int plain = 0;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget widget) || isControl(widget)) {
                continue;
            }
            boolean held = widget == dragging;
            if (unnamed(widget)) {
                plain++;
            }
            int x = widget.getX();
            int y = widget.getY();
            int width = widget.getWidth();
            int height = widget.getHeight();
            graphics.renderOutline(x - (held ? 2 : 1), y - (held ? 2 : 1), width + (held ? 4 : 2), height + (held ? 4 : 2),
                held ? 0xFFFFC96F : 0xAA7FD8EA);
            if (held) {
                drawGuides(graphics, screen, widget);
            }
        }
        String hint = "Drag a button. It lines up with the others. DONE keeps the layout.";
        graphics.drawString(font, hint, 8, screen.height - 14, 0xFFE7F6FF, true);
    }

    private static final int SNAP = 8;

    /** Pulls the dragged button onto a neighbor's edge or center when it is close. */
    private static int[] snap(Screen screen, AbstractWidget moving, int x, int y) {
        int width = moving.getWidth();
        int height = moving.getHeight();
        int snapX = x;
        int snapY = y;
        int bestX = SNAP + 1;
        int bestY = SNAP + 1;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget other) || other == moving || !other.visible || isControl(other)) {
                continue;
            }
            int[] theirsX = {other.getX(), other.getX() + other.getWidth() / 2, other.getX() + other.getWidth()};
            int[] mineX = {0, width / 2, width};
            for (int edge : theirsX) {
                for (int mine : mineX) {
                    int distance = Math.abs(x + mine - edge);
                    if (distance <= SNAP && distance < bestX) {
                        bestX = distance;
                        snapX = edge - mine;
                    }
                }
            }
            int[] theirsY = {other.getY(), other.getY() + other.getHeight() / 2, other.getY() + other.getHeight()};
            int[] mineY = {0, height / 2, height};
            for (int edge : theirsY) {
                for (int mine : mineY) {
                    int distance = Math.abs(y + mine - edge);
                    if (distance <= SNAP && distance < bestY) {
                        bestY = distance;
                        snapY = edge - mine;
                    }
                }
            }
        }
        return new int[] {snapX, snapY};
    }

    private static void drawGuides(GuiGraphics graphics, Screen screen, AbstractWidget moving) {
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget other) || other == moving || !other.visible || isControl(other)) {
                continue;
            }
            if (other.getX() == moving.getX() || other.getX() + other.getWidth() == moving.getX() + moving.getWidth()
                || other.getX() + other.getWidth() / 2 == moving.getX() + moving.getWidth() / 2) {
                int lineX = other.getX() == moving.getX() ? moving.getX()
                    : other.getX() + other.getWidth() == moving.getX() + moving.getWidth()
                        ? moving.getX() + moving.getWidth() : moving.getX() + moving.getWidth() / 2;
                int top = Math.min(other.getY(), moving.getY());
                int bottom = Math.max(other.getY() + other.getHeight(), moving.getY() + moving.getHeight());
                graphics.fill(lineX, top, lineX + 1, bottom, 0xCCFFC96F);
            }
            if (other.getY() == moving.getY() || other.getY() + other.getHeight() == moving.getY() + moving.getHeight()
                || other.getY() + other.getHeight() / 2 == moving.getY() + moving.getHeight() / 2) {
                int lineY = other.getY() == moving.getY() ? moving.getY()
                    : other.getY() + other.getHeight() == moving.getY() + moving.getHeight()
                        ? moving.getY() + moving.getHeight() : moving.getY() + moving.getHeight() / 2;
                int left = Math.min(other.getX(), moving.getX());
                int right = Math.max(other.getX() + other.getWidth(), moving.getX() + moving.getWidth());
                graphics.fill(left, lineY, right, lineY + 1, 0xCCFFC96F);
            }
        }
    }

    private static void place(Screen screen, AbstractWidget widget, float xFraction, float yFraction) {
        int x = Math.round(xFraction * screen.width);
        int y = Math.round(yFraction * screen.height);
        int maxX = Math.max(0, screen.width - widget.getWidth());
        int maxY = Math.max(0, screen.height - widget.getHeight());
        widget.setX(Math.max(0, Math.min(maxX, x)));
        widget.setY(Math.max(0, Math.min(maxY, y)));
    }

    private static AbstractWidget top(Screen screen, double mouseX, double mouseY) {
        List<? extends GuiEventListener> children = screen.children();
        for (int index = children.size() - 1; index >= 0; index--) {
            GuiEventListener child = children.get(index);
            if (!(child instanceof AbstractWidget widget) || !widget.visible) {
                continue;
            }
            if (mouseX >= widget.getX() && mouseX < widget.getX() + widget.getWidth()
                && mouseY >= widget.getY() && mouseY < widget.getY() + widget.getHeight()) {
                return widget;
            }
        }
        return null;
    }

    private static String idOf(Screen screen, AbstractWidget target) {
        int plain = 0;
        for (GuiEventListener child : screen.children()) {
            if (!(child instanceof AbstractWidget widget) || isControl(widget)) {
                continue;
            }
            String id = identity(widget, plain);
            if (widget == target) {
                return id;
            }
            if (unnamed(widget)) {
                plain++;
            }
        }
        return "";
    }

    private static String identity(AbstractWidget widget, int plainIndex) {
        if (widget instanceof Button button) {
            String text = button.getMessage().getString().trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        return "widget" + plainIndex;
    }

    private static boolean unnamed(AbstractWidget widget) {
        return !(widget instanceof Button button) || button.getMessage().getString().isBlank();
    }

    private static boolean isControl(AbstractWidget widget) {
        if (!(widget instanceof Button button)) {
            return false;
        }
        String text = button.getMessage().getString().trim();
        return text.equals("EDIT UI") || text.equals("DONE") || text.equals("RESET") || text.equals("ACCOUNTS");
    }

    private static void load() {
        Path path = path();
        if (!Files.isRegularFile(path)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        } catch (IOException ignored) {
            return;
        }
        for (String key : properties.stringPropertyNames()) {
            String[] parts = properties.getProperty(key, "").split(",");
            if (parts.length != 2) {
                continue;
            }
            try {
                PLACED.put(key, new float[] {Float.parseFloat(parts[0]), Float.parseFloat(parts[1])});
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private static void store() {
        if (!dirty) {
            return;
        }
        dirty = false;
        Properties properties = new Properties();
        for (Map.Entry<String, float[]> entry : PLACED.entrySet()) {
            float[] at = entry.getValue();
            properties.setProperty(entry.getKey(), String.format(Locale.ROOT, "%.5f,%.5f", at[0], at[1]));
        }
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream output = Files.newOutputStream(path)) {
                properties.store(output, "Title screen button layout");
            }
        } catch (IOException ignored) {
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("lon11-title.properties");
    }
}
