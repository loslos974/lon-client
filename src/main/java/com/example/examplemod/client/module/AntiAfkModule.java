package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;

/** A small jump when you stand still, so queues do not kick you. */
public final class AntiAfkModule extends Module {
    private int ticks;

    public AntiAfkModule() {
        super("ANTI AFK", org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN, Category.MISC);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled() || client.player == null || client.gui.screen() != null) {
            this.ticks = 0;
            return;
        }
        if (client.player.zza != 0.0F || client.player.xxa != 0.0F) {
            this.ticks = 0;
            return;
        }
        this.ticks++;
        if (this.ticks < 200 || !client.player.onGround()) {
            return;
        }
        this.ticks = 0;
        client.player.jumpFromGround();
    }

    @Override
    public String panelNote() {
        return "If you stand still for ten seconds, you hop once.";
    }
}
