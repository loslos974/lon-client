package com.example.examplemod.client.module;

import org.lwjgl.glfw.GLFW;

/** A configurable hold/toggle style zoom effect applied to the camera FOV. */
public final class ZoomModule extends Module {

    private int zoomAmount = 6;
    private float currentScale = 1.0F;
    private long lastScaleUpdateNanos = System.nanoTime();

    public ZoomModule() {
        super("ZOOM", GLFW.GLFW_KEY_C);
        try {
            this.zoomAmount = Math.max(2, Math.min(16, Integer.parseInt(getSavedSetting("zoom_amount"))));
        } catch (NumberFormatException ignored) {
        }
    }

    public int getZoomAmount() {
        return this.zoomAmount;
    }

    public void setZoomAmount(int zoomAmount) {
        this.zoomAmount = Math.max(2, Math.min(16, zoomAmount));
    }

    /** Positive zooms in. Used by the scroll wheel while zoom is on. */
    public void scroll(int direction) {
        this.setZoomAmount(this.zoomAmount + direction);
        this.saveSettings();
    }

    public void saveSettings() {
        saveSetting("zoom_amount", Integer.toString(this.zoomAmount));
    }

    public float getCurrentScale() {
        long now = System.nanoTime();
        float elapsed = Math.max(0.0F, Math.min(0.05F,
            (now - this.lastScaleUpdateNanos) / 1_000_000_000.0F));
        this.lastScaleUpdateNanos = now;

        float target = this.isEnabled() ? this.zoomAmount : 1.0F;
        // Exponential easing makes the same smooth transition at every frame rate.
        this.currentScale += (target - this.currentScale) * (1.0F - (float) Math.exp(-elapsed * 15.0F));
        if (Math.abs(target - this.currentScale) < 0.001F) {
            this.currentScale = target;
        }
        return this.currentScale;
    }
}
