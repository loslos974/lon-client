package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** Lets you walk while a chest or your inventory is open. */
public final class InventoryMoveModule extends Module {
    private boolean lookOnly = readBool("inv_move_look_only", true);
    private double lastX;
    private double lastY;
    private boolean hasLast;

    public InventoryMoveModule() {
        super("INVENTORY MOVE", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
    }

    public boolean isLookOnly() {
        return this.lookOnly;
    }

    public void toggleLookOnly() {
        this.lookOnly = !this.lookOnly;
        this.hasLast = false;
        saveSetting("inv_move_look_only", Boolean.toString(this.lookOnly));
    }

    /** When look-only is off, moving the cursor also turns you. Clicks still hit the inventory. */
    public void tick(Minecraft client) {
        if (!this.isEnabled() || this.lookOnly || client.player == null || client.getWindow() == null
            || !(client.gui.screen() instanceof AbstractContainerScreen<?>)) {
            this.hasLast = false;
            return;
        }
        double x = client.mouseHandler.xpos();
        double y = client.mouseHandler.ypos();
        if (!this.hasLast) {
            this.lastX = x;
            this.lastY = y;
            this.hasLast = true;
            return;
        }
        double dx = x - this.lastX;
        double dy = y - this.lastY;
        this.lastX = x;
        this.lastY = y;
        if (dx == 0.0 && dy == 0.0) {
            return;
        }
        double sensitivity = client.options.sensitivity().get() * 0.6 + 0.2;
        double scale = sensitivity * sensitivity * sensitivity * 8.0 * 0.15;
        client.player.turn(dx * scale, dy * scale);
    }

    @Override
    public String panelNote() {
        return "WASD keeps working in chests. Look only leaves the cursor on the slots.";
    }

    private static boolean readBool(String key, boolean fallback) {
        String value = getSavedSetting(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }
}
