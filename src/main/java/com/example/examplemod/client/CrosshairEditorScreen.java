package com.example.examplemod.client;

import com.example.examplemod.client.module.HudModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Paints a crosshair, one cell at a time, in whatever color is selected. */
public final class CrosshairEditorScreen extends Screen {
    private static final int[] COLORS = {
        0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55,
        0xFF55FFFF, 0xFF5599FF, 0xFFFF55FF, 0xFF111111
    };
    private final HudModule hud;
    private final Screen parent;
    private int brush = COLORS[0];
    private boolean erasing;
    private int gridX;
    private int gridY;
    private int cell;

    public CrosshairEditorScreen(HudModule hud, Screen parent) {
        super(Component.literal("Crosshair"));
        this.hud = hud;
        this.parent = parent;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xE0101418);
        int panel = Math.min(420, this.width - 24);
        int left = (this.width - panel) / 2;
        int top = Math.max(16, (this.height - 360) / 2);
        ClickGuiScreen.paintMenuPlate(graphics, left, top, panel, 340, true);
        graphics.text(this.font, "CROSSHAIR", left + 16, top + 14, ClickGuiScreen.menuInk(true), true);
        graphics.text(this.font, "Left paint  ·  right erase", left + 110, top + 14, 0xFF9FB1C2, false);

        this.cell = Math.max(8, Math.min(16, (panel - 180) / HudModule.CROSSHAIR_GRID));
        int grid = this.cell * HudModule.CROSSHAIR_GRID;
        this.gridX = left + (panel - grid) / 2;
        this.gridY = top + 40;
        graphics.fill(this.gridX - 4, this.gridY - 4, this.gridX + grid + 4, this.gridY + grid + 4, 0xFF101418);
        int[] pixels = this.hud.crosshairPixels();
        int center = HudModule.CROSSHAIR_GRID / 2;
        for (int y = 0; y < HudModule.CROSSHAIR_GRID; y++) {
            for (int x = 0; x < HudModule.CROSSHAIR_GRID; x++) {
                int cellX = this.gridX + x * this.cell;
                int cellY = this.gridY + y * this.cell;
                int color = pixels[y * HudModule.CROSSHAIR_GRID + x];
                int fill = (color >>> 24) == 0 ? ((x + y) % 2 == 0 ? 0xFF1A222C : 0xFF141A22) : (color | 0xFF000000);
                graphics.fill(cellX, cellY, cellX + this.cell - 1, cellY + this.cell - 1, fill);
                if (x == center && y == center && (color >>> 24) == 0) {
                    graphics.fill(cellX + this.cell / 2 - 1, cellY + this.cell / 2 - 1,
                        cellX + this.cell / 2 + 1, cellY + this.cell / 2 + 1, 0x66FFFFFF);
                }
            }
        }

        int paletteY = this.gridY + grid + 16;
        for (int index = 0; index < COLORS.length; index++) {
            int x = left + 16 + index * 28;
            graphics.fill(x, paletteY, x + 22, paletteY + 22, COLORS[index]);
            if (!this.erasing && this.brush == COLORS[index]) {
                graphics.outline(x - 2, paletteY - 2, 26, 26, 0xFFF4F7FB);
            }
        }
        int eraserX = left + 16 + COLORS.length * 28;
        ClickGuiScreen.drawMenuButton(graphics, this.font, eraserX, paletteY, 54, 22, "ERASE", this.erasing);
        ClickGuiScreen.drawMenuButton(graphics, this.font, left + 16, paletteY + 34, 70, 20,
            "PX " + this.hud.getCrosshairPixelScale(), false);
        ClickGuiScreen.drawMenuButton(graphics, this.font, left + 92, paletteY + 34, 80, 20, "CLEAR", false);
        ClickGuiScreen.drawMenuButton(graphics, this.font, left + panel - 96, paletteY + 34, 80, 20, "DONE", true);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.paint(event.x(), event.y(), event.button())) {
            return true;
        }
        int panel = Math.min(420, this.width - 24);
        int left = (this.width - panel) / 2;
        int grid = this.cell * HudModule.CROSSHAIR_GRID;
        int paletteY = this.gridY + grid + 16;
        for (int index = 0; index < COLORS.length; index++) {
            if (inside(event.x(), event.y(), left + 16 + index * 28, paletteY, 22, 22)) {
                this.brush = COLORS[index];
                this.erasing = false;
                return true;
            }
        }
        int eraserX = left + 16 + COLORS.length * 28;
        if (inside(event.x(), event.y(), eraserX, paletteY, 54, 22)) {
            this.erasing = !this.erasing;
            return true;
        }
        if (inside(event.x(), event.y(), left + 16, paletteY + 34, 70, 20)) {
            this.hud.setCrosshairPixelScale(this.hud.getCrosshairPixelScale() % 4 + 1);
            return true;
        }
        if (inside(event.x(), event.y(), left + 92, paletteY + 34, 80, 20)) {
            this.hud.clearCrosshairDrawing();
            return true;
        }
        if (inside(event.x(), event.y(), left + panel - 96, paletteY + 34, 80, 20)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.paint(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.hud.saveSettings();
        this.minecraft.gui.setScreen(this.parent);
    }

    private boolean paint(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            return false;
        }
        if (this.cell <= 0) {
            return false;
        }
        int x = (int) ((mouseX - this.gridX) / this.cell);
        int y = (int) ((mouseY - this.gridY) / this.cell);
        if (x < 0 || y < 0 || x >= HudModule.CROSSHAIR_GRID || y >= HudModule.CROSSHAIR_GRID) {
            return false;
        }
        boolean erase = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT || this.erasing;
        this.hud.setCrosshairPixel(y * HudModule.CROSSHAIR_GRID + x, erase ? 0 : this.brush);
        return true;
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
}
