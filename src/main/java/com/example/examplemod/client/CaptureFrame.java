package com.example.examplemod.client;

import com.example.examplemod.client.module.ModuleManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/**
 * While Hide From Medal is on, the frame Medal captures is the world from before client drawings.
 * The picture you see, including menus, is shown on a window Medal's capture skips.
 */
public final class CaptureFrame {

    private static GpuTexture worldCopy;
    private static boolean stashed;

    private CaptureFrame() {
    }

    /** Call once per frame before client world drawings. Keeps that clean world for Medal. */
    public static void stashWorld() {
        if (stashed || !ModuleManager.MEDAL_WARN.hidesFromCapture() || !CaptureOverlay.ensure()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client.gameRenderer == null) {
            return;
        }
        var target = client.gameRenderer.mainRenderTarget();
        GpuTexture color = target.getColorTexture();
        if (color == null || color.isClosed()) {
            return;
        }
        try {
            worldCopy = resize(worldCopy, color);
            RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                color, worldCopy, 0, 0, 0, color.getWidth(0), color.getHeight(0), 0, 0);
            stashed = true;
        } catch (Throwable ignored) {
            stashed = false;
        }
    }

    /** After the menus are drawn, show that full picture to you and put the clean world back for Medal. */
    public static void finishFrame() {
        if (!stashed || worldCopy == null) {
            if (!ModuleManager.MEDAL_WARN.hidesFromCapture()) {
                CaptureOverlay.hide();
            }
            stashed = false;
            return;
        }
        Minecraft client = Minecraft.getInstance();
        var target = client.gameRenderer.mainRenderTarget();
        GpuTexture color = target.getColorTexture();
        try {
            Screenshot.takeScreenshot(target, CaptureOverlay::show);
        } catch (Throwable ignored) {
            CaptureOverlay.hide();
        }
        try {
            RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
                worldCopy, color, 0, 0, 0, color.getWidth(0), color.getHeight(0), 0, 0);
        } catch (Throwable ignored) {
        }
        stashed = false;
    }

    private static GpuTexture resize(GpuTexture current, GpuTexture source) {
        int width = source.getWidth(0);
        int height = source.getHeight(0);
        if (current != null && !current.isClosed()
            && current.getWidth(0) == width && current.getHeight(0) == height
            && current.getFormat() == source.getFormat()) {
            return current;
        }
        if (current != null && !current.isClosed()) {
            current.close();
        }
        return RenderSystem.getDevice().createTexture("Triple T capture world",
            GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_COPY_DST,
            source.getFormat(), width, height, 1, 1);
    }
}
