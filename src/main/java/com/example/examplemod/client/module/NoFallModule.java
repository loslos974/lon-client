package com.example.examplemod.client.module;

/** Spoofs ground contact in the movement packet just before a landing. */
public final class NoFallModule extends Module {
    public NoFallModule() {
        super("NO FALL", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.BETA);
    }

    @Override
    public String panelNote() {
        return "The movement packet says you are on the ground just before you land.";
    }
}
