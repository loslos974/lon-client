package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Creative-style player flight client-side handling. */
public final class SurvivalFlyModule extends Module {
    private LocalPlayer modifiedPlayer;
    private boolean originalMayFly;
    private boolean originalFlying;
    private float originalFlyingSpeed;

    public SurvivalFlyModule() {
        super("FLY", -1, Category.MISC);
    }

    public void tick(Minecraft client) {
        if (!this.isEnabled()) {
            this.restore();
            return;
        }

        // Works anywhere as long as the local player exists (Singleplayer & Vanilla Multiplayer)
        if (client.player == null) {
            this.restore();
            this.setEnabled(false);
            return;
        }

        if (this.modifiedPlayer != client.player) {
            this.restore();
            LocalPlayer player = client.player;
            var abilities = player.getAbilities();
            this.modifiedPlayer = player;
            this.originalMayFly = abilities.mayfly;
            this.originalFlying = abilities.flying;
            this.originalFlyingSpeed = abilities.getFlyingSpeed();
        }

        // Enable flying abilities on the client
        var abilities = client.player.getAbilities();
        abilities.mayfly = true;
        abilities.flying = true;
        abilities.setFlyingSpeed(0.05F);
    }

    private void restore() {
        if (this.modifiedPlayer == null) return;
        var abilities = this.modifiedPlayer.getAbilities();
        abilities.mayfly = this.originalMayFly;
        abilities.flying = this.originalFlying;
        abilities.setFlyingSpeed(this.originalFlyingSpeed);
        this.modifiedPlayer = null;
    }
}