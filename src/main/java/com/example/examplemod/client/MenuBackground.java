package com.example.examplemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Full-screen light-blue atom art used behind every menu screen. */
public final class MenuBackground {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "textures/gui/light_blue_atom_panorama.png");
    private static final int IMAGE_WIDTH = 1024;
    private static final int IMAGE_HEIGHT = 576;

    private MenuBackground() {
    }

    public static void draw(GuiGraphicsExtractor graphics, int screenWidth, int screenHeight) {
        if (graphics == null || screenWidth <= 0 || screenHeight <= 0) {
            return;
        }
        float screenAspect = screenWidth / (float) screenHeight;
        float imageAspect = IMAGE_WIDTH / (float) IMAGE_HEIGHT;
        int drawWidth;
        int drawHeight;
        int drawX;
        int drawY;
        if (screenAspect > imageAspect) {
            drawWidth = screenWidth;
            drawHeight = Math.max(1, Math.round(screenWidth / imageAspect));
            drawX = 0;
            drawY = (screenHeight - drawHeight) / 2;
        } else {
            drawHeight = screenHeight;
            drawWidth = Math.max(1, Math.round(screenHeight * imageAspect));
            drawX = (screenWidth - drawWidth) / 2;
            drawY = 0;
        }
        graphics.fill(0, 0, screenWidth, screenHeight, 0xFF000000);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, drawX, drawY, 0.0F, 0.0F,
            drawWidth, drawHeight, IMAGE_WIDTH, IMAGE_HEIGHT, IMAGE_WIDTH, IMAGE_HEIGHT);
    }
}
