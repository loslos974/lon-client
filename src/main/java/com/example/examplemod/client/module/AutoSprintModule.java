package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Holds sprint while you walk forward. */
public final class AutoSprintModule extends Module {
    public AutoSprintModule() {
        super("AUTO SPRINT", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
    }

    public void apply(Player player, boolean forward, boolean sneaking) {
        if (!this.isEnabled() || !forward || sneaking || player.isCrouching()) {
            return;
        }
        player.setSprinting(true);
    }

    @Override
    public String panelNote() {
        return "Walk forward and you sprint. Sneak still walks.";
    }
}
