package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Retriggers a held jump on the tick a grounded player takes knockback. */
public final class JumpResetModule extends Module {
    private int lastHurtTime;
    private boolean pendingJump;

    public JumpResetModule() {
        super("JUMP RESET", -1, Category.COMBAT);
    }

    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (!this.isEnabled() || player == null || client.gui.screen() != null || client.options == null) {
            this.lastHurtTime = 0;
            this.pendingJump = false;
            return;
        }
        int hurtTime = player.hurtTime;
        if (hurtTime > this.lastHurtTime && player.onGround() && player.isSprinting()
            && client.options.keyJump != null && client.options.keyJump.isDown()
            && !player.isInWater() && !player.isPassenger() && !player.isFallFlying()) {
            this.pendingJump = true;
        }
        this.lastHurtTime = hurtTime;
    }

    public boolean consumeJump(boolean original) {
        if (!this.isEnabled() || !this.pendingJump) return original;
        this.pendingJump = false;
        return true;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) {
            this.pendingJump = false;
            this.lastHurtTime = 0;
        }
    }

    @Override
    public String panelNote() {
        return "Retriggers jump when knockback lands while you are holding jump on the ground.";
    }
}
