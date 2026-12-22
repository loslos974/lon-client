package com.example.examplemod.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Creative-style player flight client-side handling. */
public final class SurvivalFlyModule {
    private LocalPlayer modifiedPlayer;
    private boolean originalMayFly;
    private boolean originalFlying;
    private float originalFlyingSpeed;

    public void tick(Minecraft client) {
        if (!ModuleManager.FLY.isEnabled()) {
            this.restore();
            return;
        }

        if (client.player == null) {
            this.restore();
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
        abilities.setFlyingSpeed(ModuleManager.FLY.value("Speed") * .01F);
    }

    public void restore() {
        if (this.modifiedPlayer == null) return;
        var abilities = this.modifiedPlayer.getAbilities();
        abilities.mayfly = this.originalMayFly;
        abilities.flying = this.originalFlying;
        abilities.setFlyingSpeed(this.originalFlyingSpeed);
        this.modifiedPlayer = null;
    }
}
