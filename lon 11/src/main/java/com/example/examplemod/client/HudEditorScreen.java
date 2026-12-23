package com.example.examplemod.client;

import com.example.examplemod.client.render.Canvas;
import com.example.examplemod.client.render.Icon;
import com.example.examplemod.client.render.UiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import static com.example.examplemod.client.module.ModuleManager.*;
import static com.example.examplemod.client.render.Style.*;

public final class HudEditorScreen extends Screen {
    private final ExampleModClient lon;
    private final Screen parent;
    private Hud.Box dragging, selected;
    private float dx, dy, w, h;
    private final GuiMotion.Clock clock = new GuiMotion.Clock();
    private float progress;

    public HudEditorScreen(ExampleModClient lon, Screen parent) {
        super(Component.literal("Edit Lon HUD"));
        this.lon = lon;
        this.parent = parent;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics graphics, int mx, int my, float partial) {}
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void removed() { dragging = null; lon.config.flush(); super.removed(); }
    private float scale() { return UiRenderer.scale(width, height, HUD_STYLE.value("Scale"), false); }
    private float barLeft() { return (w - 480) / 2; }

    @Override public void render(GuiGraphics graphics, int mx, int my, float partial) {
        if (minecraft.player == null || minecraft.level == null) { minecraft.setScreen(null); return; }
        float scale = scale();
        Canvas c = lon.ui().begin(width, height, scale);
        w = c.width; h = c.height;
        float x = mx / scale, y = my / scale;
        progress = GuiMotion.damp(progress, 1, clock.tick(), MOTION.isEnabled() ? .06f : 0);
        c.fill(0, 0, w, h, Canvas.alpha(0x7201070f, progress));
        if (dragging != null) {
            c.fill(w / 2, 0, 1, h, 0x88ffffff);
            c.fill(0, h / 2, w, 1, 0x88ffffff);
        }
        lon.hud.draw(minecraft, c, true, partial);
        Hud.Box over = dragging != null ? dragging : lon.hud.at(x, y);
        int accent = lon.config.color();
        float left = barLeft();
        c.round(left, 14, 480, 48, 12, 0xf510141c);
        c.icon(Icon.HUD, left + 15, 29, 18, accent);
        c.text("HUD", left + 42, 38, 15, TEXT, true);
        com.example.examplemod.client.render.Style.toggle(c, left + 88, 38, HUD_STYLE.isEnabled() ? 1 : 0, accent);
        c.icon(Icon.MINUS, left + 142, 29, 18, SOFT);
        c.center(HUD_STYLE.value("Scale") + "%", left + 193, 38, 14, TEXT, true);
        c.icon(Icon.PLUS, left + 224, 29, 18, SOFT);
        c.round(left + 262, 22, 103, 32, 8, SURFACE);
        c.center("Reset layout", left + 313, 38, 13, TEXT, true);
        c.round(left + 375, 22, 96, 32, 8, accent);
        c.center("Done", left + 423, 38, 14, BASE, true);
        String hint = over == null ? "Drag to move    ·    Right-click to toggle    ·    Scroll to scale"
            : over.widget.name + (over.widget.isEnabled() ? "   ·   Enabled" : "   ·   Hidden") + "    ·    Arrow keys to nudge";
        float hintWidth = c.measure(hint, 14, true) + 26;
        c.round((w - hintWidth) / 2, 71, hintWidth, 33, 9, 0xe510141c);
        c.center(hint, w / 2, 87, 14, TEXT, true);
        lon.ui().submit(graphics, c, scale);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        float x = (float) event.x() / scale(), y = (float) event.y() / scale();
        float local = x - barLeft();
        if (y >= 14 && y <= 62 && local >= 0 && local < 480) {
            if (local < 129) { HUD_STYLE.toggle(); lon.config.changed(); }
            else if (local < 171) resizeHud(-1);
            else if (local >= 215 && local < 252) resizeHud(1);
            else if (local >= 262 && local < 365) lon.config.resetPositions();
            else if (local >= 375) onClose();
            return true;
        }
        selected = lon.hud.at(x, y);
        if (selected == null) return true;
        if (event.button() == 1) { com.example.examplemod.client.module.ModuleManager.toggle(selected.widget); lon.config.changed(); }
        else if (event.button() == 0) { dragging = selected; dx = x - selected.x; dy = y - selected.y; }
        return true;
    }
    private void position(Hud.Box b, float x, float y) {
        lon.config.position(b.widget, x / Math.max(1, w - b.w), y / Math.max(1, h - b.h));
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (dragging == null) return true;
        float x = (float) event.x() / scale() - dx, y = (float) event.y() / scale() - dy;
        float cx = (w - dragging.w) / 2, cy = (h - dragging.h) / 2;
        if (Math.abs(x - cx) < 6) x = cx;
        if (Math.abs(y - cy) < 6) y = cy;
        position(dragging, x, y);
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) { dragging = null; return true; }
    private void resizeHud(int direction) { HUD_STYLE.setting("Scale").advance(direction); lon.config.changed(); }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical != 0 && dragging == null) resizeHud(vertical > 0 ? 1 : -1);
        return true;
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (e.key() == GLFW.GLFW_KEY_ESCAPE || e.key() == GLFW.GLFW_KEY_ENTER) onClose();
        else if (e.key() == GLFW.GLFW_KEY_RIGHT_ALT) minecraft.setScreen(null);
        else if (selected != null) {
            int n = (e.modifiers() & GLFW.GLFW_MOD_SHIFT) != 0 ? 5 : 1;
            switch (e.key()) {
                case GLFW.GLFW_KEY_LEFT -> position(selected, selected.x - n, selected.y);
                case GLFW.GLFW_KEY_RIGHT -> position(selected, selected.x + n, selected.y);
                case GLFW.GLFW_KEY_UP -> position(selected, selected.x, selected.y - n);
                case GLFW.GLFW_KEY_DOWN -> position(selected, selected.x, selected.y + n);
                case GLFW.GLFW_KEY_SPACE -> { com.example.examplemod.client.module.ModuleManager.toggle(selected.widget); lon.config.changed(); }
            }
        }
        return true;
    }
}
