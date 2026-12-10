package com.example.examplemod.client.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Requests the UI blur layer and identifies the mod's Minecraft-managed
 * post chain. Minecraft owns the transient render targets and resizes them
 * with the main target, avoiding raw OpenGL state changes during GUI
 * extraction.
 */
public final class BlurManager {

    private static final Identifier KAWASE_CHAIN = Identifier.fromNamespaceAndPath(com.example.examplemod.ExampleMod.MOD_ID, "kawase_blur");
    private static boolean requested;

    private BlurManager() {
    }

    public static void blurBeforeGlassLayer(GuiGraphicsExtractor graphics) {
        requested = true;
        graphics.blurBeforeThisStratum();
    }

    public static boolean isKawaseRequested() {
        return requested;
    }

    public static void clearRequest() {
        requested = false;
    }

    public static Identifier postChainId() {
        return KAWASE_CHAIN;
    }
}
