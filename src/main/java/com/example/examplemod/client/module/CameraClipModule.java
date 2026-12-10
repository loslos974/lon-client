package com.example.examplemod.client.module;

import org.lwjgl.glfw.GLFW;

/** Prevents third person and FreeLook cameras from being shortened by nearby blocks. */
public final class CameraClipModule extends Module {
    public CameraClipModule() {
        super("CAMERA CLIP", GLFW.GLFW_KEY_UNKNOWN, Category.VISUAL);
    }
}
