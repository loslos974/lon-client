package com.example.examplemod.client;

import com.example.examplemod.client.module.WaypointModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Names a new waypoint and picks its color and size before it is saved. */
public final class WaypointCreateScreen extends Screen {
    private final Screen parent;
    private final int blockX;
    private final int blockY;
    private final int blockZ;
    private final String dimension;
    private EditBox nameBox;
    private int colorIndex;
    private int size = 1;

    public WaypointCreateScreen(Screen parent, int blockX, int blockY, int blockZ, String dimension, int suggested) {
        super(Component.literal("New waypoint"));
        this.parent = parent;
        this.blockX = blockX;
        this.blockY = blockY;
        this.blockZ = blockZ;
        this.dimension = dimension == null ? "" : dimension;
        this.colorIndex = Math.floorMod(suggested, WaypointModule.colors().length);
    }

    @Override
    protected void init() {
        int left = this.panelX();
        int top = this.panelY();
        this.nameBox = new EditBox(this.font, left + 16, top + 62, 280, 18, Component.literal("Name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setValue("Waypoint " + (WaypointModule.markers().size() + 1));
        this.addRenderableWidget(this.nameBox);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        StudioUi.scrim(graphics, this.width, this.height, 1.0F);
        int left = this.panelX();
        int top = this.panelY();
        StudioUi.window(graphics, left, top, 320, 228, 1.0F);
        StudioUi.title(graphics, this.font, "NEW WAYPOINT", left + 16, top + 14, 288);
        StudioUi.rule(graphics, left + StudioUi.PAD, left + 320 - StudioUi.PAD, top + StudioUi.TITLE_H);
        StudioUi.label(graphics, this.font, this.blockX + "  " + this.blockY + "  " + this.blockZ, left + 16, top + 32, 288, StudioUi.muted());
        StudioUi.section(graphics, this.font, "NAME", left + 16, top + 48, 288);
        int[] colors = WaypointModule.colors();
        for (int index = 0; index < colors.length; index++) {
            int x = left + 16 + index * 36;
            StudioUi.round(graphics, x, top + 92, 28, 20, 3, colors[index]);
            if (index == this.colorIndex) {
                graphics.outline(x - 2, top + 90, 32, 24, StudioUi.TEXT);
            }
        }
        StudioUi.label(graphics, this.font, "SIZE  " + this.size, left + 16, top + 132, 288, StudioUi.bodyInk());
        StudioUi.button(graphics, this.font, left + 16, top + 150, 36, StudioUi.CONTROL_H, "-", 0.0F, 0.0F, true);
        StudioUi.button(graphics, this.font, left + 56, top + 150, 36, StudioUi.CONTROL_H, "+", 0.0F, 0.0F, true);
        StudioUi.button(graphics, this.font, left + 16, top + 184, 130, StudioUi.CONTROL_H, "PLACE", 1.0F, 0.0F, true);
        StudioUi.button(graphics, this.font, left + 154, top + 184, 130, StudioUi.CONTROL_H, "CANCEL", 0.0F, 0.0F, true);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        int left = this.panelX();
        int top = this.panelY();
        int[] colors = WaypointModule.colors();
        for (int index = 0; index < colors.length; index++) {
            if (inside(event.x(), event.y(), left + 16 + index * 36, top + 92, 28, 20)) {
                this.colorIndex = index;
                return true;
            }
        }
        if (inside(event.x(), event.y(), left + 16, top + 150, 36, StudioUi.CONTROL_H)) {
            this.size = Math.max(1, this.size - 1);
            return true;
        }
        if (inside(event.x(), event.y(), left + 56, top + 150, 36, StudioUi.CONTROL_H)) {
            this.size = Math.min(4, this.size + 1);
            return true;
        }
        if (inside(event.x(), event.y(), left + 16, top + 184, 130, StudioUi.CONTROL_H)) {
            this.place();
            return true;
        }
        if (inside(event.x(), event.y(), left + 154, top + 184, 130, StudioUi.CONTROL_H)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            this.place();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    private void place() {
        String name = this.nameBox == null ? "" : this.nameBox.getValue().trim();
        if (name.isEmpty()) {
            name = "Waypoint";
        }
        int color = WaypointModule.colors()[this.colorIndex];
        WaypointModule.place(name, color, this.size, this.blockX, this.blockY, this.blockZ, this.dimension);
        this.onClose();
    }

    private int panelX() {
        return Math.max(12, (this.width - 320) / 2);
    }

    private int panelY() {
        return Math.max(12, (this.height - 228) / 2);
    }

    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
}
