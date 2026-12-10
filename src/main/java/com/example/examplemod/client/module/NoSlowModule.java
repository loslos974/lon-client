package com.example.examplemod.client.module;

/** Eating, drinking, and blocking no longer cut your walk speed. */
public final class NoSlowModule extends Module {
    public NoSlowModule() {
        super("NO SLOW", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
    }

    @Override
    public String panelNote() {
        return "Using an item keeps your normal walk speed.";
    }
}
