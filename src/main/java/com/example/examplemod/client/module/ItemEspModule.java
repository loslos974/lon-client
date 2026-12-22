package com.example.examplemod.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.item.ItemEntity;

/** Outlines items sitting on the ground. */
public final class ItemEspModule extends Module {
    private int color = readColor();

    public ItemEspModule() {
        super("ITEM ESP", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.VISUAL);
    }

    public int getColor() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = 0xFF000000 | (color & 0x00FFFFFF);
        saveSetting("item_esp_color", Integer.toHexString(this.color));
    }

    @Override
    public void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (!this.isEnabled() || client.level == null || client.player == null) {
            return;
        }
        int drawn = 0;
        GizmoStyle style = null;
        double rangeSq = com.example.examplemod.client.PerfGate.entityRangeSq(48.0);
        for (var entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item) || !item.isAlive()) {
                continue;
            }
            if (item.distanceToSqr(client.player) > rangeSq) {
                continue;
            }
            if (style == null) {
                style = GizmoStyle.stroke(this.color, 1.5F);
            }
            Gizmos.cuboid(item.getBoundingBox(), style).setAlwaysOnTop();
            if (++drawn >= 80) {
                return;
            }
        }
    }

    @Override
    public String panelNote() {
        return "Dropped items get an outline. The chips below pick the color.";
    }

    private static int readColor() {
        String value = getSavedSetting("item_esp_color");
        if (value == null) {
            return 0xFF75DDEE;
        }
        try {
            return 0xFF000000 | (int) Long.parseLong(value, 16);
        } catch (NumberFormatException ignored) {
            return 0xFF75DDEE;
        }
    }
}
