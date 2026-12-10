package com.example.examplemod.client.module;

/** Sneaks at the edge of a block so you do not walk off. */
public final class SafeWalkModule extends Module {
    public SafeWalkModule() {
        super("SAFE WALK", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
    }

    @Override
    public String panelNote() {
        return "You sneak at the edge of a drop while walking. A held sneak key still works.";
    }
}
