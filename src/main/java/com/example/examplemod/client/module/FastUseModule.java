package com.example.examplemod.client.module;

import com.example.examplemod.mixin.MinecraftDelayAccessor;
import net.minecraft.client.Minecraft;

/** Clears the pause between right clicks. */
public final class FastUseModule extends Module {
    public FastUseModule() {
        super("FAST USE", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.COMBAT);
    }

    public void apply(Minecraft client) {
        if (!this.isEnabled() || client == null) {
            return;
        }
        ((MinecraftDelayAccessor) client).lonClient$setRightClickDelay(0);
    }

    @Override
    public String panelNote() {
        return "Holding use places and throws as fast as the game will take it.";
    }
}
